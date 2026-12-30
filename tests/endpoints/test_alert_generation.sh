#!/usr/bin/env bash
# =============================================================================
#  Tests fonctionnels automatises - Generation d'alertes (ingestion + evaluation)
#  Yowfencer API
#
#  Usage : bash tests/endpoints/test_alert_generation.sh [BASE_URL]
#  Defaut : http://localhost:8080
#
#  Pre-requis : curl, jq (et le serveur demarre sur PostgreSQL/PostGIS).
#  Reference : tests/endpoints/alert_generation_test_scenarios.md
# =============================================================================

set -uo pipefail

BASE_URL="${1:-http://localhost:8080}"
API_USERS="${BASE_URL}/api/users"
API_PLATFORMS="${BASE_URL}/api/platforms"
API_OBJECTS="${BASE_URL}/api/objects"
API_ALERTS="${BASE_URL}/api/alerts"

RED='\033[1;31m'; GREEN='\033[1;32m'; YELLOW='\033[1;33m'; BLUE='\033[1;34m'
CYAN='\033[1;36m'; WHITE='\033[1;37m'; MAGENTA='\033[1;35m'; DIM='\033[2m'; NC='\033[0m'

TOTAL=0; PASSED=0; FAILED=0; FAILED_NAMES=()
NULL_UUID="00000000-0000-0000-0000-000000000000"

section() {
    echo ""
    echo -e "${BLUE}============================================================================${NC}"
    echo -e "${BLUE}  $1${NC}"
    echo -e "${BLUE}============================================================================${NC}"
}

test_header() {
    TOTAL=$((TOTAL + 1))
    echo ""
    echo -e "  ${CYAN}----------------------------------------------------------------------${NC}"
    echo -e "  ${WHITE}TEST ${TOTAL} : $1${NC}"
    echo -e "  ${DIM}$2${NC}"
    echo -e "  ${CYAN}----------------------------------------------------------------------${NC}"
}

assert_http_code() {
    local actual="$1" expected="$2" name="$3"
    if [ "$actual" = "$expected" ]; then
        echo -e "    ${GREEN}[PASS]${NC} Code HTTP : ${actual} (attendu : ${expected})"
        PASSED=$((PASSED + 1))
    else
        echo -e "    ${RED}[FAIL]${NC} Code HTTP : ${actual} (attendu : ${expected})"
        FAILED=$((FAILED + 1)); FAILED_NAMES+=("${name}")
    fi
}

assert_json_field() {
    local body="$1" field="$2" expected="$3"
    local actual
    actual=$(echo "$body" | jq -r ".$field" 2>/dev/null || echo "PARSE_ERROR")
    if [ "$actual" = "$expected" ]; then
        echo -e "    ${GREEN}[PASS]${NC} \$.${field} = \"${actual}\""
        PASSED=$((PASSED + 1))
    else
        echo -e "    ${RED}[FAIL]${NC} \$.${field} = \"${actual}\" (attendu : \"${expected}\")"
        FAILED=$((FAILED + 1)); FAILED_NAMES+=("field ${field}")
    fi
}

assert_ge() {
    local actual="$1" min="$2" name="$3"
    if [ "$actual" -ge "$min" ] 2>/dev/null; then
        echo -e "    ${GREEN}[PASS]${NC} ${name} : ${actual} >= ${min}"
        PASSED=$((PASSED + 1))
    else
        echo -e "    ${RED}[FAIL]${NC} ${name} : ${actual} (attendu >= ${min})"
        FAILED=$((FAILED + 1)); FAILED_NAMES+=("${name}")
    fi
}

assert_eq() {
    local actual="$1" expected="$2" name="$3"
    if [ "$actual" = "$expected" ]; then
        echo -e "    ${GREEN}[PASS]${NC} ${name} : ${actual}"
        PASSED=$((PASSED + 1))
    else
        echo -e "    ${RED}[FAIL]${NC} ${name} : ${actual} (attendu : ${expected})"
        FAILED=$((FAILED + 1)); FAILED_NAMES+=("${name}")
    fi
}

do_post()   { local r; r=$(curl -s -w "\n%{http_code}" -X POST "$1" -H "Content-Type: application/json" -d "$2" 2>/dev/null); RESP_CODE=$(echo "$r" | tail -n 1); RESP_BODY=$(echo "$r" | sed '$d'); }
do_get()    { local r; r=$(curl -s -w "\n%{http_code}" -X GET "$1" -H "Accept: application/json" 2>/dev/null); RESP_CODE=$(echo "$r" | tail -n 1); RESP_BODY=$(echo "$r" | sed '$d'); }
do_put()    { local r; r=$(curl -s -w "\n%{http_code}" -X PUT "$1" -H "Content-Type: application/json" -d "$2" 2>/dev/null); RESP_CODE=$(echo "$r" | tail -n 1); RESP_BODY=$(echo "$r" | sed '$d'); }
do_delete() { local r; r=$(curl -s -w "\n%{http_code}" -X DELETE "$1" 2>/dev/null); RESP_CODE=$(echo "$r" | tail -n 1); RESP_BODY=$(echo "$r" | sed '$d'); }

# Le DTO IngestMeasurementResponse expose "alerts_raised" (snake_case via
# @JsonProperty). Lire ".alertsRaised" renvoyait null sur toutes les
# assertions d'alerte, quel que soit le comportement reel du serveur.
raised() { echo "$RESP_BODY" | jq -r ".alerts_raised // 0" 2>/dev/null || echo "0"; }

print_summary() {
    echo ""
    echo -e "${MAGENTA}============================================================================${NC}"
    echo -e "${MAGENTA}                    BILAN DES TESTS (generation d'alertes)                ${NC}"
    echo -e "${MAGENTA}============================================================================${NC}"
    echo -e "  ${WHITE}Total :${NC}  ${TOTAL}    ${GREEN}Reussis :${NC} ${PASSED}    ${RED}Echoues :${NC} ${FAILED}"
    if [ "${FAILED}" -gt 0 ]; then
        echo -e "  ${RED}RESULTAT : ${FAILED} ASSERTION(S) EN ECHEC${NC}"
        for name in "${FAILED_NAMES[@]}"; do echo -e "    ${RED}-${NC} ${name}"; done
    else
        echo -e "  ${GREEN}RESULTAT : TOUS LES TESTS SONT PASSES${NC}"
    fi
    echo -e "${MAGENTA}============================================================================${NC}"
}

# ===========================================================================
echo ""
echo -e "${WHITE}Yowfencer API - Tests Generation d'Alertes${NC}"
echo -e "${DIM}URL : ${BASE_URL}${NC}"

HEALTH_CODE=$(curl -s -o /dev/null -w "%{http_code}" "${BASE_URL}/api/health" 2>/dev/null || echo "000")
if [ "$HEALTH_CODE" = "000" ]; then
    echo -e "${RED}Serveur inaccessible. Demarrez l'API (PostgreSQL/PostGIS requis).${NC}"
    exit 1
fi
echo -e "${GREEN}Serveur accessible (${HEALTH_CODE}).${NC}"

# ===========================================================================
section "0. PREPARATION (developer, plateforme, objet, parametres, regles)"

SUFFIX=$(date +%s)$RANDOM

do_post "${API_USERS}/register" "{
    \"first_name\": \"AlertDev\", \"last_name\": \"Tester\",
    \"email\": \"alertdev_${SUFFIX}@test.com\", \"username\": \"alertdev_${SUFFIX}\",
    \"password\": \"Password123!\", \"role\": \"DEVELOPER\"
}"
DEV_ID=$(echo "$RESP_BODY" | jq -r ".id")
echo -e "  Developer : ${DEV_ID}"

do_post "${API_USERS}/${DEV_ID}/subscription" '{
    "name": "Alerts Pro", "price_per_month": 20.00, "duration_days": 30,
    "max_platforms": 3, "max_objects_per_platform": 20
}'

do_post "${API_PLATFORMS}" "{\"developer_id\":\"${DEV_ID}\",\"name\":\"Alerts Platform\",\"description\":\"alerts\"}"
PLATFORM_ID=$(echo "$RESP_BODY" | jq -r ".id")
echo -e "  Platform  : ${PLATFORM_ID}"

EXT_ID=$(uuidgen 2>/dev/null || echo "33333333-3333-3333-3333-333333333301")
do_post "${API_PLATFORMS}/${PLATFORM_ID}/objects" "{\"name\":\"Alert Object\",\"external_identifier\":\"${EXT_ID}\"}"
OBJECT_ID=$(echo "$RESP_BODY" | jq -r ".id")
echo -e "  Object    : ${OBJECT_ID}"

PARAM_API="${API_PLATFORMS}/${PLATFORM_ID}/objects/${OBJECT_ID}/parameters"

do_post "${PARAM_API}/string" '{"name":"gear_status","last_value":"{\"value\":\"Marche\"}"}'
PARAM_STR=$(echo "$RESP_BODY" | jq -r ".id")
do_post "${PARAM_API}/numeric" '{"name":"temperature","last_value":"{\"value\":22.5}","storage_precision":0.5}'
PARAM_NUM=$(echo "$RESP_BODY" | jq -r ".id")
do_post "${PARAM_API}/geospatial" '{"name":"position","last_value":"{\"type\":\"Point\",\"coordinates\":[2.35,48.85]}"}'
PARAM_GEO=$(echo "$RESP_BODY" | jq -r ".id")
echo -e "  Param STRING=${PARAM_STR} NUMERIC=${PARAM_NUM} GEO=${PARAM_GEO}"

# Regles : valeur "Panne" declenche une alerte, seuil simple 10..30, zone circulaire 500m
do_post "${PARAM_API}/${PARAM_STR}/possible-values" '{"value":"Marche","triggers_alert":false}'
do_post "${PARAM_API}/${PARAM_STR}/possible-values" '{"value":"Panne","triggers_alert":true}'
do_put  "${PARAM_API}/${PARAM_NUM}/numeric-rules/simple" '{"min_threshold":10,"max_threshold":30,"alert_if_below":true,"alert_if_above":true}'
do_put  "${PARAM_API}/${PARAM_GEO}/geospatial-rules/circle" '{"center":{"type":"Point","coordinates":[2.35,48.85]},"radius_meters":500,"zone_rule_type":"INTERDITE_SORTIE"}'

MEAS_URL="${API_OBJECTS}/${OBJECT_ID}/measures"

# ===========================================================================
section "1. INGESTION NOMINALE (aucune violation)"

test_header "1.1 - Valeurs conformes" "POST measures (temp=20, gear=Marche, pos centre)"
do_post "${MEAS_URL}" '{"temperature":20,"gear_status":"Marche","position":{"lat":48.85,"lng":2.35}}'
assert_http_code "$RESP_CODE" "202" "1.1 HTTP"
assert_eq "$(raised)" "0" "1.1 aucune alerte"
assert_eq "$(echo "$RESP_BODY" | jq -r '.accepted | length')" "3" "1.1 3 acceptes"

# ===========================================================================
section "2. SEUIL SIMPLE NUMERIQUE + ANTI-REBOND"

test_header "2.1 - Depassement max declenche une alerte" "POST temperature=50"
do_post "${MEAS_URL}" '{"temperature":50}'
assert_http_code "$RESP_CODE" "202" "2.1 HTTP"
assert_eq "$(raised)" "1" "2.1 une alerte"

test_header "2.2 - Anti-rebond : meme violation, pas de nouvelle alerte" "POST temperature=55"
do_post "${MEAS_URL}" '{"temperature":55}'
assert_eq "$(raised)" "0" "2.2 anti-rebond"

test_header "2.3 - Retour a la normale (reset etat)" "POST temperature=20"
do_post "${MEAS_URL}" '{"temperature":20}'
assert_eq "$(raised)" "0" "2.3 retour normal"

test_header "2.4 - Nouvelle violation apres retour => nouvelle alerte" "POST temperature=5 (sous min)"
do_post "${MEAS_URL}" '{"temperature":5}'
assert_eq "$(raised)" "1" "2.4 re-alerte"

# ===========================================================================
section "3. CHAINE DE CARACTERES (valeur a alerte)"

test_header "3.1 - Valeur 'Panne' declenche une alerte" "POST gear_status=Panne"
do_post "${MEAS_URL}" '{"gear_status":"Panne"}'
assert_eq "$(raised)" "1" "3.1 alerte string"

test_header "3.2 - Valeur inconnue : acceptee, aucune alerte" "POST gear_status=Inconnu"
do_post "${MEAS_URL}" '{"gear_status":"Inconnu"}'
assert_http_code "$RESP_CODE" "202" "3.2 HTTP"
assert_eq "$(raised)" "0" "3.2 pas d'alerte"
assert_eq "$(echo "$RESP_BODY" | jq -r '.accepted | length')" "1" "3.2 accepte"

# ===========================================================================
section "4. GEOSPATIAL (sortie de zone circulaire)"

test_header "4.1 - Position hors zone declenche une alerte" "POST position eloignee"
do_post "${MEAS_URL}" '{"position":{"lat":48.90,"lng":2.40}}'
assert_eq "$(raised)" "1" "4.1 alerte geo"

# ===========================================================================
section "5. ROBUSTESSE DE L'INGESTION"

test_header "5.1 - Parametre inconnu ignore" "POST {ghost:1}"
do_post "${MEAS_URL}" '{"ghost":1}'
assert_http_code "$RESP_CODE" "202" "5.1 HTTP"
assert_eq "$(echo "$RESP_BODY" | jq -r '.ignored | length')" "1" "5.1 1 ignore"
assert_eq "$(echo "$RESP_BODY" | jq -r '.accepted | length')" "0" "5.1 0 accepte"

test_header "5.2 - Valeur numerique invalide ignoree" "POST temperature=abc"
do_post "${MEAS_URL}" '{"temperature":"abc"}'
assert_http_code "$RESP_CODE" "202" "5.2 HTTP"
assert_eq "$(echo "$RESP_BODY" | jq -r '.ignored | length')" "1" "5.2 ignore"

test_header "5.3 - Objet inexistant => 404" "POST measures objet inconnu"
do_post "${API_OBJECTS}/${NULL_UUID}/measures" '{"temperature":20}'
assert_http_code "$RESP_CODE" "404" "5.3 HTTP"
assert_json_field "$RESP_BODY" "error_code" "OBJECT_NOT_FOUND"

# ===========================================================================
section "6. CONSOMMATION DES ALERTES (filtres, lifecycle)"

test_header "6.1 - Liste des alertes de l'objet" "GET /api/alerts?objectId"
do_get "${API_ALERTS}?objectId=${OBJECT_ID}&size=50"
assert_http_code "$RESP_CODE" "200" "6.1 HTTP"
COUNT=$(echo "$RESP_BODY" | jq 'length')
assert_ge "$COUNT" "4" "6.1 au moins 4 alertes"

test_header "6.2 - Filtre par type de regle (SIMPLE_THRESHOLD)" "GET ?ruleType=SIMPLE_THRESHOLD"
do_get "${API_ALERTS}?objectId=${OBJECT_ID}&ruleType=SIMPLE_THRESHOLD&size=50"
assert_ge "$(echo "$RESP_BODY" | jq 'length')" "2" "6.2 alertes seuil"

test_header "6.3 - Filtre par type de regle (CIRCLE_ZONE)" "GET ?ruleType=CIRCLE_ZONE"
do_get "${API_ALERTS}?objectId=${OBJECT_ID}&ruleType=CIRCLE_ZONE&size=50"
assert_ge "$(echo "$RESP_BODY" | jq 'length')" "1" "6.3 alerte geo"

test_header "6.4 - Resume des compteurs" "GET /api/alerts/summary"
do_get "${API_ALERTS}/summary?objectId=${OBJECT_ID}"
assert_http_code "$RESP_CODE" "200" "6.4 HTTP"
TOTAL_ALERTS=$(echo "$RESP_BODY" | jq -r '.total')
UNREAD_ALERTS=$(echo "$RESP_BODY" | jq -r '.unread')
assert_ge "$TOTAL_ALERTS" "4" "6.4 total"
assert_ge "$UNREAD_ALERTS" "4" "6.4 non lues"

test_header "6.5 - Marquer une alerte comme lue" "POST /api/alerts/{id}/read"
do_get "${API_ALERTS}?objectId=${OBJECT_ID}&status=UNREAD&size=1"
ALERT_ID=$(echo "$RESP_BODY" | jq -r '.[0].id')
do_post "${API_ALERTS}/${ALERT_ID}/read" ''
assert_http_code "$RESP_CODE" "200" "6.5 HTTP"
assert_json_field "$RESP_BODY" "status" "READ"

test_header "6.6 - Recuperer une alerte par id" "GET /api/alerts/{id}"
do_get "${API_ALERTS}/${ALERT_ID}"
assert_http_code "$RESP_CODE" "200" "6.6 HTTP"
assert_json_field "$RESP_BODY" "id" "${ALERT_ID}"

test_header "6.7 - Marquer comme non lue" "POST /api/alerts/{id}/unread"
do_post "${API_ALERTS}/${ALERT_ID}/unread" ''
assert_http_code "$RESP_CODE" "200" "6.7 HTTP"
assert_json_field "$RESP_BODY" "status" "UNREAD"

test_header "6.8 - Tout marquer comme lu (objet)" "POST /api/alerts/read-all"
do_post "${API_ALERTS}/read-all?objectId=${OBJECT_ID}" ''
assert_http_code "$RESP_CODE" "200" "6.8 HTTP"
assert_ge "$(echo "$RESP_BODY" | jq -r '.updated')" "1" "6.8 updated"
do_get "${API_ALERTS}/summary?objectId=${OBJECT_ID}"
assert_eq "$(echo "$RESP_BODY" | jq -r '.unread')" "0" "6.8 0 non lues"

test_header "6.9 - Alerte introuvable => 404" "GET /api/alerts/{inconnu}"
do_get "${API_ALERTS}/${NULL_UUID}"
assert_http_code "$RESP_CODE" "404" "6.9 HTTP"
assert_json_field "$RESP_BODY" "error_code" "ALERT_NOT_FOUND"

test_header "6.10 - Suppression d'une alerte" "DELETE /api/alerts/{id}"
do_delete "${API_ALERTS}/${ALERT_ID}"
assert_http_code "$RESP_CODE" "204" "6.10 HTTP"
do_get "${API_ALERTS}/${ALERT_ID}"
assert_http_code "$RESP_CODE" "404" "6.10 apres suppression"

# ===========================================================================
section "7. ROUTES PORTEES (plateforme, developpeur)"

test_header "7.1 - Alertes par plateforme" "GET /api/platforms/{id}/alerts"
do_get "${API_PLATFORMS}/${PLATFORM_ID}/alerts?size=50"
assert_http_code "$RESP_CODE" "200" "7.1 HTTP"
assert_ge "$(echo "$RESP_BODY" | jq 'length')" "1" "7.1 alertes plateforme"

test_header "7.2 - Alertes par developpeur" "GET /api/developers/{id}/alerts"
do_get "${API_PLATFORMS%/platforms}/developers/${DEV_ID}/alerts?size=50"
assert_http_code "$RESP_CODE" "200" "7.2 HTTP"
assert_ge "$(echo "$RESP_BODY" | jq 'length')" "1" "7.2 alertes developpeur"

print_summary
[ "$FAILED" -eq 0 ]
