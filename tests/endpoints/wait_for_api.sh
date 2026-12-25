#!/usr/bin/env bash
# Attend que l'API Yeofencer reponde sur /api/health (usage : apres ./start.sh).
#
# Usage : bash tests/endpoints/wait_for_api.sh [BASE_URL] [MAX_ATTEMPTS]
# Defaut  : http://localhost:8080, 60 tentatives (3 s d'intervalle)

set -euo pipefail

BASE_URL="${1:-http://localhost:8080}"
MAX_ATTEMPTS="${2:-60}"
HEALTH_URL="${BASE_URL}/api/health"

echo "Attente de l'API sur ${BASE_URL} ..."

for attempt in $(seq 1 "$MAX_ATTEMPTS"); do
    code=$(curl -s -o /dev/null -w "%{http_code}" "$HEALTH_URL" 2>/dev/null || echo "000")
    if [ "$code" = "200" ]; then
        echo "API prete (tentative ${attempt}/${MAX_ATTEMPTS})."
        exit 0
    fi
    sleep 3
done

echo "ERREUR : l'API n'a pas repondu apres ${MAX_ATTEMPTS} tentatives."
exit 1
