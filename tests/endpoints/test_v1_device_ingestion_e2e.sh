#!/usr/bin/env bash
# =============================================================================
#  E2E — Ingestion dispositif /v1/mesures (alignement mobile)
#
#  Usage : bash tests/endpoints/test_v1_device_ingestion_e2e.sh [BASE_URL]
#  Defaut : http://localhost:8080
#
#  Pre-requis : curl, jq — API demarree (./start.sh ou mvn spring-boot:run)
# =============================================================================

set -uo pipefail

BASE_URL="${1:-http://localhost:8080}"
V1="${BASE_URL}/v1"
API_USERS="${BASE_URL}/api/users"
API_PLATFORMS="${BASE_URL}/api/platforms"

RED='\033[0;31m'
GREEN='\033[0;32m'
BLUE='\033[0;34m'
CYAN='\033[0;36m'
WHITE='\033[1;37m'
MAGENTA='\033[1;35m'
DIM='\033[2m'
NC='\033[0m'

TOTAL=0
PASSED=0
FAILED=0

section() {
    echo ""
    echo -e "${BLUE}============================================================================${NC}"
    echo -e "${BLUE}  $1${NC}"
    echo -e "${BLUE}============================================================================${NC}"
}

test_header() {
    TOTAL=$((TOTAL + 1))
    echo ""
    echo -e "  ${CYAN}TEST ${TOTAL} : $1${NC}"
    echo -e "  ${DIM}$2${NC}"
}

assert_http_code() {
    local actual="$1"
    local expected="$2"
    if [ "$actual" = "$expected" ]; then
        echo -e "    ${GREEN}[PASS]${NC} HTTP ${actual}"
        PASSED=$((PASSED + 1))
        return 0
    fi
    echo -e "    ${RED}[FAIL]${NC} HTTP ${actual} (attendu ${expected})"
    FAILED=$((FAILED + 1))
    return 1
}

assert_json_field() {
    local body="$1"
    local field="$2"
    local expected="$3"
    local actual
    actual=$(echo "$body" | jq -r ".${field}" 2>/dev/null || echo "null")
    if [ "$actual" = "$expected" ]; then
        echo -e "    ${GREEN}[PASS]${NC} \$.${field} = ${expected}"
        PASSED=$((PASSED + 1))
        return 0
    fi
    echo -e "    ${RED}[FAIL]${NC} \$.${field} = ${actual} (attendu ${expected})"
    FAILED=$((FAILED + 1))
    return 1
}

do_post() {
    local url="$1"
    local data="$2"
    local auth_header="${3:-}"
    local response
    if [ -n "$auth_header" ]; then
        response=$(curl -s -w "\n%{http_code}" -X POST "$url" \
            -H "Content-Type: application/json" \
            -H "Authorization: Bearer ${auth_header}" \
            -d "$data" 2>/dev/null)
    else
        response=$(curl -s -w "\n%{http_code}" -X POST "$url" \
            -H "Content-Type: application/json" \
            -d "$data" 2>/dev/null)
    fi
    RESP_CODE=$(echo "$response" | tail -n 1)
    RESP_BODY=$(echo "$response" | sed '$d')
}

do_get() {
    local url="$1"
    local auth_header="${2:-}"
    local response
    if [ -n "$auth_header" ]; then
        response=$(curl -s -w "\n%{http_code}" -X GET "$url" \
            -H "Accept: application/json" \
            -H "Authorization: Bearer ${auth_header}" 2>/dev/null)
    else
        response=$(curl -s -w "\n%{http_code}" -X GET "$url" \
            -H "Accept: application/json" 2>/dev/null)
    fi
    RESP_CODE=$(echo "$response" | tail -n 1)
    RESP_BODY=$(echo "$response" | sed '$d')
}

do_put() {
    local url="$1"
    local data="${2:-}"
    local auth_header="${3:-}"
    local response
    if [ -n "$auth_header" ]; then
        response=$(curl -s -w "\n%{http_code}" -X PUT "$url" \
            -H "Content-Type: application/json" \
            -H "Authorization: Bearer ${auth_header}" \
            -d "$data" 2>/dev/null)
    else
        response=$(curl -s -w "\n%{http_code}" -X PUT "$url" \
            -H "Content-Type: application/json" \
            -d "$data" 2>/dev/null)
    fi
    RESP_CODE=$(echo "$response" | tail -n 1)
    RESP_BODY=$(echo "$response" | sed '$d')
}

echo ""
echo -e "${WHITE}Yowfencer — E2E ingestion dispositif /v1/mesures${NC}"
echo -e "${DIM}URL : ${BASE_URL}${NC}"

HEALTH_CODE=$(curl -s -o /dev/null -w "%{http_code}" "${BASE_URL}/api/health" 2>/dev/null || echo "000")
if [ "$HEALTH_CODE" = "000" ]; then
    echo -e "${RED}Serveur inaccessible.${NC}"
    exit 1
fi

section "1. PREPARATION (utilisateur + plateforme + JWT v1)"

SUFFIX=$(date +%s)
EMAIL="mobile_e2e_${SUFFIX}@test.com"
PASSWORD="Password123!"

do_post "${API_USERS}/register" "{
  \"first_name\": \"Mobile\",
  \"last_name\": \"E2E\",
  \"email\": \"${EMAIL}\",
  \"username\": \"mobile_e2e_${SUFFIX}\",
  \"password\": \"${PASSWORD}\",
  \"role\": \"DEVELOPER\"
}"
DEV_ID=$(echo "$RESP_BODY" | jq -r ".id")

do_post "${API_PLATFORMS}" "{
  \"developer_id\": \"${DEV_ID}\",
  \"name\": \"Mobile E2E Platform\",
  \"description\": \"E2E device ingestion\"
}"
PLATFORM_ID=$(echo "$RESP_BODY" | jq -r ".id")

do_post "${V1}/auth/login" "{
  \"email\": \"${EMAIL}\",
  \"motDePasse\": \"${PASSWORD}\",
  \"seRappelerDeMoi\": false
}"
JWT=$(echo "$RESP_BODY" | jq -r ".token")
echo -e "  JWT obtenu pour ${EMAIL}"

section "2. OBJET + APPAREIL + PARAMETRE"

do_post "${V1}/objets" "{\"nom\": \"Capteur mobile E2E\", \"type\": \"Test\"}" "$JWT"
assert_http_code "$RESP_CODE" "201" || true
OBJECT_ID=$(echo "$RESP_BODY" | jq -r ".id")
API_KEY=$(echo "$RESP_BODY" | jq -r ".appareils[0].cleApi")
DEVICE_ID=$(echo "$RESP_BODY" | jq -r ".appareils[0].id")

echo -e "  Objet    : ${OBJECT_ID}"
echo -e "  Cle API  : ${API_KEY:0:16}..."
INGEST_URL="${V1}/mesures/${OBJECT_ID}?apiKey=${API_KEY}"
PING_URL="${V1}/mesures/${OBJECT_ID}/ping?apiKey=${API_KEY}"
MOBILE_LINK="${INGEST_URL}"

do_post "${V1}/objets/${OBJECT_ID}/parametres" "{
  \"nom\": \"temperature\",
  \"type\": \"NUMERIQUE\",
  \"derniereValeur\": \"0\"
}" "$JWT"
assert_http_code "$RESP_CODE" "201" || true
PARAM_NUM_ID=$(echo "$RESP_BODY" | jq -r ".id")

do_post "${V1}/objets/${OBJECT_ID}/parametres" "{
  \"nom\": \"position\",
  \"type\": \"GEOSPATIAL\",
  \"derniereValeur\": \"0,0\"
}" "$JWT"
assert_http_code "$RESP_CODE" "201" || true
PARAM_GEO_ID=$(echo "$RESP_BODY" | jq -r ".id")

section "3. PING + INGESTION (contrat mobile)"

NOW=$(date -u +"%Y-%m-%dT%H:%M:%SZ")
TS_NUM=$(date -u -d "3 minutes ago" +"%Y-%m-%dT%H:%M:%SZ" 2>/dev/null || date -u -v-3M +"%Y-%m-%dT%H:%M:%SZ")
TS_GEO=$(date -u -d "2 minutes ago" +"%Y-%m-%dT%H:%M:%SZ" 2>/dev/null || date -u -v-2M +"%Y-%m-%dT%H:%M:%SZ")
TS_LOT_NUM=$(date -u -d "1 minute ago" +"%Y-%m-%dT%H:%M:%SZ" 2>/dev/null || date -u -v-1M +"%Y-%m-%dT%H:%M:%SZ")
TS_LOT_GEO="$NOW"

test_header "Ping connectivite" "GET /v1/mesures/{id}/ping"
do_get "${PING_URL}"
assert_http_code "$RESP_CODE" "200" || true
assert_json_field "$RESP_BODY" "ok" "true" || true

test_header "Ingestion numerique" "POST /v1/mesures/{id}"
do_post "${INGEST_URL}" "{
  \"parametreId\": \"${PARAM_NUM_ID}\",
  \"valeur\": 24.5,
  \"timestamp\": \"${TS_NUM}\",
  \"metadonnees\": { \"plateforme\": \"android\", \"version\": \"1.0.0\" }
}"
assert_http_code "$RESP_CODE" "200" || true
assert_json_field "$RESP_BODY" "accepte" "true" || true

test_header "Ingestion geospatiale (lat/lng)" "POST /v1/mesures/{id}"
do_post "${INGEST_URL}" "{
  \"parametreId\": \"${PARAM_GEO_ID}\",
  \"valeur\": { \"lat\": 48.8566, \"lng\": 2.3522 },
  \"timestamp\": \"${TS_GEO}\"
}"
assert_http_code "$RESP_CODE" "200" || true
assert_json_field "$RESP_BODY" "accepte" "true" || true

LOT_URL="${V1}/mesures/${OBJECT_ID}/lot?apiKey=${API_KEY}"
test_header "Ingestion lot (batch mobile)" "POST /v1/mesures/{id}/lot"
do_post "${LOT_URL}" "{
  \"mesures\": [
    {
      \"parametreId\": \"${PARAM_NUM_ID}\",
      \"valeur\": 25.0,
      \"timestamp\": \"${TS_LOT_NUM}\"
    },
    {
      \"parametreId\": \"${PARAM_GEO_ID}\",
      \"valeur\": { \"lat\": 48.86, \"lng\": 2.35 },
      \"timestamp\": \"${TS_LOT_GEO}\"
    }
  ]
}"
assert_http_code "$RESP_CODE" "200" || true
assert_json_field "$RESP_BODY" "accepte" "2" || true

section "4. VERIFICATION HISTORIQUE (JWT)"

START=$(date -u -d "1 hour ago" +"%Y-%m-%dT%H:%M:%SZ" 2>/dev/null || date -u -v-1H +"%Y-%m-%dT%H:%M:%SZ")
NOW=$(date -u +"%Y-%m-%dT%H:%M:%SZ")

test_header "Historique mesures numeriques" "GET /v1/objets/{id}/mesures"
do_get "${V1}/objets/${OBJECT_ID}/mesures?parametreId=${PARAM_NUM_ID}&dateDebut=${START}&dateFin=${NOW}" "$JWT"
assert_http_code "$RESP_CODE" "200" || true
HIST_LEN=$(echo "$RESP_BODY" | jq 'length' 2>/dev/null || echo "0")
if [ "$HIST_LEN" -ge 1 ]; then
    echo -e "    ${GREEN}[PASS]${NC} ${HIST_LEN} mesure(s) en historique"
    PASSED=$((PASSED + 1))
else
    echo -e "    ${RED}[FAIL]${NC} historique vide"
    FAILED=$((FAILED + 1))
fi

section "5. CAS D'ERREUR"

test_header "401 cle API invalide" "GET ping"
do_get "${V1}/mesures/${OBJECT_ID}/ping?apiKey=dev_invalid_key_00000000"
assert_http_code "$RESP_CODE" "401" || true

test_header "403 appareil inactif" "deactivate + ping"
do_put "${API_PLATFORMS}/${PLATFORM_ID}/objects/${OBJECT_ID}/devices/${DEVICE_ID}/deactivate"
do_get "${PING_URL}"
assert_http_code "$RESP_CODE" "403" || true

section "6. LIEN MOBILE"

EMULATOR_LINK="${MOBILE_LINK//localhost/10.0.2.2}"

echo ""
echo -e "${WHITE}Lien a coller dans l'app mobile :${NC}"
echo -e "${CYAN}${MOBILE_LINK}${NC}"
echo ""
echo -e "${DIM}Emulateur Android (10.0.2.2) :${NC}"
echo -e "${CYAN}${EMULATOR_LINK}${NC}"
echo ""
echo -e "${DIM}Variables Expo pour test local :${NC}"
echo -e "  EXPO_PUBLIC_ALLOW_LOCAL_DEV_LINK=true"
echo -e "  (copier .env.example vers .env puis relancer Expo)"
echo ""
echo -e "${DIM}Simulation curl (sans Expo) :${NC}"
echo -e "  bash scripts/simulate-transmission.sh \\"
echo -e "    \"${MOBILE_LINK}\" \\"
echo -e "    ${PARAM_NUM_ID} ${PARAM_GEO_ID}"
echo ""
echo -e "${DIM}Parametres a mapper :${NC}"
echo -e "  temperature → ${PARAM_NUM_ID}"
echo -e "  position    → ${PARAM_GEO_ID}"

echo ""
echo -e "${MAGENTA}============================================================================${NC}"
echo -e "  Total : ${TOTAL}  ${GREEN}OK : ${PASSED}${NC}  ${RED}KO : ${FAILED}${NC}"
if [ "$FAILED" -gt 0 ]; then
    echo -e "  ${RED}ECHEC${NC}"
    exit 1
fi
echo -e "  ${GREEN}SUCCES${NC}"
exit 0
