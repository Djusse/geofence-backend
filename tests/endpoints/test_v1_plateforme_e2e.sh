#!/usr/bin/env bash
# =============================================================================
#  E2E — OrgAdmin /v1/plateforme (alignement frontend OrgAdmin)
#
#  Usage : bash tests/endpoints/test_v1_plateforme_e2e.sh [BASE_URL]
#  Defaut : http://localhost:8080
#
#  Pre-requis : curl, jq — API demarree (./start.sh)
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

assert_json_not_null() {
    local body="$1"
    local field="$2"
    local actual
    actual=$(echo "$body" | jq -r ".${field}" 2>/dev/null || echo "null")
    if [ "$actual" != "null" ] && [ -n "$actual" ]; then
        echo -e "    ${GREEN}[PASS]${NC} \$.${field} present"
        PASSED=$((PASSED + 1))
        return 0
    fi
    echo -e "    ${RED}[FAIL]${NC} \$.${field} absent ou null"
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

do_patch() {
    local url="$1"
    local data="$2"
    local auth_header="${3:-}"
    local response
    response=$(curl -s -w "\n%{http_code}" -X PATCH "$url" \
        -H "Content-Type: application/json" \
        -H "Authorization: Bearer ${auth_header}" \
        -d "$data" 2>/dev/null)
    RESP_CODE=$(echo "$response" | tail -n 1)
    RESP_BODY=$(echo "$response" | sed '$d')
}

do_delete() {
    local url="$1"
    local auth_header="${2:-}"
    local response
    response=$(curl -s -w "\n%{http_code}" -X DELETE "$url" \
        -H "Authorization: Bearer ${auth_header}" 2>/dev/null)
    RESP_CODE=$(echo "$response" | tail -n 1)
    RESP_BODY=$(echo "$response" | sed '$d')
}

echo ""
echo -e "${WHITE}Yowfencer — E2E OrgAdmin /v1/plateforme${NC}"
echo -e "${DIM}URL : ${BASE_URL}${NC}"

HEALTH_CODE=$(curl -s -o /dev/null -w "%{http_code}" "${BASE_URL}/api/health" 2>/dev/null || echo "000")
if [ "$HEALTH_CODE" = "000" ]; then
    echo -e "${RED}Serveur inaccessible.${NC}"
    exit 1
fi

section "1. PREPARATION (developer + plateforme + JWT v1)"

SUFFIX=$(date +%s)
EMAIL="org_e2e_${SUFFIX}@test.com"
PASSWORD="Password123!"

do_post "${API_USERS}/register" "{
  \"first_name\": \"Org\",
  \"last_name\": \"Admin\",
  \"email\": \"${EMAIL}\",
  \"username\": \"org_e2e_${SUFFIX}\",
  \"password\": \"${PASSWORD}\",
  \"role\": \"DEVELOPER\"
}"
DEV_ID=$(echo "$RESP_BODY" | jq -r ".id")

do_post "${API_PLATFORMS}" "{
  \"developer_id\": \"${DEV_ID}\",
  \"name\": \"Org E2E Platform\",
  \"description\": \"Test OrgAdmin v1\"
}"
PLATFORM_ID=$(echo "$RESP_BODY" | jq -r ".id")

do_post "${V1}/auth/login" "{
  \"email\": \"${EMAIL}\",
  \"motDePasse\": \"${PASSWORD}\",
  \"seRappelerDeMoi\": false
}"
JWT=$(echo "$RESP_BODY" | jq -r ".token")

if [ -z "$JWT" ] || [ "$JWT" = "null" ]; then
    echo -e "${RED}Impossible d'obtenir un JWT developer.${NC}"
    exit 1
fi

section "2. ACCES /v1/plateforme"

test_header "Acces refuse sans JWT" "GET /v1/plateforme sans Authorization"
do_get "${V1}/plateforme"
assert_http_code "$RESP_CODE" "401" || true

test_header "Profil plateforme" "GET /v1/plateforme"
do_get "${V1}/plateforme" "$JWT"
assert_http_code "$RESP_CODE" "200" || true
assert_json_not_null "$RESP_BODY" "id" || true
assert_json_not_null "$RESP_BODY" "nom" || true

test_header "Statistiques organisation" "GET /v1/plateforme/statistiques"
do_get "${V1}/plateforme/statistiques" "$JWT"
assert_http_code "$RESP_CODE" "200" || true
assert_json_not_null "$RESP_BODY" "objetsSurveilles" || true
assert_json_not_null "$RESP_BODY" "mesuresAujourdhui" || true
TENDANCE_COUNT=$(echo "$RESP_BODY" | jq '.tendanceMesures7j | length')
if [ "$TENDANCE_COUNT" = "7" ]; then
    echo -e "    ${GREEN}[PASS]${NC} tendanceMesures7j contient 7 points"
    PASSED=$((PASSED + 1))
else
    echo -e "    ${RED}[FAIL]${NC} tendanceMesures7j = ${TENDANCE_COUNT} (attendu 7)"
    FAILED=$((FAILED + 1))
fi

test_header "Appareils inactifs" "GET /v1/plateforme/appareils-inactifs"
do_get "${V1}/plateforme/appareils-inactifs?limite=10" "$JWT"
assert_http_code "$RESP_CODE" "200" || true
INACTIFS_TYPE=$(echo "$RESP_BODY" | jq -r 'type' 2>/dev/null || echo "null")
if [ "$INACTIFS_TYPE" = "array" ]; then
    echo -e "    ${GREEN}[PASS]${NC} reponse JSON array"
    PASSED=$((PASSED + 1))
else
    echo -e "    ${RED}[FAIL]${NC} reponse attendue: array (obtenu ${INACTIFS_TYPE})"
    FAILED=$((FAILED + 1))
fi

section "3. TEMPLATES"

test_header "Lister templates" "GET /v1/plateforme/templates"
do_get "${V1}/plateforme/templates" "$JWT"
assert_http_code "$RESP_CODE" "200" || true

test_header "Creer template" "POST /v1/plateforme/templates"
do_post "${V1}/plateforme/templates" "{
  \"nom\": \"E2E Template\",
  \"description\": \"Cree par test E2E\",
  \"typesParametres\": [
    { \"nom\": \"temperature\", \"type\": \"NUMERIQUE\", \"obligatoire\": true, \"unite\": \"°C\" }
  ]
}" "$JWT"
assert_http_code "$RESP_CODE" "201" || true
TEMPLATE_ID=$(echo "$RESP_BODY" | jq -r ".id")
assert_json_field "$RESP_BODY" "nom" "E2E Template" || true

if [ -n "$TEMPLATE_ID" ] && [ "$TEMPLATE_ID" != "null" ]; then
    test_header "Modifier template" "PATCH /v1/plateforme/templates/{id}"
    do_patch "${V1}/plateforme/templates/${TEMPLATE_ID}" "{\"nom\": \"E2E Template Updated\"}" "$JWT"
    assert_http_code "$RESP_CODE" "200" || true
    assert_json_field "$RESP_BODY" "nom" "E2E Template Updated" || true

    test_header "Supprimer template" "DELETE /v1/plateforme/templates/{id}"
    do_delete "${V1}/plateforme/templates/${TEMPLATE_ID}" "$JWT"
    assert_http_code "$RESP_CODE" "204" || true
fi

section "4. WEBHOOK ET CLES API"

test_header "Configuration webhook" "GET /v1/plateforme/webhook"
do_get "${V1}/plateforme/webhook" "$JWT"
assert_http_code "$RESP_CODE" "200" || true

test_header "Livraisons webhook" "GET /v1/plateforme/webhook/livraisons"
do_get "${V1}/plateforme/webhook/livraisons" "$JWT"
assert_http_code "$RESP_CODE" "200" || true
LIVRAISONS_TYPE=$(echo "$RESP_BODY" | jq -r 'type' 2>/dev/null || echo "null")
if [ "$LIVRAISONS_TYPE" = "array" ]; then
    echo -e "    ${GREEN}[PASS]${NC} reponse JSON array"
    PASSED=$((PASSED + 1))
else
    echo -e "    ${RED}[FAIL]${NC} reponse attendue: array (obtenu ${LIVRAISONS_TYPE})"
    FAILED=$((FAILED + 1))
fi

test_header "Lister cles API" "GET /v1/plateforme/cles-api"
do_get "${V1}/plateforme/cles-api" "$JWT"
assert_http_code "$RESP_CODE" "200" || true

test_header "Generer cle API" "POST /v1/plateforme/cles-api"
do_post "${V1}/plateforme/cles-api" "{\"nom\": \"E2E Integration Key\"}" "$JWT"
assert_http_code "$RESP_CODE" "201" || true
KEY_ID=$(echo "$RESP_BODY" | jq -r ".id")
assert_json_not_null "$RESP_BODY" "cleComplete" || true

if [ -n "$KEY_ID" ] && [ "$KEY_ID" != "null" ]; then
    test_header "Revoquer cle API" "DELETE /v1/plateforme/cles-api/{id}"
    do_delete "${V1}/plateforme/cles-api/${KEY_ID}" "$JWT"
    assert_http_code "$RESP_CODE" "204" || true
fi

section "5. RAPPORT PLATEFORME (OrgAdmin)"

test_header "Generer rapport plateforme" "POST /v1/rapports/generer"
NOW_ISO=$(date -u +"%Y-%m-%dT%H:%M:%SZ")
DEBUT_ISO=$(date -u -d "7 days ago" +"%Y-%m-%dT%H:%M:%SZ" 2>/dev/null || date -u -v-7d +"%Y-%m-%dT%H:%M:%SZ")
do_post "${V1}/rapports/generer" "{
  \"portee\": \"plateforme\",
  \"plageDate\": { \"debut\": \"${DEBUT_ISO}\", \"fin\": \"${NOW_ISO}\" },
  \"inclureStatistiques\": true,
  \"inclureSeries\": false,
  \"inclureAlertes\": true
}" "$JWT"
assert_http_code "$RESP_CODE" "200" || true
assert_json_field "$RESP_BODY" "portee" "plateforme" || true

section "RESUME"

echo ""
echo -e "${WHITE}Total : ${TOTAL} tests — ${GREEN}${PASSED} passes${NC} — ${RED}${FAILED} echecs${NC}"
if [ "$FAILED" -gt 0 ]; then
    exit 1
fi
exit 0
