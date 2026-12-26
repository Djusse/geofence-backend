#!/usr/bin/env bash
# =============================================================================
#  E2E — Particulier /v1/abonnement + /v1/profil (alignement frontend Phase 8)
#
#  Usage : bash tests/endpoints/test_v1_utilisateur_e2e.sh [BASE_URL]
#  Defaut : http://localhost:8080
#
#  Pre-requis : curl, jq — API demarree (./start.sh)
# =============================================================================

set -uo pipefail

BASE_URL="${1:-http://localhost:8080}"
V1="${BASE_URL}/v1"
API_USERS="${BASE_URL}/api/users"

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

echo ""
echo -e "${WHITE}Yowfencer — E2E Particulier /v1/abonnement + /v1/profil${NC}"
echo -e "${DIM}URL : ${BASE_URL}${NC}"

HEALTH_CODE=$(curl -s -o /dev/null -w "%{http_code}" "${BASE_URL}/api/health" 2>/dev/null || echo "000")
if [ "$HEALTH_CODE" = "000" ]; then
    echo -e "${RED}Serveur inaccessible.${NC}"
    exit 1
fi

section "1. PREPARATION (particulier + JWT v1)"

SUFFIX=$(date +%s)
EMAIL="user_e2e_${SUFFIX}@test.com"
PASSWORD="Password123!"

do_post "${API_USERS}/register" "{
  \"first_name\": \"Jean\",
  \"last_name\": \"Dupont\",
  \"email\": \"${EMAIL}\",
  \"username\": \"user_e2e_${SUFFIX}\",
  \"password\": \"${PASSWORD}\",
  \"role\": \"INDIVIDUAL\"
}"

do_post "${V1}/auth/login" "{
  \"email\": \"${EMAIL}\",
  \"motDePasse\": \"${PASSWORD}\",
  \"seRappelerDeMoi\": false
}"
JWT=$(echo "$RESP_BODY" | jq -r ".token")

if [ -z "$JWT" ] || [ "$JWT" = "null" ]; then
    echo -e "${RED}Impossible d'obtenir un JWT particulier.${NC}"
    exit 1
fi

section "2. ABONNEMENT"

test_header "Plans publics particulier" "GET /v1/plans?typePlan=PARTICULIER"
do_get "${V1}/plans?typePlan=PARTICULIER"
assert_http_code "$RESP_CODE" "200" || true
PLAN_COUNT=$(echo "$RESP_BODY" | jq 'length')
if [ "$PLAN_COUNT" -gt 0 ] 2>/dev/null; then
    echo -e "    ${GREEN}[PASS]${NC} ${PLAN_COUNT} plan(s) particulier"
    PASSED=$((PASSED + 1))
else
    echo -e "    ${RED}[FAIL]${NC} aucun plan particulier"
    FAILED=$((FAILED + 1))
fi

test_header "Abonnement actif" "GET /v1/abonnement"
do_get "${V1}/abonnement" "$JWT"
assert_http_code "$RESP_CODE" "200" || true
assert_json_not_null "$RESP_BODY" "planId" || true
assert_json_not_null "$RESP_BODY" "utilisation" || true

test_header "Historique abonnement" "GET /v1/abonnement/historique"
do_get "${V1}/abonnement/historique" "$JWT"
assert_http_code "$RESP_CODE" "200" || true
HIST_TYPE=$(echo "$RESP_BODY" | jq -r 'type' 2>/dev/null || echo "null")
if [ "$HIST_TYPE" = "array" ]; then
    echo -e "    ${GREEN}[PASS]${NC} reponse JSON array"
    PASSED=$((PASSED + 1))
else
    echo -e "    ${RED}[FAIL]${NC} reponse attendue: array (obtenu ${HIST_TYPE})"
    FAILED=$((FAILED + 1))
fi

section "3. PROFIL"

test_header "Mettre a jour profil" "PATCH /v1/profil"
do_patch "${V1}/profil" "{\"prenom\": \"Jean-Paul\", \"nom\": \"Martin\"}" "$JWT"
assert_http_code "$RESP_CODE" "200" || true
assert_json_not_null "$RESP_BODY" "prenom" || true

test_header "Sessions de connexion" "GET /v1/profil/sessions"
do_get "${V1}/profil/sessions" "$JWT"
assert_http_code "$RESP_CODE" "200" || true
SESSIONS_TYPE=$(echo "$RESP_BODY" | jq -r 'type' 2>/dev/null || echo "null")
if [ "$SESSIONS_TYPE" = "array" ]; then
    echo -e "    ${GREEN}[PASS]${NC} reponse JSON array"
    PASSED=$((PASSED + 1))
else
    echo -e "    ${RED}[FAIL]${NC} reponse attendue: array (obtenu ${SESSIONS_TYPE})"
    FAILED=$((FAILED + 1))
fi

test_header "Deconnecter autres sessions" "POST /v1/profil/sessions/deconnecter-autres"
do_post "${V1}/profil/sessions/deconnecter-autres" "{}" "$JWT"
assert_http_code "$RESP_CODE" "204" || true

section "RESUME"

echo ""
echo -e "${WHITE}Total : ${TOTAL} tests — ${GREEN}${PASSED} passes${NC} — ${RED}${FAILED} echecs${NC}"
if [ "$FAILED" -gt 0 ]; then
    exit 1
fi
exit 0
