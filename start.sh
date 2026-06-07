#!/usr/bin/env bash
#
# Transparent launcher for the geofence stack.
#
# Builds and starts two containers:
#   - geofence-postgis : PostgreSQL 17 + PostGIS 3.5
#   - geofence-api     : the Spring Boot API (port 8080)
#
# Usage:
#   ./start.sh            # build (if needed) and start everything
#   ./start.sh --rebuild  # force a clean rebuild of the API image
#   ./start.sh --logs     # start, then stream the API logs
#   ./start.sh down       # stop and remove the containers
#   ./start.sh reset      # stop and DELETE the database volume (fresh DB)
#
set -euo pipefail

cd "$(dirname "$0")"

API_URL="http://localhost:8080"
READY_PATH="/v3/api-docs"

# --- Colours -----------------------------------------------------------------
if [ -t 1 ]; then
    BLUE='\033[1;34m'; GREEN='\033[1;32m'; RED='\033[1;31m'; YELLOW='\033[1;33m'; NC='\033[0m'
else
    BLUE=''; GREEN=''; RED=''; YELLOW=''; NC=''
fi
info()  { echo -e "${BLUE}==>${NC} $*"; }
ok()    { echo -e "${GREEN}[OK]${NC} $*"; }
warn()  { echo -e "${YELLOW}[!]${NC} $*"; }
fail()  { echo -e "${RED}[X]${NC} $*" >&2; }

# --- Pre-flight checks -------------------------------------------------------
if ! command -v docker >/dev/null 2>&1; then
    fail "Docker n'est pas installe. Installez Docker puis relancez ./start.sh"
    exit 1
fi

if ! docker info >/dev/null 2>&1; then
    fail "Le demon Docker n'est pas demarre (ou droits insuffisants)."
    exit 1
fi

# Resolve the compose command (v2 plugin preferred, legacy binary as fallback).
if docker compose version >/dev/null 2>&1; then
    COMPOSE=(docker compose)
elif command -v docker-compose >/dev/null 2>&1; then
    COMPOSE=(docker-compose)
else
    fail "Ni 'docker compose' ni 'docker-compose' n'est disponible."
    exit 1
fi

# --- Sub-commands ------------------------------------------------------------
case "${1:-up}" in
    down)
        info "Arret des conteneurs..."
        "${COMPOSE[@]}" down
        ok "Conteneurs arretes."
        exit 0
        ;;
    reset)
        warn "Suppression des conteneurs ET du volume de base de donnees..."
        "${COMPOSE[@]}" down -v
        ok "Etat remis a zero."
        exit 0
        ;;
esac

REBUILD=0
NO_CACHE=0
STREAM_LOGS=0
for arg in "$@"; do
    case "$arg" in
        --rebuild) REBUILD=1; NO_CACHE=1 ;;
        --logs)    STREAM_LOGS=1 ;;
        up)        : ;;
        *)         warn "Argument ignore : $arg" ;;
    esac
done

# --- Launch ------------------------------------------------------------------
if [ "$NO_CACHE" -eq 1 ]; then
    info "Reconstruction forcee de l'image API (sans cache)..."
    "${COMPOSE[@]}" build --no-cache api
fi

info "Construction et demarrage de la stack (base de donnees + API)..."
UP_ARGS=(-d)
if [ "$REBUILD" -eq 1 ] || [ "$NO_CACHE" -eq 0 ]; then
    UP_ARGS+=(--build)
fi
"${COMPOSE[@]}" up "${UP_ARGS[@]}"

info "Attente de la disponibilite de l'API sur ${API_URL} ..."
ATTEMPTS=60
for i in $(seq 1 "$ATTEMPTS"); do
    code=$(curl -s -o /dev/null -w "%{http_code}" "${API_URL}${READY_PATH}" 2>/dev/null || echo "000")
    if [ "$code" = "200" ]; then
        ok "API prete."
        break
    fi
    if ! docker ps --format '{{.Names}}' | grep -q '^geofence-api$'; then
        fail "Le conteneur geofence-api s'est arrete. Logs :"
        "${COMPOSE[@]}" logs --tail 40 api
        exit 1
    fi
    sleep 3
    if [ "$i" = "$ATTEMPTS" ]; then
        fail "L'API n'a pas repondu dans le delai imparti. Logs :"
        "${COMPOSE[@]}" logs --tail 40 api
        exit 1
    fi
done

echo
ok "Stack geofence operationnelle."
echo -e "   ${BLUE}API${NC}        : ${API_URL}"
echo -e "   ${BLUE}Swagger UI${NC} : ${API_URL}/swagger-ui.html"
echo -e "   ${BLUE}OpenAPI${NC}    : ${API_URL}${READY_PATH}"
echo -e "   ${BLUE}Base${NC}       : postgresql://localhost:5432/geofence (user: geofence)"
echo
echo -e "   Tests fonctionnels : ${YELLOW}bash tests/endpoints/run_all.sh${NC}"
echo -e "   Arret              : ${YELLOW}./start.sh down${NC}"
echo

if [ "$STREAM_LOGS" -eq 1 ]; then
    "${COMPOSE[@]}" logs -f api
fi
