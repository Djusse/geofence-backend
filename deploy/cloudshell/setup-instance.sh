#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Bootstrap complet de l'instance EC2 Yowfencer.
#
# Ce script s'exécute SUR l'instance, EN ROOT :
#   sudo bash setup-instance.sh
#
# Il est IDEMPOTENT : on peut le relancer sans risque.
#
# Il effectue ce que le user-data de provision-instance.sh ne peut pas faire
# de manière fiable (secrets, base de données, unités systemd, Nginx) :
#
#   1. installe les paquets manquants (PostgreSQL 16, Redis, Nginx, JDK 21,
#      Node.js 20) ;
#   2. crée l'utilisateur `geofence` et l'arborescence /opt/geofence ;
#   3. clone (ou met à jour) les dépôts backend et frontend ;
#   4. installe les binaires stables dans /opt/geofence/bin ;
#   5. crée le rôle et la base PostgreSQL `geofence` ;
#   6. génère /etc/geofence/api.env (secrets aléatoires) et deploy.env ;
#   7. installe les unités systemd et la configuration Nginx ;
#   8. autorise `sudo -n` pour geofence-deploy (via sudoers).
#
# Variables d'environnement acceptées :
#   GEOFENCE_OPS_REF            branche portant le code de déploiement
#                               (défaut : feat/deploiement-ec2-plateforme)
#   GEOFENCE_PUBLIC_HOST        IP ou domaine public (sinon détecté via IMDS)
#   GEOFENCE_REPO_TOKEN         PAT GitHub pour dépôt privé (facultatif)
#   GEOFENCE_MAIL_USERNAME      adresse d'envoi SMTP (facultatif)
#   GEOFENCE_MAIL_PASSWORD      mot de passe d'application SMTP (facultatif)
#
# Codes de sortie : 0 succès | 1 échec | 2 prérequis
# ---------------------------------------------------------------------------
set -Eeuo pipefail

APP_ROOT="${GEOFENCE_APP_ROOT:-/opt/geofence}"
DATA_ROOT="${GEOFENCE_DATA_ROOT:-/var/lib/geofence}"
ETC_ROOT="${GEOFENCE_ETC_ROOT:-/etc/geofence}"
LOG_DIR="${GEOFENCE_LOG_DIR:-/var/log/geofence}"
SERVICE_USER="${GEOFENCE_SERVICE_USER:-geofence}"
OPS_REF="${GEOFENCE_OPS_REF:-feat/deploiement-ec2-plateforme}"

REPO_BACKEND="$APP_ROOT/repos/geofence-backend"
REPO_FRONTEND="$APP_ROOT/repos/geofence-frontend"
REPO_BACKEND_URL="${GEOFENCE_REPO_BACKEND_URL:-https://github.com/Djusse/geofence-backend.git}"
REPO_FRONTEND_URL="${GEOFENCE_REPO_FRONTEND_URL:-https://github.com/Djusse/geofence-frontend.git}"
REPO_TOKEN="${GEOFENCE_REPO_TOKEN:-}"
# GEOFENCE_SKIP_GIT=1 : ne touche pas aux dépôts (utile quand le clone est déjà
# à jour et que le dépôt privé n'est pas accessible sans token).
SKIP_GIT="${GEOFENCE_SKIP_GIT:-0}"

log() { printf '%s [setup] %s\n' "$(date -u +%Y-%m-%dT%H:%M:%SZ)" "$*"; }
ok()  { log "OK   $*"; }
warn(){ log "WARN $*"; }
die() { log "ERREUR $*"; exit "${2:-1}"; }

# ---------------------------------------------------------------------------
# Prérequis
# ---------------------------------------------------------------------------
[[ "$(id -u)" -eq 0 ]] || die "ce script doit être exécuté en root (sudo bash $0)" 2
command -v apt-get >/dev/null 2>&1 || die "distribution non supportée (apt-get requis)" 2

export DEBIAN_FRONTEND=noninteractive

# ---------------------------------------------------------------------------
# 1. Paquets
# ---------------------------------------------------------------------------
log "1/8 installation des paquets..."

apt-get update -qq

PG_PACKAGE=""
for candidate in postgresql-16 postgresql-17 postgresql-15 postgresql-14; do
    if apt-cache show "$candidate" >/dev/null 2>&1; then
        PG_PACKAGE="$candidate"
        break
    fi
done
[[ -n "$PG_PACKAGE" ]] || die "aucun paquet PostgreSQL disponible dans les dépôts"
log "     paquet PostgreSQL retenu : $PG_PACKAGE"

apt-get install -y -qq \
    curl wget git unzip openssl ca-certificates gnupg \
    openjdk-21-jdk \
    "$PG_PACKAGE" postgresql-contrib \
    redis-server \
    nginx \
    >/dev/null

if ! command -v node >/dev/null 2>&1 || [[ "$(node -v | sed 's/^v//' | cut -d. -f1)" -lt 20 ]]; then
    log "     installation de Node.js 20 LTS..."
    mkdir -p /etc/apt/keyrings
    curl -fsSL https://deb.nodesource.com/gpgkey/nodesource-repo.gpg.key \
        | gpg --dearmor -o /etc/apt/keyrings/nodesource.gpg
    echo "deb [signed-by=/etc/apt/keyrings/nodesource.gpg] https://deb.nodesource.com/node_20.x nodistro main" \
        > /etc/apt/sources.list.d/nodesource.list
    apt-get update -qq
    apt-get install -y -qq nodejs >/dev/null
fi

systemctl enable --now postgresql redis-server nginx >/dev/null 2>&1 || true
ok "paquets installés (java $(java -version 2>&1 | head -1 | cut -d'"' -f2), node $(node -v), $(psql --version | awk '{print $3}'))"

# ---------------------------------------------------------------------------
# 2. Utilisateur et arborescence
# ---------------------------------------------------------------------------
log "2/8 utilisateur et arborescence..."

id -u "$SERVICE_USER" >/dev/null 2>&1 || useradd -r -m -s /bin/bash "$SERVICE_USER"

# Chemins explicites : la session SSM tourne sous `sh`, qui n'expanse pas les accolades.
mkdir -p "$APP_ROOT/bin" "$APP_ROOT/repos" "$APP_ROOT/releases" "$APP_ROOT/.cache/m2"
mkdir -p "$DATA_ROOT/object-images" "$DATA_ROOT/frontend" "$DATA_ROOT/backups"
mkdir -p "$LOG_DIR" "$ETC_ROOT"

chown -R "$SERVICE_USER:$SERVICE_USER" "$APP_ROOT" "$DATA_ROOT" "$LOG_DIR"
chown root:"$SERVICE_USER" "$ETC_ROOT"
chmod 750 "$ETC_ROOT"
ok "arborescence prête"

# ---------------------------------------------------------------------------
# 3. Dépôts Git
# ---------------------------------------------------------------------------
log "3/8 clone / mise à jour des dépôts..."

clone_or_update() {
    # ATTENTION : ne pas écrire `local ... clone_url="$url"` dans la même
    # déclaration. bash évalue TOUTES les expansions avant d'assigner les
    # variables : `$url` y est encore indéfini, et `set -u` interrompt le
    # script (« url: unbound variable »).
    local url="$1" dir="$2" ref="$3" name="$4"
    local clone_url="$url"
    if [[ -n "$REPO_TOKEN" ]]; then
        clone_url="https://${REPO_TOKEN}@${url#https://}"
    fi
    if [[ -d "$dir/.git" ]]; then
        if (( SKIP_GIT )); then
            ok "     $name : mise à jour Git ignorée (GEOFENCE_SKIP_GIT=1)"
            return 0
        fi
        # Le token éventuellement présent est retiré après chaque opération.
        runuser -u "$SERVICE_USER" -- git -C "$dir" remote set-url origin "$clone_url" 2>/dev/null || true
        if runuser -u "$SERVICE_USER" -- git -C "$dir" fetch --quiet --prune --tags origin; then
            # `fetch` ne modifie PAS l'arbre de travail : sans cette remise à
            # niveau, `install` copierait les binaires de l'ancien clone (c'est
            # exactement ce qui a laissé un geofence-deploy obsolète sur place).
            # Toutes les commandes git tournent en tant que propriétaire du
            # dépôt : en root, git refuse l'arbre (« dubious ownership »).
            if runuser -u "$SERVICE_USER" -- git -C "$dir" reset --hard --quiet "origin/$ref"; then
                local sha
                sha="$(runuser -u "$SERVICE_USER" -- git -C "$dir" rev-parse --short HEAD 2>/dev/null || echo '?')"
                ok "     $name : mis à jour sur origin/$ref ($sha)"
            else
                warn "     $name : reset vers origin/$ref impossible (ref absente ?)"
            fi
        else
            warn "     $name : fetch impossible (dépôt privé sans credential ?)"
        fi
    else
        if runuser -u "$SERVICE_USER" -- git clone --quiet --branch "$ref" "$clone_url" "$dir"; then
            ok "     $name : clone OK ($(runuser -u "$SERVICE_USER" -- git -C "$dir" rev-parse --short HEAD 2>/dev/null || echo '?'))"
        else
            die "clone de $name impossible ($url, ref $ref)"
        fi
    fi
    # Ne jamais laisser le token dans .git/config
    runuser -u "$SERVICE_USER" -- git -C "$dir" remote set-url origin "$url" 2>/dev/null || true
}

clone_or_update "$REPO_BACKEND_URL"  "$REPO_BACKEND"  "$OPS_REF" "backend"
clone_or_update "$REPO_FRONTEND_URL" "$REPO_FRONTEND" "$OPS_REF" "frontend"

# Credential store : indispensable pour que `geofence-deploy` (qui fait un
# `git fetch` en tant que geofence) fonctionne sur un dépôt privé.
if [[ -n "$REPO_TOKEN" ]]; then
    install -d -o "$SERVICE_USER" -g "$SERVICE_USER" -m 700 "/home/$SERVICE_USER"
    printf 'https://%s@github.com\n' "$REPO_TOKEN" \
        > "/home/$SERVICE_USER/.git-credentials"
    chown "$SERVICE_USER:$SERVICE_USER" "/home/$SERVICE_USER/.git-credentials"
    chmod 600 "/home/$SERVICE_USER/.git-credentials"
    runuser -u "$SERVICE_USER" -- git config --global credential.helper store
    ok "credential Git enregistré (mode 600)"
fi

# ---------------------------------------------------------------------------
# 4. Binaires stables
# ---------------------------------------------------------------------------
log "4/8 installation des binaires..."

for bin in geofence-deploy geofence-init-env; do
    src="$REPO_BACKEND/deploy/bin/$bin"
    [[ -f "$src" ]] || die "binaire introuvable : $src (la ref $OPS_REF contient-elle deploy/bin/ ?)"
    install -o root -g "$SERVICE_USER" -m 750 "$src" "$APP_ROOT/bin/$bin"
done
ok "binaires installés dans $APP_ROOT/bin"

# L'entrée de déploiement doit pointer sur OPS_REF : `main` ne contient pas
# encore deploy/deploy.sh, d'où l'échec « No such file or directory ».
sed -i "s|GEOFENCE_OPS_REF:-main|GEOFENCE_OPS_REF:-$OPS_REF|" "$APP_ROOT/bin/geofence-deploy" || true
ok "OPS_REF par défaut = $OPS_REF"

# sudoers : le wrapper est lancé via `sudo -n` par SSM Run Command.
SUDOERS_FILE="/etc/sudoers.d/geofence-deploy"
cat > "$SUDOERS_FILE" <<EOF
# Autorise le pilotage du déploiement via SSM Run Command (sudo non interactif).
ssm-user ALL=(root) NOPASSWD: $APP_ROOT/bin/geofence-deploy
EOF
chmod 440 "$SUDOERS_FILE"
visudo -c -f "$SUDOERS_FILE" >/dev/null || die "syntaxe sudoers invalide dans $SUDOERS_FILE"
ok "sudoers configuré"

# ---------------------------------------------------------------------------
# 5. PostgreSQL
# ---------------------------------------------------------------------------
log "5/8 base de données..."

DB_NAME="geofence"
DB_USER="geofence"

if ! runuser -u postgres -- psql -tAc "SELECT 1 FROM pg_roles WHERE rolname='$DB_USER'" | grep -q 1; then
    runuser -u postgres -- psql -c "CREATE ROLE $DB_USER LOGIN" >/dev/null
    ok "rôle PostgreSQL '$DB_USER' créé"
fi

# Le mot de passe est resynchronisé avec celui de api.env À CHAQUE exécution.
# Nécessaire quand api.env préexiste (généré lors d'un passage antérieur) :
# sans cela le rôle garde un mot de passe différent et psql renvoie
# « password authentication failed » au démarrage de l'API.
sync_db_password() {
    local env_file="$ETC_ROOT/api.env" pass
    [[ -r "$env_file" ]] || return 0
    pass="$(grep -E '^GEOFENCE_DB_PASSWORD=' "$env_file" | head -1 | cut -d= -f2-)"
    [[ -n "$pass" ]] || return 0
    runuser -u postgres -- psql -c "ALTER ROLE $DB_USER WITH PASSWORD '$pass'" >/dev/null
    if PGPASSWORD="$pass" psql -h 127.0.0.1 -U "$DB_USER" -d "$DB_NAME" \
            -tAc 'SELECT 1' >/dev/null 2>&1; then
        ok "mot de passe PostgreSQL synchronisé avec api.env"
    else
        warn "mot de passe PostgreSQL non validé (vérifier pg_hba.conf)"
    fi
}

if ! runuser -u postgres -- psql -tAc "SELECT 1 FROM pg_database WHERE datname='$DB_NAME'" | grep -q 1; then
    runuser -u postgres -- createdb -O "$DB_USER" "$DB_NAME"
    ok "base '$DB_NAME' créée"
fi

# ---------------------------------------------------------------------------
# 6. Fichiers d'environnement
# ---------------------------------------------------------------------------
log "6/8 configuration /etc/geofence..."

PUBLIC_HOST="${GEOFENCE_PUBLIC_HOST:-}"
if [[ -z "$PUBLIC_HOST" ]]; then
    # L'instance est provisionnée avec HttpTokens=required : IMDSv1 (GET direct)
    # est refusé. Il faut d'abord obtenir un jeton de session (IMDSv2).
    IMDS_TOKEN="$(curl -fsS --max-time 3 -X PUT \
        -H 'X-aws-ec2-metadata-token-ttl-seconds: 60' \
        http://169.254.169.254/latest/api/token 2>/dev/null || true)"
    if [[ -n "$IMDS_TOKEN" ]]; then
        PUBLIC_HOST="$(curl -fsS --max-time 3 \
            -H "X-aws-ec2-metadata-token: $IMDS_TOKEN" \
            http://169.254.169.254/latest/meta-data/public-ipv4 2>/dev/null || true)"
    fi
fi
if [[ -z "$PUBLIC_HOST" ]]; then
    # Dernier recours : IP locale de l'interface principale
    PUBLIC_HOST="$(ip -4 -o addr show scope global | awk '{print $4}' | cut -d/ -f1 | head -1)"
fi
[[ -n "$PUBLIC_HOST" ]] || die "impossible de déterminer l'hôte public (utiliser GEOFENCE_PUBLIC_HOST)" 2
log "     hôte public : $PUBLIC_HOST"

API_ENV="$ETC_ROOT/api.env"
if [[ ! -f "$API_ENV" ]]; then
    DB_PASS="$(openssl rand -base64 32 | tr -d '/+=' | head -c 32)"
    JWT_SECRET="$(openssl rand -base64 48 | tr -d '\n')"
    ADMIN_LINK_SECRET="$(openssl rand -hex 32)"
    MAIL_USER="${GEOFENCE_MAIL_USERNAME:-}"
    MAIL_PASS="${GEOFENCE_MAIL_PASSWORD:-}"

    if [[ -n "$MAIL_USER" && -n "$MAIL_PASS" ]]; then
        MAIL_BLOCK="GEOFENCE_MAIL_HOST=smtp.gmail.com
GEOFENCE_MAIL_PORT=465
GEOFENCE_MAIL_USERNAME=$MAIL_USER
GEOFENCE_MAIL_PASSWORD=$MAIL_PASS"
    else
        MAIL_BLOCK="# Email NON configuré : renseigner avant le premier déploiement
# (l'API refuse de démarrer sans GEOFENCE_MAIL_USERNAME/PASSWORD valides)
GEOFENCE_MAIL_HOST=smtp.gmail.com
GEOFENCE_MAIL_PORT=465
GEOFENCE_MAIL_USERNAME=
GEOFENCE_MAIL_PASSWORD="
    fi

    umask 077
    cat > "$API_ENV" <<EOF
# Généré par setup-instance.sh le $(date -u +%Y-%m-%dT%H:%M:%SZ)
# NE PAS COMMITTER. Ce fichier ne vit que sur l'instance EC2.

GEOFENCE_DB_URL=jdbc:postgresql://127.0.0.1:5432/$DB_NAME
GEOFENCE_DB_USERNAME=$DB_USER
GEOFENCE_DB_PASSWORD=$DB_PASS

GEOFENCE_JWT_SECRET=$JWT_SECRET
GEOFENCE_ADMIN_LINK_SECRET=$ADMIN_LINK_SECRET

GEOFENCE_CACHE_TYPE=redis
GEOFENCE_REDIS_HOST=127.0.0.1
GEOFENCE_REDIS_PORT=6379

SERVER_ADDRESS=127.0.0.1
SERVER_PORT=8080

GEOFENCE_IMAGE_STORAGE_ROOT=$DATA_ROOT/object-images
GEOFENCE_PUBLIC_BASE_URL=http://$PUBLIC_HOST

GEOFENCE_CORS_ALLOWED_ORIGINS=http://$PUBLIC_HOST
GEOFENCE_FRONTEND_URL=http://$PUBLIC_HOST

$MAIL_BLOCK
GEOFENCE_ADMIN_LINK_TTL_MINUTES=-1
EOF
    chown root:"$SERVICE_USER" "$API_ENV"
    chmod 640 "$API_ENV"

    ok "api.env créé (secrets générés)"
else
    ok "api.env déjà présent (inchangé)"
fi

# Dans les deux cas, on aligne le rôle PostgreSQL sur le mot de passe du fichier.
sync_db_password

DEPLOY_ENV="$ETC_ROOT/deploy.env"
if [[ ! -f "$DEPLOY_ENV" ]]; then
    cat > "$DEPLOY_ENV" <<EOF
# Paramètres PUBLICS de déploiement (aucun secret ici).
# Généré par setup-instance.sh le $(date -u +%Y-%m-%dT%H:%M:%SZ)

PUBLIC_API_URL=http://$PUBLIC_HOST/v1
PUBLIC_SITE_URL=http://$PUBLIC_HOST
PUBLIC_HOST=$PUBLIC_HOST

BACKEND_HEALTH_URL=http://127.0.0.1:8080/api/health
WEB_HEALTH_URL=http://127.0.0.1:3000/login
EOF
    chown root:root "$DEPLOY_ENV"
    chmod 644 "$DEPLOY_ENV"
    ok "deploy.env créé (http://$PUBLIC_HOST)"
else
    ok "deploy.env déjà présent (inchangé)"
fi

# ---------------------------------------------------------------------------
# 7. systemd + Nginx
# ---------------------------------------------------------------------------
log "7/8 unités systemd et Nginx..."

install -m 644 "$REPO_BACKEND/deploy/systemd/geofence-api.service" /etc/systemd/system/geofence-api.service
install -m 644 "$REPO_BACKEND/deploy/systemd/geofence-web.service" /etc/systemd/system/geofence-web.service
systemctl daemon-reload
ok "unités systemd installées"

install -m 644 "$REPO_BACKEND/deploy/nginx/geofence.conf" /etc/nginx/sites-available/geofence.conf
ln -sfn /etc/nginx/sites-available/geofence.conf /etc/nginx/sites-enabled/geofence.conf
rm -f /etc/nginx/sites-enabled/default
if nginx -t >/dev/null 2>&1; then
    systemctl reload nginx
    ok "Nginx configuré"
else
    nginx -t || true
    warn "configuration Nginx invalide : rechargement ignoré"
fi

# ---------------------------------------------------------------------------
# 8. Récapitulatif
# ---------------------------------------------------------------------------
log "8/8 vérifications finales..."

MARKER="$DATA_ROOT/.provisioned"
echo "$(date -u +%Y-%m-%dT%H:%M:%SZ)" > "$MARKER"
chown "$SERVICE_USER:$SERVICE_USER" "$MARKER"

cat <<EOF

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
✅ Instance prête pour le déploiement
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

  Java          : $(java -version 2>&1 | head -1 | cut -d'"' -f2)
  Node.js       : $(node -v)
  PostgreSQL    : $(psql --version | awk '{print $3}')
  Redis         : $(systemctl is-active redis-server)
  Nginx         : $(systemctl is-active nginx)

  Dépôts        : $REPO_BACKEND
                  $REPO_FRONTEND
  Binaires      : $APP_ROOT/bin/geofence-deploy
                  $APP_ROOT/bin/geofence-init-env
  Secrets       : $API_ENV (640 root:$SERVICE_USER)
  Config        : $DEPLOY_ENV (644 root:root)
  URL publique  : http://$PUBLIC_HOST

⚠️  Si GEOFENCE_MAIL_USERNAME/PASSWORD ne sont pas renseignés :
    sudo nano $API_ENV

▶️  Déploiement depuis CloudShell :
    ./geofence-deploy.sh --first-deploy \\
        --backend-ref $OPS_REF --frontend-ref $OPS_REF

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
EOF
