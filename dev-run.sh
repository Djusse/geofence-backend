#!/bin/bash
#
# Démarre le backend Spring Boot en local avec hot reload (DevTools).
# PostgreSQL et Redis tournent dans Docker, l'API sur l'hôte.
#
# Les secrets (mot de passe SMTP, JWT, magic-link) sont lus depuis le fichier
# `.env` local, qui n'est JAMAIS commité (voir .gitignore).
#
#   cp .env.example .env      # puis renseigner GEOFENCE_MAIL_PASSWORD
#   ./dev-run.sh
#
set -e

cd "$(dirname "$0")"

# ── Fichier .env local ───────────────────────────────────────────────────────
if [[ -f .env ]]; then
    echo "📄 Chargement de .env"
    set -a          # exporte automatiquement chaque variable affectée
    # shellcheck disable=SC1091
    source .env
    set +a
else
    echo "⚠️  Aucun fichier .env : copie de .env.example"
    echo "   Renseignez GEOFENCE_MAIL_PASSWORD et GEOFENCE_JWT_SECRET avant de relancer."
    cp .env.example .env
    chmod 600 .env
    exit 1
fi

# ── Java : le projet cible Java 21 (pom.xml <java.version>) ──────────────────
# On NE source PAS sdkman-init.sh : il réactive le JDK par défaut de SDKMAN
# (souvent 17), ce qui casse l'exécution du code compilé en Java 21
# (UnsupportedClassVersionError, class file version 65 vs 61).
# Si plusieurs JDK sont installés, pointer JAVA_HOME explicitement :
#   JAVA_HOME=~/.sdkman/candidates/java/21.0.11-tem ./dev-run.sh
if [[ -n "${JAVA_HOME:-}" && -x "$JAVA_HOME/bin/java" ]]; then
    export PATH="$JAVA_HOME/bin:$PATH"
fi

JAVA_MAJOR=$(java -version 2>&1 | sed -E 's/.*version "([0-9]+).*/\1/')
echo "☕ Java: $(java -version 2>&1 | head -1)"
if [[ -z "$JAVA_MAJOR" ]] || (( JAVA_MAJOR < 21 )); then
    echo "❌ Java 21+ requis, Java ${JAVA_MAJOR:-inconnu} détecté."
    echo "   JDK disponibles sous SDKMAN :"
    ls -1 "$HOME/.sdkman/candidates/java" 2>/dev/null | sed 's/^/     /' || true
    echo "   Relancer avec : JAVA_HOME=\$HOME/.sdkman/candidates/java/21.0.11-tem ./dev-run.sh"
    exit 1
fi

# ── Secrets obligatoires : échec explicite plutôt qu'un démarrage silencieux ─
MISSING=()
for key in GEOFENCE_JWT_SECRET GEOFENCE_ADMIN_LINK_SECRET; do
    [[ -n "${!key:-}" ]] || MISSING+=("$key")
done
if (( ${#MISSING[@]} > 0 )); then
    echo "❌ Variables obligatoires absentes de .env : ${MISSING[*]}"
    echo "   Générer par exemple :"
    echo "     GEOFENCE_JWT_SECRET=\$(openssl rand -base64 48)"
    echo "     GEOFENCE_ADMIN_LINK_SECRET=\$(openssl rand -hex 32)"
    exit 1
fi

if [[ -z "${GEOFENCE_MAIL_USERNAME:-}" || -z "${GEOFENCE_MAIL_PASSWORD:-}" ]]; then
    echo "⚠️  Email non configuré : les envois échoueront (l'API démarre quand même)."
fi

# ── PostgreSQL + Redis ───────────────────────────────────────────────────────
if ! docker ps --format '{{.Names}}' | grep -q geofence-postgis; then
    echo "⚠️  Base non démarrée. Lancement de PostgreSQL et Redis..."
    docker compose up -d postgres redis
    echo "⏳ Attente de la base..."
    for _ in $(seq 1 30); do
        if docker exec geofence-postgis pg_isready -U geofence -d geofence >/dev/null 2>&1; then
            break
        fi
        sleep 1
    done
fi

# ── Valeurs par défaut adaptées au Docker Compose local ──────────────────────
export GEOFENCE_DB_URL=${GEOFENCE_DB_URL:-jdbc:postgresql://localhost:5432/geofence}
export GEOFENCE_DB_USERNAME=${GEOFENCE_DB_USERNAME:-geofence}
export GEOFENCE_DB_PASSWORD=${GEOFENCE_DB_PASSWORD:-geofence}
export GEOFENCE_REDIS_HOST=${GEOFENCE_REDIS_HOST:-localhost}
export GEOFENCE_REDIS_PORT=${GEOFENCE_REDIS_PORT:-6379}
export GEOFENCE_CACHE_TYPE=${GEOFENCE_CACHE_TYPE:-redis}
export GEOFENCE_CORS_ALLOWED_ORIGINS=${GEOFENCE_CORS_ALLOWED_ORIGINS:-http://localhost:3000,http://127.0.0.1:3000}
export GEOFENCE_FRONTEND_URL=${GEOFENCE_FRONTEND_URL:-http://localhost:3000}

# ── Lancement ────────────────────────────────────────────────────────────────
echo ""
echo "🚀 Démarrage Spring Boot avec hot reload (DevTools)..."
echo "   API    : http://localhost:8080/api/health"
echo "   Swagger: http://localhost:8080/swagger-ui.html"
echo "   Ctrl+C pour arrêter."
echo ""

./mvnw spring-boot:run
