#!/usr/bin/env bash
# =============================================================================
#  E2E — SuperAdmin /v1/admin (alignement frontend SuperAdmin)
#
#  Usage : bash tests/endpoints/test_v1_superadmin_e2e.sh [BASE_URL]
#  Defaut : http://localhost:8080
#
#  Compte SuperAdmin (par defaut, voir test_user_management.sh) :
#    GEOFENCE_E2E_SUPERADMIN_EMAIL  (defaut: admin@geofence.com)
#    GEOFENCE_E2E_SUPERADMIN_PASSWORD (defaut: AdminPassword123!)
#
#  Pre-requis : curl, jq — API demarree (./start.sh)
# =============================================================================

set -uo pipefail

BASE_URL="${1:-http://localhost:8080}"
V1="${BASE_URL}/v1"
API_USERS="${BASE_URL}/api/users"

SUPERADMIN_EMAIL="${GEOFENCE_E2E_SUPERADMIN_EMAIL:-admin@geofence.com}"
SUPERADMIN_PASSWORD="${GEOFENCE_E2E_SUPERADMIN_PASSWORD:-AdminPassword123!}"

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

do_put() {
    local url="$1"
    local data="$2"
    local auth_header="${3:-}"
    local response
    response=$(curl -s -w "\n%{http_code}" -X PUT "$url" \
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

obtain_superadmin_jwt() {
    do_post "${V1}/auth/login" "{
      \"email\": \"${SUPERADMIN_EMAIL}\",
      \"motDePasse\": \"${SUPERADMIN_PASSWORD}\",
      \"seRappelerDeMoi\": false
    }"
    if [ "$RESP_CODE" = "200" ]; then
        echo "$RESP_BODY" | jq -r ".token"
        return 0
    fi

    echo -e "  ${DIM}Login SuperAdmin echoue (${RESP_CODE}), tentative creation...${NC}" >&2
    SUFFIX=$(date +%s)
    do_post "${API_USERS}/register" "{
      \"first_name\": \"Super\",
      \"last_name\": \"Admin\",
      \"email\": \"${SUPERADMIN_EMAIL}\",
      \"username\": \"superadmin_e2e\",
      \"password\": \"${SUPERADMIN_PASSWORD}\",
      \"role\": \"SUPER_ADMIN\"
    }"

    do_post "${V1}/auth/login" "{
      \"email\": \"${SUPERADMIN_EMAIL}\",
      \"motDePasse\": \"${SUPERADMIN_PASSWORD}\",
      \"seRappelerDeMoi\": false
    }"
    if [ "$RESP_CODE" = "200" ]; then
        echo "$RESP_BODY" | jq -r ".token"
        return 0
    fi

    echo -e "${RED}Impossible d'obtenir un JWT SuperAdmin.${NC}" >&2
    echo -e "${DIM}Definissez GEOFENCE_E2E_SUPERADMIN_EMAIL / GEOFENCE_E2E_SUPERADMIN_PASSWORD${NC}" >&2
    return 1
}

echo ""
echo -e "${WHITE}Geofence — E2E SuperAdmin /v1/admin${NC}"
echo -e "${DIM}URL : ${BASE_URL}${NC}"

HEALTH_CODE=$(curl -s -o /dev/null -w "%{http_code}" "${BASE_URL}/api/health" 2>/dev/null || echo "000")
if [ "$HEALTH_CODE" = "000" ]; then
    echo -e "${RED}Serveur inaccessible.${NC}"
    exit 1
fi

section "1. AUTHENTIFICATION SUPERADMIN"

JWT=$(obtain_superadmin_jwt) || exit 1
echo -e "  JWT SuperAdmin obtenu pour ${SUPERADMIN_EMAIL}"

test_header "Acces refuse sans JWT" "GET /admin/plateformes sans Authorization"
do_get "${V1}/admin/plateformes"
assert_http_code "$RESP_CODE" "401" || true

test_header "Acces refuse avec JWT invalide" "Token bidon"
do_get "${V1}/admin/plateformes" "invalid.jwt.token"
assert_http_code "$RESP_CODE" "401" || true

section "2. LISTINGS ADMIN"

test_header "Lister plateformes" "GET /v1/admin/plateformes"
do_get "${V1}/admin/plateformes" "$JWT"
assert_http_code "$RESP_CODE" "200" || true
PLATFORM_COUNT=$(echo "$RESP_BODY" | jq 'length')
echo -e "  ${DIM}${PLATFORM_COUNT} plateforme(s)${NC}"

test_header "Lister particuliers" "GET /v1/admin/particuliers"
do_get "${V1}/admin/particuliers" "$JWT"
assert_http_code "$RESP_CODE" "200" || true
INDIVIDUAL_COUNT=$(echo "$RESP_BODY" | jq 'length')
echo -e "  ${DIM}${INDIVIDUAL_COUNT} particulier(s)${NC}"

test_header "Statistiques globales" "GET /v1/admin/statistiques"
do_get "${V1}/admin/statistiques" "$JWT"
assert_http_code "$RESP_CODE" "200" || true
assert_json_not_null "$RESP_BODY" "plateformesActives" || true
assert_json_not_null "$RESP_BODY" "objetsSurveilles" || true

VOLUME_DAYS=$(echo "$RESP_BODY" | jq '.volumeMesures30j | length')
REG_DAYS=$(echo "$RESP_BODY" | jq '.croissanceInscriptions30j | length')
if [ "$VOLUME_DAYS" = "30" ] && [ "$REG_DAYS" = "30" ]; then
    echo -e "    ${GREEN}[PASS]${NC} series 30j presentes (volume=${VOLUME_DAYS}, inscriptions=${REG_DAYS})"
    PASSED=$((PASSED + 1))
else
    echo -e "    ${RED}[FAIL]${NC} series 30j incompletes (volume=${VOLUME_DAYS}, inscriptions=${REG_DAYS})"
    FAILED=$((FAILED + 1))
fi

test_header "Alertes systeme" "GET /v1/admin/alertes-systeme"
do_get "${V1}/admin/alertes-systeme" "$JWT"
assert_http_code "$RESP_CODE" "200" || true
ALERTES_TYPE=$(echo "$RESP_BODY" | jq -r 'type' 2>/dev/null || echo "null")
if [ "$ALERTES_TYPE" = "array" ]; then
    echo -e "    ${GREEN}[PASS]${NC} reponse JSON array ($(echo "$RESP_BODY" | jq 'length') alerte(s))"
    PASSED=$((PASSED + 1))
else
    echo -e "    ${RED}[FAIL]${NC} reponse attendue: array (obtenu ${ALERTES_TYPE})"
    FAILED=$((FAILED + 1))
fi

test_header "Inscriptions recentes" "GET /v1/admin/inscriptions-recentes"
do_get "${V1}/admin/inscriptions-recentes?limite=10" "$JWT"
assert_http_code "$RESP_CODE" "200" || true
INSCRIPTIONS_TYPE=$(echo "$RESP_BODY" | jq -r 'type' 2>/dev/null || echo "null")
if [ "$INSCRIPTIONS_TYPE" = "array" ]; then
    echo -e "    ${GREEN}[PASS]${NC} reponse JSON array ($(echo "$RESP_BODY" | jq 'length') inscription(s))"
    PASSED=$((PASSED + 1))
else
    echo -e "    ${RED}[FAIL]${NC} reponse attendue: array (obtenu ${INSCRIPTIONS_TYPE})"
    FAILED=$((FAILED + 1))
fi

test_header "Plans abonnement" "GET /v1/admin/plans"
do_get "${V1}/admin/plans" "$JWT"
assert_http_code "$RESP_CODE" "200" || true
PLAN_COUNT=$(echo "$RESP_BODY" | jq 'length')
echo -e "  ${DIM}${PLAN_COUNT} plan(s)${NC}"

test_header "Chiffre d affaires" "GET /v1/admin/chiffre-affaires"
do_get "${V1}/admin/chiffre-affaires" "$JWT"
assert_http_code "$RESP_CODE" "200" || true
assert_json_not_null "$RESP_BODY" "mrr" || true
assert_json_not_null "$RESP_BODY" "arr" || true
EVOLUTION_COUNT=$(echo "$RESP_BODY" | jq '.evolution12Mois | length')
if [ "$EVOLUTION_COUNT" = "12" ]; then
    echo -e "    ${GREEN}[PASS]${NC} evolution12Mois contient 12 points"
    PASSED=$((PASSED + 1))
else
    echo -e "    ${RED}[FAIL]${NC} evolution12Mois = ${EVOLUTION_COUNT} (attendu 12)"
    FAILED=$((FAILED + 1))
fi

test_header "Generer rapport global" "POST /v1/rapports/generer"
NOW_ISO=$(date -u +"%Y-%m-%dT%H:%M:%SZ")
DEBUT_ISO=$(date -u -d "30 days ago" +"%Y-%m-%dT%H:%M:%SZ" 2>/dev/null || date -u -v-30d +"%Y-%m-%dT%H:%M:%SZ")
do_post "${V1}/rapports/generer" "{
  \"portee\": \"global\",
  \"plageDate\": { \"debut\": \"${DEBUT_ISO}\", \"fin\": \"${NOW_ISO}\" },
  \"inclureStatistiques\": true,
  \"inclureSeries\": false,
  \"inclureAlertes\": true
}" "$JWT"
assert_http_code "$RESP_CODE" "200" || true
assert_json_field "$RESP_BODY" "portee" "global" || true
assert_json_not_null "$RESP_BODY" "statistiques" || true

test_header "Lister rapports planifies" "GET /v1/rapports/planifies"
do_get "${V1}/rapports/planifies" "$JWT"
assert_http_code "$RESP_CODE" "200" || true
PLANIFIES_TYPE=$(echo "$RESP_BODY" | jq -r 'type' 2>/dev/null || echo "null")
if [ "$PLANIFIES_TYPE" = "array" ]; then
    echo -e "    ${GREEN}[PASS]${NC} reponse JSON array"
    PASSED=$((PASSED + 1))
else
    echo -e "    ${RED}[FAIL]${NC} reponse attendue: array (obtenu ${PLANIFIES_TYPE})"
    FAILED=$((FAILED + 1))
fi

test_header "Creer rapport planifie" "POST /v1/rapports/planifies"
do_post "${V1}/rapports/planifies" "{
  \"titre\": \"E2E Rapport hebdo\",
  \"portee\": \"global\",
  \"frequence\": \"hebdomadaire\",
  \"format\": \"csv\",
  \"emailDestinataire\": \"${SUPERADMIN_EMAIL}\"
}" "$JWT"
assert_http_code "$RESP_CODE" "201" || true
RAPPORT_PLANIFIE_ID=$(echo "$RESP_BODY" | jq -r ".id")
assert_json_field "$RESP_BODY" "portee" "global" || true

if [ -n "$RAPPORT_PLANIFIE_ID" ] && [ "$RAPPORT_PLANIFIE_ID" != "null" ]; then
    test_header "Basculer rapport planifie" "PATCH /v1/rapports/planifies/{id}"
    do_patch "${V1}/rapports/planifies/${RAPPORT_PLANIFIE_ID}" "{\"estActif\": false}" "$JWT"
    assert_http_code "$RESP_CODE" "200" || true
    assert_json_field "$RESP_BODY" "estActif" "false" || true

    test_header "Supprimer rapport planifie" "DELETE /v1/rapports/planifies/{id}"
    do_delete "${V1}/rapports/planifies/${RAPPORT_PLANIFIE_ID}" "$JWT"
    assert_http_code "$RESP_CODE" "204" || true
fi

section "3. PARAMETRES SYSTEME"

test_header "Lire parametres" "GET /v1/admin/parametres"
do_get "${V1}/admin/parametres" "$JWT"
assert_http_code "$RESP_CODE" "200" || true
assert_json_not_null "$RESP_BODY" "seuilAlertesParJourGlobal" || true
assert_json_not_null "$RESP_BODY" "seuilMesuresParMinuteGlobal" || true

ORIGINAL_SEUIL=$(echo "$RESP_BODY" | jq -r ".seuilAlertesParJourGlobal")
NEW_SEUIL=$((ORIGINAL_SEUIL + 1))

test_header "Modifier parametres" "PUT /v1/admin/parametres"
do_put "${V1}/admin/parametres" "{\"seuilAlertesParJourGlobal\": ${NEW_SEUIL}}" "$JWT"
assert_http_code "$RESP_CODE" "200" || true
assert_json_field "$RESP_BODY" "seuilAlertesParJourGlobal" "${NEW_SEUIL}" || true

test_header "Persistance parametres (re-GET)" "Verifie la valeur apres PUT"
do_get "${V1}/admin/parametres" "$JWT"
assert_http_code "$RESP_CODE" "200" || true
assert_json_field "$RESP_BODY" "seuilAlertesParJourGlobal" "${NEW_SEUIL}" || true

do_put "${V1}/admin/parametres" "{\"seuilAlertesParJourGlobal\": ${ORIGINAL_SEUIL}}" "$JWT"

section "4. CRUD PLANS (temporaire)"

CUSTOM_PLAN_ID="plan-e2e-$(date +%s)"
test_header "Creer plan custom" "POST /v1/admin/plans"
do_post "${V1}/admin/plans" "{
  \"id\": \"${CUSTOM_PLAN_ID}\",
  \"nom\": \"E2E Test Plan\",
  \"description\": \"Plan cree par test E2E\",
  \"prix\": 12.50,
  \"devise\": \"EUR\",
  \"periodeFacturation\": \"mensuel\",
  \"typePlan\": \"particulier\",
  \"limites\": {
    \"maxObjets\": 5,
    \"maxParametresParObjet\": 3,
    \"maxAppareilsParObjet\": 2,
    \"retentionDonneesJours\": 30,
    \"maxAlertesParJour\": 50,
    \"limiteRequetesApiParMinute\": 60
  },
  \"fonctionnalites\": [\"Test\"],
  \"estActif\": true,
  \"estRecommande\": false,
  \"createdAt\": \"2024-01-01T00:00:00Z\",
  \"updatedAt\": \"2024-01-01T00:00:00Z\"
}" "$JWT"
assert_http_code "$RESP_CODE" "201" || true
assert_json_field "$RESP_BODY" "id" "${CUSTOM_PLAN_ID}" || true

test_header "Modifier plan custom" "PUT /v1/admin/plans/{id}"
do_put "${V1}/admin/plans/${CUSTOM_PLAN_ID}" "{
  \"nom\": \"E2E Test Plan Updated\",
  \"description\": \"Mis a jour\",
  \"prix\": 15.00,
  \"devise\": \"EUR\",
  \"periodeFacturation\": \"mensuel\",
  \"typePlan\": \"particulier\",
  \"limites\": {
    \"maxObjets\": 5,
    \"maxParametresParObjet\": 3,
    \"maxAppareilsParObjet\": 2,
    \"retentionDonneesJours\": 30,
    \"maxAlertesParJour\": 50,
    \"limiteRequetesApiParMinute\": 60
  },
  \"fonctionnalites\": [\"Test\"],
  \"estActif\": true,
  \"estRecommande\": false,
  \"createdAt\": \"2024-01-01T00:00:00Z\",
  \"updatedAt\": \"2024-01-01T00:00:00Z\"
}" "$JWT"
assert_http_code "$RESP_CODE" "200" || true
assert_json_field "$RESP_BODY" "nom" "E2E Test Plan Updated" || true

test_header "Supprimer plan custom" "DELETE /v1/admin/plans/{id}"
do_delete "${V1}/admin/plans/${CUSTOM_PLAN_ID}" "$JWT"
assert_http_code "$RESP_CODE" "204" || true

section "5. SUSPENSION / REACTIVATION (si comptes disponibles)"

SUFFIX=$(date +%s)
DEV_EMAIL="sa_e2e_dev_${SUFFIX}@test.com"
DEV_PASSWORD="Password123!"

do_post "${API_USERS}/register" "{
  \"first_name\": \"SA\",
  \"last_name\": \"Dev\",
  \"email\": \"${DEV_EMAIL}\",
  \"username\": \"sa_e2e_dev_${SUFFIX}\",
  \"password\": \"${DEV_PASSWORD}\",
  \"role\": \"DEVELOPER\"
}"
DEV_ID=$(echo "$RESP_BODY" | jq -r ".id")

do_post "${BASE_URL}/api/platforms" "{
  \"developer_id\": \"${DEV_ID}\",
  \"name\": \"SA E2E Platform\",
  \"description\": \"Test suspend\"
}"
PLATFORM_ID=$(echo "$RESP_BODY" | jq -r ".id")

if [ -n "$PLATFORM_ID" ] && [ "$PLATFORM_ID" != "null" ]; then
    test_header "Suspendre plateforme" "POST /v1/admin/plateformes/{id}/suspendre"
    do_post "${V1}/admin/plateformes/${PLATFORM_ID}/suspendre" \
        "{\"raison\": \"Test E2E suspension\"}" "$JWT"
    assert_http_code "$RESP_CODE" "200" || true
    assert_json_field "$RESP_BODY" "estSuspendue" "true" || true

    test_header "Reactiver plateforme" "POST /v1/admin/plateformes/{id}/reactiver"
    do_post "${V1}/admin/plateformes/${PLATFORM_ID}/reactiver" "{}" "$JWT"
    assert_http_code "$RESP_CODE" "200" || true
    assert_json_field "$RESP_BODY" "estSuspendue" "false" || true
else
    echo -e "  ${DIM}Plateforme test non creee — suspension ignoree${NC}"
fi

IND_EMAIL="sa_e2e_ind_${SUFFIX}@test.com"
do_post "${API_USERS}/register" "{
  \"first_name\": \"SA\",
  \"last_name\": \"Ind\",
  \"email\": \"${IND_EMAIL}\",
  \"username\": \"sa_e2e_ind_${SUFFIX}\",
  \"password\": \"${DEV_PASSWORD}\",
  \"role\": \"INDIVIDUAL\"
}"
IND_ID=$(echo "$RESP_BODY" | jq -r ".id")

if [ -n "$IND_ID" ] && [ "$IND_ID" != "null" ]; then
    test_header "Suspendre particulier" "POST /v1/admin/particuliers/{id}/suspendre"
    do_post "${V1}/admin/particuliers/${IND_ID}/suspendre" \
        "{\"raison\": \"Test E2E suspension\"}" "$JWT"
    assert_http_code "$RESP_CODE" "200" || true
    assert_json_field "$RESP_BODY" "estSuspendue" "true" || true

    test_header "Reactiver particulier" "POST /v1/admin/particuliers/{id}/reactiver"
    do_post "${V1}/admin/particuliers/${IND_ID}/reactiver" "{}" "$JWT"
    assert_http_code "$RESP_CODE" "200" || true
    assert_json_field "$RESP_BODY" "estSuspendue" "false" || true
fi

section "RESUME"

echo ""
echo -e "${WHITE}Total : ${TOTAL} tests — ${GREEN}${PASSED} passes${NC} — ${RED}${FAILED} echecs${NC}"
if [ "$FAILED" -gt 0 ]; then
    exit 1
fi
exit 0
