#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Remet la base Yowfencer dans son état d'installation (serveur de DÉVELOPPEMENT).
#
#   sudo bash vider-base.sh
#
# Efface : comptes, plateformes, objets, mesures, alertes, abonnements, clés API,
#          capteurs et connecteurs, et les plans créés par l'administrateur.
# Garde  : la structure de la base, l'historique Flyway et les paramètres système.
# Recrée : au redémarrage, l'API remet elle-même les 6 plans par défaut et le
#          compte superAdmin par défaut. Le script vérifie les deux.
#
# Une sauvegarde complète est faite avant. Sans elle, rien n'est effacé.
# ---------------------------------------------------------------------------
set -Eeuo pipefail

API_ENV="${GEOFENCE_ETC_ROOT:-/etc/geofence}/api.env"
BACKUPS="${GEOFENCE_DATA_ROOT:-/var/lib/geofence}/backups"
LOCK_FILE="${GEOFENCE_LOCK_FILE:-/var/lock/geofence-deploy.lock}"
SERVICE_API="${GEOFENCE_SERVICE_API:-geofence-api}"
DEFAULT_EMAIL="admin@yowfencer.com"
DEFAULT_PASSWORD="MotDePasse"

info() { printf '==> %s\n' "$*"; }
die()  { trap - ERR; printf 'ERREUR : %s\n' "$*" >&2; exit 1; }

[[ $# -eq 0 ]] || die "ce script ne prend aucune option"
[[ -r "$API_ENV" ]] || die "$API_ENV illisible : lancez le script avec sudo"
for bin in psql pg_dump curl systemctl flock; do
    command -v "$bin" >/dev/null || die "commande absente : $bin"
done

env_val() { { grep -E "^$1=" "$API_ENV" || true; } | tail -1 | cut -d= -f2- | tr -d "\"'\r"; }

DB="$(env_val GEOFENCE_DB_URL | sed 's/^jdbc://; s/?.*$//')"
export PGUSER PGPASSWORD
PGUSER="$(env_val GEOFENCE_DB_USERNAME)"
PGPASSWORD="$(env_val GEOFENCE_DB_PASSWORD)"
[[ "$DB" == postgresql://* && -n "$PGUSER" ]] || die "accès à la base introuvable dans $API_ENV"
PORT="$(env_val SERVER_PORT)"
API="http://127.0.0.1:${PORT:-8080}"

# L'API crée le superAdmin avec ces valeurs, sauf si api.env en impose d'autres.
ADMIN_EMAIL="$(env_val GEOFENCE_SUPER_ADMIN_EMAIL)"
ADMIN_PASSWORD="$(env_val GEOFENCE_SUPER_ADMIN_PASSWORD)"
CUSTOM_ADMIN=""
[[ -n "$ADMIN_EMAIL$ADMIN_PASSWORD" ]] && CUSTOM_ADMIN=1
ADMIN_EMAIL="${ADMIN_EMAIL:-$DEFAULT_EMAIL}"
ADMIN_PASSWORD="${ADMIN_PASSWORD:-$DEFAULT_PASSWORD}"

sql() { psql "$DB" -X -q -At -v ON_ERROR_STOP=1 -c "$1" </dev/null; }

# Pas de vidage pendant un déploiement, ni l'inverse.
exec 9>"$LOCK_FILE"
flock -n 9 || die "un déploiement est en cours, réessayez après"

[[ "$(sql "SELECT to_regclass('public.flyway_schema_history') IS NOT NULL")" == t ]] \
    || die "cette base n'est pas une base Yowfencer"

echo "Base : ${DB#postgresql://}"
psql "$DB" -X -q -P pager=off -v ON_ERROR_STOP=1 -c "
    SELECT (SELECT count(*) FROM users)                  AS comptes,
           (SELECT count(*) FROM platforms)              AS plateformes,
           (SELECT count(*) FROM platform_objects)       AS objets,
           (SELECT count(*) FROM parameter_measurements) AS mesures,
           (SELECT count(*) FROM alerts)                 AS alertes,
           (SELECT count(*) FROM subscription_plans)     AS plans,
           (SELECT count(*) FROM managed_devices)        AS capteurs" </dev/null
[[ -z "$CUSTOM_ADMIN" ]] || echo "Attention : $API_ENV définit GEOFENCE_SUPER_ADMIN_*, ces accès remplaceront ceux par défaut."
echo "Tout sera effacé, y compris les comptes et les clés API de l'équipe."
read -r -p "Tapez VIDER pour continuer : " answer || answer=""
[[ "$answer" == "VIDER" ]] || die "annulé, rien n'a été modifié"

info "arrêt de l'API"
abort() {
    trap - ERR
    echo "Rien n'a été effacé, redémarrage de l'API" >&2
    systemctl start "$SERVICE_API" || true
    die "$1"
}
trap 'abort "échec ligne $LINENO"' ERR
systemctl stop "$SERVICE_API"

mkdir -p "$BACKUPS"
DUMP="$BACKUPS/avant-vidage-$(date -u +%Y%m%dT%H%M%SZ).dump"
info "sauvegarde dans $DUMP"
if ! (umask 077; pg_dump "$DB" -Fc > "$DUMP" </dev/null) || [[ ! -s "$DUMP" ]]; then
    rm -f "$DUMP"
    abort "la sauvegarde a échoué"
fi

info "vidage de la base"
# Toutes les tables en une seule fois : tout est vidé, ou rien. Les tables des extensions
# (PostGIS) sont ignorées.
psql "$DB" -X -q -v ON_ERROR_STOP=1 <<'SQL'
SET lock_timeout = '15s';
DO $$
DECLARE
    tables text;
BEGIN
    SELECT string_agg(format('%I.%I', n.nspname, c.relname), ', ') INTO tables
    FROM pg_class c
    JOIN pg_namespace n ON n.oid = c.relnamespace
    WHERE n.nspname = 'public'
      AND c.relkind IN ('r', 'p')
      AND c.relname NOT IN ('flyway_schema_history', 'system_settings')
      AND NOT EXISTS (SELECT 1 FROM pg_depend d
                      WHERE d.classid = 'pg_class'::regclass AND d.objid = c.oid AND d.deptype = 'e');
    EXECUTE 'TRUNCATE TABLE ' || tables || ' RESTART IDENTITY';
END $$;
SQL
trap - ERR

# Paramètres et sessions gardés en mémoire : ils concernent des comptes et objets disparus.
if command -v redis-cli >/dev/null; then
    info "nettoyage du cache Redis"
    redis_host="$(env_val GEOFENCE_REDIS_HOST)"; redis_port="$(env_val GEOFENCE_REDIS_PORT)"
    redis_pass="$(env_val GEOFENCE_REDIS_PASSWORD)"
    [[ -z "$redis_pass" ]] || export REDISCLI_AUTH="$redis_pass"
    redis=(redis-cli -h "${redis_host:-127.0.0.1}" -p "${redis_port:-6379}")
    for pattern in 'geofence:*' 'jwt:*'; do
        "${redis[@]}" --scan --pattern "$pattern" | xargs -r -n 100 "${redis[@]}" del >/dev/null \
            || echo "Attention : cache Redis non nettoyé ($pattern)"
    done
else
    echo "Attention : redis-cli absent, cache non nettoyé"
fi

info "redémarrage de l'API (jusqu'à 3 minutes)"
restore_hint="Pour revenir en arrière : sudo /opt/geofence/bin/geofence-deploy --restore-db $DUMP"
systemctl start "$SERVICE_API" || die "l'API ne démarre pas. $restore_hint"
ready=""
for _ in $(seq 90); do
    if curl -fs -m 5 -o /dev/null "$API/v1/plans"; then ready=1; break; fi
    sleep 2
done
[[ -n "$ready" ]] || die "l'API ne répond pas (journalctl -u $SERVICE_API -n 100). $restore_hint"

info "vérifications"
failed=""
# L'API répond un peu avant d'avoir fini de recréer le superAdmin et les plans.
for _ in $(seq 30); do
    [[ "$(sql "SELECT EXISTS (SELECT 1 FROM users) AND EXISTS (SELECT 1 FROM subscription_plans)")" == t ]] && break
    sleep 1
done
sleep 1
default_plans="$(sql "SELECT count(*) FROM subscription_plans WHERE id IN (
    'plan-particulier-gratuit', 'plan-particulier-standard', 'plan-particulier-premium',
    'plan-plateforme-gratuit', 'plan-plateforme-business', 'plan-plateforme-enterprise')")"
plans="$(sql "SELECT count(*) FROM subscription_plans")"
if [[ "$default_plans" == 6 && "$plans" == 6 ]]; then
    echo "  [OK] les 6 plans par défaut, et seulement eux"
else
    echo "  [KO] plans : $plans en base, dont $default_plans par défaut (6 attendus)"; failed=1
fi
if [[ "$(sql "SELECT count(*) || '/' || count(*) FILTER (WHERE role = 'SUPER_ADMIN') FROM users")" == "1/1" ]]; then
    echo "  [OK] un seul compte, le superAdmin"
else
    echo "  [KO] comptes inattendus dans la table users"; failed=1
fi
json() { local s="${1//\\/\\\\}"; printf '"%s"' "${s//\"/\\\"}"; }
code="$(printf '{"email":%s,"motDePasse":%s}' "$(json "$ADMIN_EMAIL")" "$(json "$ADMIN_PASSWORD")" \
    | curl -s -m 20 -o /dev/null -w '%{http_code}' -H 'Content-Type: application/json' -d @- "$API/v1/auth/login" || true)"
if [[ "$code" == 200 ]]; then
    echo "  [OK] connexion superAdmin : $ADMIN_EMAIL"
else
    echo "  [KO] connexion superAdmin $ADMIN_EMAIL refusée (HTTP $code)"; failed=1
fi
[[ -z "$failed" ]] || die "la base est vidée mais une vérification a échoué. $restore_hint"

echo
if [[ -n "$CUSTOM_ADMIN" ]]; then
    echo "Terminé. SuperAdmin : $ADMIN_EMAIL (accès définis dans $API_ENV)"
else
    echo "Terminé. SuperAdmin : $ADMIN_EMAIL / $ADMIN_PASSWORD (à changer dans le profil)"
fi
echo "$restore_hint"
