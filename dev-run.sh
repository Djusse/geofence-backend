#!/bin/bash
#
# Run the Spring Boot app locally with hot reload (DevTools)
# Database and Redis run in Docker, backend runs on host with Java 26.
#
set -e

cd "$(dirname "$0")"

# ── Load Java 26 via SDKMAN ───────────────────────────────────────────────────
if [[ -f "$HOME/.sdkman/bin/sdkman-init.sh" ]]; then
    source "$HOME/.sdkman/bin/sdkman-init.sh"
    sdk use java 26-tem > /dev/null 2>&1 || true
fi

# Confirm Java version
JAVA_VER=$(java -version 2>&1 | head -1)
echo "☕ Java: $JAVA_VER"

if ! java -version 2>&1 | grep -q '"26'; then
    echo "❌ Java 26 requis. Version actuelle: $JAVA_VER"
    echo "   Activez-le manuellement: source ~/.sdkman/bin/sdkman-init.sh && sdk use java 26-tem"
    exit 1
fi

# ── Start DB + Redis if not running ──────────────────────────────────────────
if ! docker ps --format '{{.Names}}' | grep -q geofence-postgis; then
    echo "⚠️  Base de données non démarrée. Lancement de PostgreSQL et Redis..."
    docker compose up -d postgres redis
    echo "⏳ Attente que la base de données soit prête..."
    sleep 5
fi

# ── Environment variables ─────────────────────────────────────────────────────
export GEOFENCE_DB_URL=${GEOFENCE_DB_URL:-jdbc:postgresql://localhost:5432/geofence}
export GEOFENCE_DB_USERNAME=${GEOFENCE_DB_USERNAME:-geofence}
export GEOFENCE_DB_PASSWORD=${GEOFENCE_DB_PASSWORD:-geofence}
export GEOFENCE_REDIS_HOST=${GEOFENCE_REDIS_HOST:-localhost}
export GEOFENCE_REDIS_PORT=${GEOFENCE_REDIS_PORT:-6379}

# ── Launch ─────────────────────────────────────────────────────────────────────
echo ""
echo "🚀 Démarrage Spring Boot avec hot reload (DevTools)..."
echo "   Toute modification de fichier .java recharge automatiquement."
echo "   Ctrl+C pour arrêter."
echo ""

./mvnw spring-boot:run
