#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Déploiement atomique Yowfencer : Spring Boot (backend) puis Next.js (frontend).
#
# S'exécute SUR l'instance EC2, en tant qu'utilisateur `geofence`, via le
# wrapper stable /opt/geofence/bin/geofence-deploy.
#
# Principe :
#   1. résolution des révisions Git (branche, tag ou SHA) ;
#   2. extraction dans une release horodatée (jamais de build dans la prod) ;
#   3. build backend puis frontend DANS la release ;
#   4. contrôle des migrations destructives + sauvegarde pg_dump ;
#   5. bascule du symlink `current`, redémarrage, attente de santé ;
#   6. rollback automatique vers la release précédente en cas d'échec.
#
# Codes de sortie :
#   0 succès | 2 préflight/configuration | 3 build | 4 migration BD | 5 santé
# ---------------------------------------------------------------------------
set -Eeuo pipefail
IFS=$'\n\t'

# ---------------------------------------------------------------------------
# Configuration (surchargeable pour les tests locaux)
# ---------------------------------------------------------------------------
APP_ROOT="${GEOFENCE_APP_ROOT:-/opt/geofence}"
REPO_BACKEND="${GEOFENCE_REPO_BACKEND:-$APP_ROOT/repos/geofence-backend}"
REPO_FRONTEND="${GEOFENCE_REPO_FRONTEND:-$APP_ROOT/repos/geofence-frontend}"
RELEASES="${GEOFENCE_RELEASES:-$APP_ROOT/releases}"
CURRENT_LINK="${GEOFENCE_CURRENT_LINK:-$APP_ROOT/current}"
PREV_FILE="${GEOFENCE_PREV_FILE:-$APP_ROOT/previous.release}"
M2_CACHE="${GEOFENCE_M2_CACHE:-$APP_ROOT/.cache/m2}"
DATA_ROOT="${GEOFENCE_DATA_ROOT:-/var/lib/geofence}"
ETC_ROOT="${GEOFENCE_ETC_ROOT:-/etc/geofence}"
LOG_DIR="${GEOFENCE_LOG_DIR:-/var/log/geofence}"
LOCK_FILE="${GEOFENCE_LOCK_FILE:-/var/lock/geofence-deploy.lock}"
SERVICE_API="${GEOFENCE_SERVICE_API:-geofence-api}"
SERVICE_WEB="${GEOFENCE_SERVICE_WEB:-geofence-web}"
KEEP_RELEASES="${GEOFENCE_KEEP_RELEASES:-5}"
KEEP_BACKUPS="${GEOFENCE_KEEP_BACKUPS:-10}"
HEALTH_TIMEOUT="${GEOFENCE_HEALTH_TIMEOUT:-180}"
MIN_FREE_MB="${GEOFENCE_MIN_FREE_MB:-4096}"
LOG_FILE="$LOG_DIR/deploy.log"
SERVICE_USER="${GEOFENCE_SERVICE_USER:-geofence}"
# Exécute une commande en tant qu'utilisateur de service quand on est root.
# Sans effet si le script tourne déjà sous cet utilisateur (mode local/test).
as_service() {
    if [[ "$(id -un)" == "$SERVICE_USER" ]]; then
        "$@"
    elif [[ "$(id -u)" -eq 0 ]]; then
        runuser -u "$SERVICE_USER" -- "$@"
    else
        # Cas des tests locaux : GEOFENCE_SERVICE_USER permet de forcer
        # l'utilisateur courant sans privilèges root.
        die 2 "exécution sous '$(id -un)' impossible : root ou $SERVICE_USER requis
       (pour un test local : GEOFENCE_SERVICE_USER=$(id -un))"
    fi
}

BACKEND_REF=""
FRONTEND_REF=""
MODE="deploy"
DRY_RUN=0
SKIP_BACKUP=0
FIRST_DEPLOY=0
ACK_DESTRUCTIVE=0
RESTORE_DUMP=""
RELEASE_DIR=""
BACKEND_SHA=""
FRONTEND_SHA=""

# ---------------------------------------------------------------------------
# Journalisation (les messages vont sur stderr pour ne pas polluer les sorties)
# ---------------------------------------------------------------------------
if mkdir -p "$LOG_DIR" 2>/dev/null && [[ -w "$LOG_DIR" ]]; then
    exec 3>>"$LOG_FILE"
else
    exec 3>&2
fi

_ts() { date -u +%Y-%m-%dT%H:%M:%SZ; }
# Écrit sur stdout ET dans le journal : SSM Run Command ne remonte que
# StandardOutputContent, donc stdout est indispensable pour le pilotage distant.
log()  { printf '%s [deploy] %s\n' "$(_ts)" "$*" | tee -a /dev/fd/3; }
step() { log "==> $*"; }
ok()   { log "OK  $*"; }
warn() { log "WARN $*"; }
# `trap - ERR` évite le message « ECHEC inattendu » pour les sorties volontaires.
die()  { local code="$1"; shift; trap - ERR; log "ERREUR $*"; exit "$code"; }

trap 'log "ECHEC inattendu ligne $LINENO (commande: $BASH_COMMAND)"' ERR

usage() {
    cat <<'USAGE'
Usage: geofence-deploy [options]

  --backend-ref REF           branche, tag ou SHA (défaut : deploy/versions.env)
  --frontend-ref REF          branche, tag ou SHA (défaut : deploy/versions.env)
  --first-deploy              premier déploiement : pas de pg_dump, active les unités
  --rollback                  revient à la release précédente
  --restore-db FICHIER        restauration manuelle d'un pg_dump (hors déploiement)
  --acknowledge-destructive   autorise une migration non appliquée destructive
  --skip-backup               n'effectue pas de pg_dump avant bascule
  --dry-run                   construit la release sans la basculer
  -h, --help
USAGE
}

while [[ $# -gt 0 ]]; do
    case "$1" in
        --backend-ref)             BACKEND_REF="${2:?--backend-ref requiert une valeur}"; shift 2 ;;
        --frontend-ref)            FRONTEND_REF="${2:?--frontend-ref requiert une valeur}"; shift 2 ;;
        --first-deploy)            FIRST_DEPLOY=1; shift ;;
        --rollback)                MODE="rollback"; shift ;;
        --restore-db)              MODE="restore"; RESTORE_DUMP="${2:?--restore-db requiert un fichier}"; shift 2 ;;
        --acknowledge-destructive) ACK_DESTRUCTIVE=1; shift ;;
        --skip-backup)             SKIP_BACKUP=1; shift ;;
        --dry-run)                 DRY_RUN=1; shift ;;
        -h|--help)                 usage; exit 0 ;;
        *)                         die 2 "option inconnue: $1" ;;
    esac
done

# ---------------------------------------------------------------------------
# Verrou : un seul déploiement à la fois
# ---------------------------------------------------------------------------
LOCK_DIR="$(dirname "$LOCK_FILE")"
mkdir -p "$LOCK_DIR" 2>/dev/null || true
exec 9>"$LOCK_FILE" 2>/dev/null || die 2 "impossible d'ouvrir le verrou $LOCK_FILE"
flock -n 9 || die 2 "un déploiement est déjà en cours (verrou $LOCK_FILE)"

# ---------------------------------------------------------------------------
# Utilitaires
# ---------------------------------------------------------------------------
load_deploy_env() {
    [[ -r "$ETC_ROOT/deploy.env" ]] || die 2 "configuration absente: $ETC_ROOT/deploy.env"
    # shellcheck disable=SC1091
    source "$ETC_ROOT/deploy.env"
    : "${PUBLIC_API_URL:?PUBLIC_API_URL manquant dans deploy.env}"
    : "${PUBLIC_SITE_URL:?PUBLIC_SITE_URL manquant dans deploy.env}"
    : "${BACKEND_HEALTH_URL:?BACKEND_HEALTH_URL manquant dans deploy.env}"
    : "${WEB_HEALTH_URL:?WEB_HEALTH_URL manquant dans deploy.env}"
}

# Lit BACKEND_REF / FRONTEND_REF dans versions.env sans écraser les arguments CLI.
load_versions_env() {
    local file="$1"
    [[ -r "$file" ]] || return 0
    local line key value
    while IFS= read -r line || [[ -n "$line" ]]; do
        line="${line#"${line%%[![:space:]]*}"}"
        [[ -z "$line" || "${line:0:1}" == "#" ]] && continue
        [[ "$line" != *=* ]] && continue
        key="${line%%=*}"
        value="${line#*=}"
        key="${key//[[:space:]]/}"
        value="${value%\"}"; value="${value#\"}"
        case "$key" in
            BACKEND_REF)  [[ -z "$BACKEND_REF"  ]] && BACKEND_REF="$value" ;;
            FRONTEND_REF) [[ -z "$FRONTEND_REF" ]] && FRONTEND_REF="$value" ;;
        esac
    done < "$file"
    return 0
}

fetch_repo() {
    local repo="$1"
    git -C "$repo" fetch --quiet --prune --tags origin \
        || die 2 "git fetch a échoué dans $repo (accès au dépôt ?)"
}

# Résout une référence en SHA en privilégiant TOUJOURS la vue distante :
# `git fetch` met à jour origin/* et les tags, jamais la branche locale. Sans
# cela, déployer une branche (ex. `main`) rejouerait indéfiniment l'état du
# clone initial.
resolve_ref() {
    local repo="$1" ref="$2" sha
    if git -C "$repo" rev-parse --verify --quiet "refs/tags/${ref}^{commit}" >/dev/null; then
        sha="$(git -C "$repo" rev-parse "refs/tags/${ref}^{commit}")"
    elif git -C "$repo" rev-parse --verify --quiet "refs/remotes/origin/${ref}^{commit}" >/dev/null; then
        sha="$(git -C "$repo" rev-parse "refs/remotes/origin/${ref}^{commit}")"
    elif git -C "$repo" rev-parse --verify --quiet "${ref}^{commit}" >/dev/null; then
        # SHA complet ou abrégé fourni explicitement
        sha="$(git -C "$repo" rev-parse "${ref}^{commit}")"
    else
        die 2 "référence introuvable dans $repo: $ref (a-t-elle été poussée ?)"
    fi
    if ! git -C "$repo" branch -r --contains "$sha" --no-color 2>/dev/null | grep -q . \
       && ! git -C "$repo" tag --contains "$sha" 2>/dev/null | grep -q .; then
        die 2 "le commit ${sha:0:12} de '$ref' n'appartient à aucune branche distante ni tag (push oublié ?)"
    fi
    printf '%s' "$sha"
}

wait_http() {
    local url="$1" label="$2" deadline=$((SECONDS + HEALTH_TIMEOUT))
    while (( SECONDS < deadline )); do
        if curl -fsS -o /dev/null --max-time 5 "$url" 2>/dev/null; then
            ok "$label prêt ($url)"
            return 0
        fi
        sleep 3
    done
    return 1
}

current_release() {
    [[ -L "$CURRENT_LINK" ]] || return 1
    basename "$(readlink -f "$CURRENT_LINK")"
}

require_cmd() {
    command -v "$1" >/dev/null 2>&1 || die 2 "binaire requis manquant: $1"
}

# ---------------------------------------------------------------------------
# Préflight
# ---------------------------------------------------------------------------
preflight() {
    step "préflight"
    local bin
    for bin in git curl tar flock npm node java pg_dump psql; do
        require_cmd "$bin"
    done
    [[ -d "$REPO_BACKEND/.git" ]]  || die 2 "dépôt backend introuvable: $REPO_BACKEND"
    [[ -d "$REPO_FRONTEND/.git" ]] || die 2 "dépôt frontend introuvable: $REPO_FRONTEND"
    [[ -r "$ETC_ROOT/api.env" ]]   || die 2 "secrets absents: $ETC_ROOT/api.env"
    if [[ ! -x "$REPO_BACKEND/mvnw" ]] && ! command -v mvn >/dev/null 2>&1; then
        die 2 "ni mvnw (dans le dépôt) ni mvn (système) disponibles"
    fi

    install -d "$RELEASES" "$M2_CACHE" 2>/dev/null || die 2 "répertoires non inscriptibles: $RELEASES"
    # $M2_CACHE est créé ici par root mais alimenté par Maven exécuté en tant
    # qu'utilisateur de service (as_service) : sans ce chown, le premier build
    # ne peut pas écrire le dépôt local.
    chown -R "$SERVICE_USER":"$SERVICE_USER" "$M2_CACHE" 2>/dev/null || true
    local free_mb
    free_mb="$(df -Pm "$APP_ROOT" | awk 'NR==2 {print $4}')"
    (( free_mb >= MIN_FREE_MB )) \
        || die 2 "espace disque insuffisant: ${free_mb} Mo libres < ${MIN_FREE_MB} Mo requis"

    load_deploy_env
    ok "préflight terminé"
}

# ---------------------------------------------------------------------------
# Base de données
# ---------------------------------------------------------------------------
db_env() {
    local line key value
    DB_URL=""; DB_USER=""; DB_PASS=""
    while IFS= read -r line || [[ -n "$line" ]]; do
        line="${line#"${line%%[![:space:]]*}"}"
        [[ -z "$line" || "${line:0:1}" == "#" || "$line" != *=* ]] && continue
        key="${line%%=*}"; value="${line#*=}"
        key="${key//[[:space:]]/}"
        case "$key" in
            GEOFENCE_DB_URL)      DB_URL="$value" ;;
            GEOFENCE_DB_USERNAME) DB_USER="$value" ;;
            GEOFENCE_DB_PASSWORD) DB_PASS="$value" ;;
        esac
    done < "$ETC_ROOT/api.env"
    [[ -n "$DB_URL" && -n "$DB_USER" ]] || die 2 "GEOFENCE_DB_URL/USERNAME absents de api.env"

    DB_HOST="$(printf '%s' "$DB_URL" | sed -E 's#^jdbc:postgresql://([^:/]+).*#\1#')"
    DB_PORT="$(printf '%s' "$DB_URL" | sed -E 's#^jdbc:postgresql://[^:/]+:([0-9]+).*#\1#')"
    DB_NAME="$(printf '%s' "$DB_URL" | sed -E 's#^jdbc:postgresql://[^/]+/([^?]+).*#\1#')"
    [[ "$DB_PORT" =~ ^[0-9]+$ ]] || DB_PORT=5432
    [[ -n "$DB_NAME" ]] || DB_NAME="geofence"
}

psql_q() {
    PGPASSWORD="$DB_PASS" psql -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" \
        -tA -v ON_ERROR_STOP=1 -c "$1"
}

backup_database() {
    if (( SKIP_BACKUP )); then
        warn "sauvegarde ignorée (--skip-backup)"
        return 0
    fi
    local has_history
    has_history="$(psql_q "SELECT 1 FROM information_schema.tables WHERE table_name='flyway_schema_history'" 2>/dev/null || true)"
    if [[ "$has_history" != "1" ]]; then
        warn "base non initialisée (pas d'historique Flyway) : sauvegarde inutile"
        return 0
    fi
    local ts out
    ts="$(date -u +%Y%m%dT%H%M%SZ)"
    install -d -o "$SERVICE_USER" -g "$SERVICE_USER" "$DATA_ROOT/backups" 2>/dev/null \
        || install -d "$DATA_ROOT/backups"
    out="$DATA_ROOT/backups/pre-$ts-${BACKEND_SHA:0:7}.dump"
    step "sauvegarde de la base vers $out"
    PGPASSWORD="$DB_PASS" pg_dump -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" \
        -Fc -f "$out" || die 4 "pg_dump a échoué : déploiement annulé (aucune bascule effectuée)"
    ok "sauvegarde effectuée ($(du -h "$out" | cut -f1))"

    find "$DATA_ROOT/backups" -name 'pre-*.dump' -type f -printf '%T@ %p\n' \
        | sort -rn | tail -n +$((KEEP_BACKUPS + 1)) | cut -d' ' -f2- | xargs -r rm -f
}

check_destructive_migrations() {
    if (( ACK_DESTRUCTIVE )); then
        warn "migrations destructives explicitement autorisées (--acknowledge-destructive)"
        return 0
    fi
    local has_history
    has_history="$(psql_q "SELECT 1 FROM information_schema.tables WHERE table_name='flyway_schema_history'" 2>/dev/null || true)"
    if [[ "$has_history" != "1" ]]; then
        warn "pas d'historique Flyway : premier déploiement, contrôle ignoré"
        return 0
    fi

    local migration_dir="$RELEASE_DIR/backend/src/main/resources/db/migration"
    [[ -d "$migration_dir" ]] || { warn "aucun répertoire de migrations; contrôle ignoré"; return 0; }

    local applied_file file version pending=()
    applied_file="$(mktemp)"
    psql_q "SELECT version FROM flyway_schema_history WHERE success" > "$applied_file" || true
    while IFS= read -r file; do
        version="$(basename "$file" | sed -E 's/^V([0-9]+)__.*/\1/')"
        [[ -z "$version" ]] && continue
        grep -qxF "$version" "$applied_file" && continue
        if grep -Eqi 'DROP[[:space:]]+(TABLE|COLUMN)|TRUNCATE|DELETE[[:space:]]+FROM' "$file"; then
            pending+=("$(basename "$file")")
        fi
    done < <(find "$migration_dir" -name 'V*__*.sql' | sort -V)
    rm -f "$applied_file"

    if (( ${#pending[@]} > 0 )); then
        die 2 "migration(s) destructive(s) NON appliquée(s): ${pending[*]}
       Relancer avec --acknowledge-destructive après vérification de la sauvegarde."
    fi
    ok "aucune migration destructive en attente"
}

# ---------------------------------------------------------------------------
# Builds
# ---------------------------------------------------------------------------
build_backend() {
    step "build backend (${BACKEND_SHA:0:12})"
    local dir="$RELEASE_DIR/backend" jar
    as_service env HOME="/home/$SERVICE_USER" \
        bash -c 'cd "$1" || exit 1
                 if [ -x ./mvnw ]; then
                     ./mvnw -B -q -Dmaven.test.skip=true -Dmaven.repo.local="$2" clean package
                 else
                     mvn -B -q -Dmaven.test.skip=true -Dmaven.repo.local="$2" clean package
                 fi' _ "$dir" "$M2_CACHE" \
        || die 3 "build Maven échoué"

    jar="$(find "$dir/target" -maxdepth 1 -name '*.jar' \
        ! -name '*-sources.jar' ! -name '*-javadoc.jar' ! -name '*.original' | head -n1)"
    [[ -n "$jar" ]] || die 3 "aucun jar exécutable produit par Maven"
    install -m 644 "$jar" "$dir/app.jar"
    rm -rf "$dir/target"
    ok "backend construit : $(basename "$jar")"
}

build_frontend() {
    step "build frontend (${FRONTEND_SHA:0:12})"
    local dir="$RELEASE_DIR/frontend"
    [[ -f "$dir/package-lock.json" ]] || die 3 "package-lock.json absent : build non reproductible"

    as_service env HOME="/home/$SERVICE_USER" \
        NEXT_TELEMETRY_DISABLED=1 \
        NEXT_PUBLIC_API_URL="$PUBLIC_API_URL" \
        NEXT_PUBLIC_SITE_URL="$PUBLIC_SITE_URL" \
        bash -c 'cd "$1" || exit 1
                 npm ci --no-audit --no-fund &&
                 npm run build &&
                 npm prune --omit=dev --no-audit --no-fund' _ "$dir" \
        || die 3 "build Next.js échoué"

    # Données persistantes hors release : les photos survivent aux déploiements.
    # `install -d` couvre le cas où le dépôt ne contient pas ces dossiers
    # (Git ne versionne pas les répertoires vides).
    install -d "$DATA_ROOT/frontend/data" "$DATA_ROOT/frontend/object-photos"
    install -d "$dir/public"
    rm -rf "$dir/data" "$dir/public/object-photos"
    ln -sfn "$DATA_ROOT/frontend/data" "$dir/data"
    ln -sfn "$DATA_ROOT/frontend/object-photos" "$dir/public/object-photos"
    chown -R "$SERVICE_USER":"$SERVICE_USER" "$DATA_ROOT/frontend" 2>/dev/null || true
    ok "frontend construit, données persistantes liées"
}

# ---------------------------------------------------------------------------
# Bascule et santé
# ---------------------------------------------------------------------------
fail_and_rollback() {
    local reason="$1" prev
    prev="$(cat "$PREV_FILE" 2>/dev/null || true)"
    log "ECHEC : $reason"
    if [[ -z "$prev" || ! -d "$RELEASES/$prev" ]]; then
        die 5 "$reason — aucune release précédente disponible pour le rollback"
    fi
    warn "rollback vers $prev"
    ln -sfn "$RELEASES/$prev" "$CURRENT_LINK"
    systemctl restart "$SERVICE_API" || true
    systemctl restart "$SERVICE_WEB" || true
    if wait_http "$BACKEND_HEALTH_URL" "API (après rollback)" \
       && wait_http "$WEB_HEALTH_URL" "frontend (après rollback)"; then
        die 5 "$reason — rollback réussi vers $prev"
    fi
    die 5 "$reason — rollback ÉGALEMENT en échec, intervention manuelle requise"
}

activate() {
    local target="$1" prev
    prev="$(current_release || true)"

    if (( DRY_RUN )); then
        warn "dry-run : release construite mais non activée ($target)"
        return 0
    fi

    if [[ -n "$prev" ]]; then
        printf '%s\n' "$prev" > "$PREV_FILE"
    fi
    ln -sfn "$target" "$CURRENT_LINK"
    ok "release active : $(basename "$target")"

    step "redémarrage $SERVICE_API"
    systemctl restart "$SERVICE_API" || fail_and_rollback "échec du redémarrage de $SERVICE_API"
    if ! wait_http "$BACKEND_HEALTH_URL" "API"; then
        journalctl -u "$SERVICE_API" -n 120 --no-pager >&2 || true
        if journalctl -u "$SERVICE_API" -n 300 --no-pager 2>/dev/null | grep -qiE 'flyway|migration'; then
            die 4 "échec de migration Flyway. Le code est basculé mais la base est possiblement migrée.
       Dump disponible dans $DATA_ROOT/backups.
       Restauration manuelle : geofence-deploy --restore-db <dump>
       Ne PAS relancer --rollback sans avoir évalué l'état du schéma."
        fi
        fail_and_rollback "API non disponible après redémarrage"
    fi

    step "redémarrage $SERVICE_WEB"
    systemctl restart "$SERVICE_WEB" || fail_and_rollback "échec du redémarrage de $SERVICE_WEB"
    if ! wait_http "$WEB_HEALTH_URL" "frontend"; then
        journalctl -u "$SERVICE_WEB" -n 120 --no-pager >&2 || true
        fail_and_rollback "frontend non disponible après redémarrage"
    fi

    if command -v nginx >/dev/null 2>&1; then
        if nginx -t 2>/dev/null; then
            systemctl reload nginx || warn "échec du rechargement Nginx"
        else
            warn "configuration Nginx invalide : rechargement ignoré"
        fi
        if ! curl -fsS -o /dev/null --max-time 10 "http://127.0.0.1/api/health"; then
            warn "API non joignable via Nginx : vérifier le routage 'location = /api/health'"
        fi
    fi
}

cleanup_releases() {
    local active prev
    active="$(readlink -f "$CURRENT_LINK" 2>/dev/null || true)"
    prev="$(cat "$PREV_FILE" 2>/dev/null || true)"
    find "$RELEASES" -mindepth 1 -maxdepth 1 -type d -printf '%T@ %p\n' \
        | sort -rn | tail -n +$(( ${1:-5} + 1 )) | cut -d' ' -f2- \
        | while IFS= read -r old; do
            [[ "$old" == "$active" ]] && continue
            [[ -n "$prev" && "$(basename "$old")" == "$prev" ]] && continue
            rm -rf "$old"
            log "release supprimée : $(basename "$old")"
        done
}

# ---------------------------------------------------------------------------
# Modes
# ---------------------------------------------------------------------------
do_deploy() {
    preflight
    load_versions_env "$REPO_BACKEND/deploy/versions.env"

    [[ -n "$BACKEND_REF"  ]] || die 2 "aucune révision backend (ni argument ni versions.env)"
    [[ -n "$FRONTEND_REF" ]] || die 2 "aucune révision frontend (ni argument ni versions.env)"

    fetch_repo "$REPO_BACKEND"
    fetch_repo "$REPO_FRONTEND"

    # Le trap ERR est neutralisé pendant la résolution : `die` s'exécute dans un
    # sous-shell de substitution de commande, ce qui ferait afficher un
    # « ECHEC inattendu » trompeur en plus du message réel.
    trap - ERR
    BACKEND_SHA="$(resolve_ref "$REPO_BACKEND" "$BACKEND_REF")" || exit 2
    FRONTEND_SHA="$(resolve_ref "$REPO_FRONTEND" "$FRONTEND_REF")" || exit 2
    trap 'log "ECHEC inattendu ligne $LINENO (commande: $BASH_COMMAND)"' ERR
    step "backend  $BACKEND_REF -> ${BACKEND_SHA:0:12}"
    step "frontend $FRONTEND_REF -> ${FRONTEND_SHA:0:12}"

    # Horodatage à la seconde + SHA courts. Si deux déploiements tombent dans
    # la même seconde (ou rejouent la même révision), un suffixe incrémental
    # évite d'écrire dans une release existante.
    local ts base n=1
    ts="$(date -u +%Y%m%dT%H%M%SZ)"
    base="$RELEASES/$ts-${BACKEND_SHA:0:7}-${FRONTEND_SHA:0:7}"
    RELEASE_DIR="$base"
    while [[ -e "$RELEASE_DIR" ]]; do
        n=$((n + 1))
        RELEASE_DIR="$base-$n"
    done
    install -d "$RELEASE_DIR/backend" "$RELEASE_DIR/frontend"

    step "extraction des sources (git archive, sans .git)"
    git -C "$REPO_BACKEND" archive "$BACKEND_SHA" | tar -x -C "$RELEASE_DIR/backend" \
        || die 3 "extraction backend échouée"
    git -C "$REPO_FRONTEND" archive "$FRONTEND_SHA" | tar -x -C "$RELEASE_DIR/frontend" \
        || die 3 "extraction frontend échouée"

    # L'extraction tourne en root : la release doit appartenir à l'utilisateur de
    # service AVANT les builds, sinon Maven et npm (exécutés via as_service) ne
    # peuvent créer ni target/classes ni node_modules/.next
    # (« Cannot create resource output directory »).
    chown -R "$SERVICE_USER":"$SERVICE_USER" "$RELEASE_DIR" \
        || die 3 "chown de la release échoué"

    build_backend
    build_frontend

    db_env
    check_destructive_migrations

    if (( FIRST_DEPLOY )); then
        warn "premier déploiement : sauvegarde ignorée"
    else
        backup_database
    fi

    if (( DRY_RUN )); then
        warn "dry-run : release $RELEASE_DIR construite, NON activée"
        rm -rf "$RELEASE_DIR"
        return 0
    fi

    # Les fichiers doivent appartenir à l'utilisateur de service AVANT le
    # démarrage : systemd lit app.jar et node_modules depuis le symlink current.
    chown -R "$SERVICE_USER":"$SERVICE_USER" "$RELEASE_DIR" 2>/dev/null || true
    activate "$RELEASE_DIR"
    cleanup_releases "$KEEP_RELEASES"

    if (( FIRST_DEPLOY )); then
        systemctl enable "$SERVICE_API" "$SERVICE_WEB" >/dev/null 2>&1 \
            || warn "activation systemd partielle (vérifier 'systemctl is-enabled')"
    fi

    ok "déploiement terminé : $(basename "$RELEASE_DIR")"
    log "backend=${BACKEND_SHA:0:12} frontend=${FRONTEND_SHA:0:12}"
}

do_rollback() {
    preflight
    local prev
    prev="$(cat "$PREV_FILE" 2>/dev/null || true)"
    [[ -n "$prev" && -d "$RELEASES/$prev" ]] || die 2 "aucune release précédente enregistrée dans $PREV_FILE"
    step "rollback vers $prev"
    ln -sfn "$RELEASES/$prev" "$CURRENT_LINK"
    systemctl restart "$SERVICE_API" || die 5 "échec du redémarrage de $SERVICE_API"
    wait_http "$BACKEND_HEALTH_URL" "API" || die 5 "API indisponible après rollback"
    systemctl restart "$SERVICE_WEB" || die 5 "échec du redémarrage de $SERVICE_WEB"
    wait_http "$WEB_HEALTH_URL" "frontend" || die 5 "frontend indisponible après rollback"
    ok "rollback terminé sur $prev"
}

do_restore() {
    [[ -r "$RESTORE_DUMP" ]] || die 2 "dump introuvable ou illisible : $RESTORE_DUMP"
    preflight
    db_env
    warn "restauration manuelle : arrêt des services"
    systemctl stop "$SERVICE_WEB" "$SERVICE_API" || true
    PGPASSWORD="$DB_PASS" pg_restore -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" \
        --clean --if-exists --no-owner -v "$RESTORE_DUMP" \
        || warn "pg_restore a signalé des erreurs : inspecter la sortie ci-dessus"
    systemctl start "$SERVICE_API" || die 5 "redémarrage API impossible"
    wait_http "$BACKEND_HEALTH_URL" "API" || die 5 "API indisponible après restauration"
    systemctl start "$SERVICE_WEB" || die 5 "redémarrage web impossible"
    wait_http "$WEB_HEALTH_URL" "frontend" || die 5 "frontend indisponible après restauration"
    ok "restauration terminée depuis $RESTORE_DUMP"
}

case "$MODE" in
    deploy)   do_deploy ;;
    rollback) do_rollback ;;
    restore)  do_restore ;;
    *)        die 2 "mode inconnu : $MODE" ;;
esac
