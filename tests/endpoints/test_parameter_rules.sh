#!/usr/bin/env bash
# =============================================================================
#  Tests fonctionnels automatises - Regles de parametres (STRING/NUMERIC/GEO)
#  Yowfencer API
#
#  Usage : bash tests/endpoints/test_parameter_rules.sh [BASE_URL]
#  Defaut : http://localhost:8080
#
#  Pre-requis : curl, jq (et le serveur demarre sur PostgreSQL/PostGIS).
#  Reference : tests/endpoints/parameter_rules_test_scenarios.md
# =============================================================================

set -uo pipefail

BASE_URL="${1:-http://localhost:8080}"
API_USERS="${BASE_URL}/api/users"
API_PLATFORMS="${BASE_URL}/api/platforms"

RED='\033[1;31m'
GREEN='\033[1;32m'
YELLOW='\033[1;33m'
BLUE='\033[1;34m'
CYAN='\033[1;36m'
WHITE='\033[1;37m'
MAGENTA='\033[1;35m'
DIM='\033[2m'
NC='\033[0m'

TOTAL=0
PASSED=0
FAILED=0
FAILED_NAMES=()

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

assert_json_not_null() {
    local body="$1" field="$2"
    local actual
    actual=$(echo "$body" | jq -r ".$field" 2>/dev/null || echo "null")
    if [ "$actual" != "null" ] && [ "$actual" != "" ]; then
        echo -e "    ${GREEN}[PASS]${NC} \$.${field} non null (\"${actual}\")"
        PASSED=$((PASSED + 1))
    else
        echo -e "    ${RED}[FAIL]${NC} \$.${field} est null ou vide"
        FAILED=$((FAILED + 1)); FAILED_NAMES+=("not-null ${field}")
    fi
}

assert_json_array_length() {
    local body="$1" expected="$2" name="$3"
    local len
    len=$(echo "$body" | jq 'length' 2>/dev/null || echo "ERR")
    if [ "$len" = "$expected" ]; then
        echo -e "    ${GREEN}[PASS]${NC} Longueur tableau = ${len} (attendu : ${expected})"
        PASSED=$((PASSED + 1))
    else
        echo -e "    ${RED}[FAIL]${NC} Longueur tableau = ${len} (attendu : ${expected})"
        FAILED=$((FAILED + 1)); FAILED_NAMES+=("${name}")
    fi
}

do_post()   { local r; r=$(curl -s -w "\n%{http_code}" -X POST "$1" -H "Content-Type: application/json" -d "$2" 2>/dev/null); RESP_CODE=$(echo "$r" | tail -n 1); RESP_BODY=$(echo "$r" | sed '$d'); }
do_get()    { local r; r=$(curl -s -w "\n%{http_code}" -X GET "$1" -H "Accept: application/json" 2>/dev/null); RESP_CODE=$(echo "$r" | tail -n 1); RESP_BODY=$(echo "$r" | sed '$d'); }
do_put()    { local r; if [ -n "${2:-}" ]; then r=$(curl -s -w "\n%{http_code}" -X PUT "$1" -H "Content-Type: application/json" -d "$2" 2>/dev/null); else r=$(curl -s -w "\n%{http_code}" -X PUT "$1" 2>/dev/null); fi; RESP_CODE=$(echo "$r" | tail -n 1); RESP_BODY=$(echo "$r" | sed '$d'); }
do_delete() { local r; r=$(curl -s -w "\n%{http_code}" -X DELETE "$1" 2>/dev/null); RESP_CODE=$(echo "$r" | tail -n 1); RESP_BODY=$(echo "$r" | sed '$d'); }

print_summary() {
    echo ""
    echo -e "${MAGENTA}============================================================================${NC}"
    echo -e "${MAGENTA}                    BILAN DES TESTS (regles de parametres)                ${NC}"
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
echo -e "${WHITE}Yowfencer API - Tests Regles de Parametres${NC}"
echo -e "${DIM}URL : ${BASE_URL}${NC}"

HEALTH_CODE=$(curl -s -o /dev/null -w "%{http_code}" "${BASE_URL}/api/health" 2>/dev/null || echo "000")
if [ "$HEALTH_CODE" = "000" ]; then
    echo -e "${RED}Serveur inaccessible. Demarrez l'API (PostgreSQL/PostGIS requis).${NC}"
    exit 1
fi
echo -e "${GREEN}Serveur accessible (${HEALTH_CODE}).${NC}"

# ===========================================================================
section "0. PREPARATION (developer, plateforme, objet, parametres)"

SUFFIX=$(date +%s)

do_post "${API_USERS}/register" "{
    \"first_name\": \"RuleDev\", \"last_name\": \"Tester\",
    \"email\": \"ruledev_${SUFFIX}@test.com\", \"username\": \"ruledev_${SUFFIX}\",
    \"password\": \"Password123!\", \"role\": \"DEVELOPER\"
}"
DEV_ID=$(echo "$RESP_BODY" | jq -r ".id")
echo -e "  Developer : ${DEV_ID}"

do_post "${API_USERS}/${DEV_ID}/subscription" '{
    "name": "Rules Pro", "price_per_month": 20.00, "duration_days": 30,
    "max_platforms": 3, "max_objects_per_platform": 20
}'

do_post "${API_PLATFORMS}" "{\"developer_id\":\"${DEV_ID}\",\"name\":\"Rules Platform\",\"description\":\"rules\"}"
PLATFORM_ID=$(echo "$RESP_BODY" | jq -r ".id")
echo -e "  Platform  : ${PLATFORM_ID}"

EXT_ID=$(uuidgen 2>/dev/null || echo "22222222-2222-2222-2222-222222222201")
do_post "${API_PLATFORMS}/${PLATFORM_ID}/objects" "{\"name\":\"Rule Object\",\"external_identifier\":\"${EXT_ID}\"}"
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

STR_URL="${PARAM_API}/${PARAM_STR}/possible-values"
NUM_URL="${PARAM_API}/${PARAM_NUM}/numeric-rules"
GEO_URL="${PARAM_API}/${PARAM_GEO}/geospatial-rules"

# ===========================================================================
section "1. REGLES STRING - VALEURS POSSIBLES"

test_header "1.1 - Liste vide au depart" "GET possible-values"
do_get "${STR_URL}"
assert_http_code "$RESP_CODE" "200" "1.1 HTTP"
assert_json_array_length "$RESP_BODY" "0" "1.1 empty"

test_header "1.2 - Ajout valeur possible (sans alerte)" "POST possible-values"
do_post "${STR_URL}" '{"value":"Marche","triggers_alert":false}'
assert_http_code "$RESP_CODE" "200" "1.2 HTTP"
assert_json_field "$RESP_BODY" "value" "Marche"
assert_json_field "$RESP_BODY" "triggers_alert" "false"
PV_ID=$(echo "$RESP_BODY" | jq -r ".id")

test_header "1.3 - Ajout valeur possible (avec alerte)" "POST possible-values"
do_post "${STR_URL}" '{"value":"Arret","triggers_alert":true}'
assert_http_code "$RESP_CODE" "200" "1.3 HTTP"
assert_json_field "$RESP_BODY" "triggers_alert" "true"

test_header "1.4 - Echec doublon (insensible a la casse)" "POST MARCHE"
do_post "${STR_URL}" '{"value":"MARCHE"}'
assert_http_code "$RESP_CODE" "409" "1.4 HTTP"
assert_json_field "$RESP_BODY" "error_code" "POSSIBLE_VALUE_ALREADY_EXISTS"

test_header "1.5 - Echec valeur vide" "POST value=''"
do_post "${STR_URL}" '{"value":""}'
assert_http_code "$RESP_CODE" "400" "1.5 HTTP"

test_header "1.6 - Echec caracteres interdits" "POST value avec \$"
do_post "${STR_URL}" '{"value":"bad$value"}'
assert_http_code "$RESP_CODE" "400" "1.6 HTTP"
assert_json_field "$RESP_BODY" "error_code" "INVALID_RULE_CONFIGURATION"

test_header "1.7 - Liste contient 2 valeurs" "GET possible-values"
do_get "${STR_URL}"
assert_json_array_length "$RESP_BODY" "2" "1.7 len"

test_header "1.8 - Mise a jour d'une valeur (toggle alerte)" "PUT possible-values/{id}"
do_put "${STR_URL}/${PV_ID}" '{"triggers_alert":true}'
assert_http_code "$RESP_CODE" "200" "1.8 HTTP"
assert_json_field "$RESP_BODY" "triggers_alert" "true"

test_header "1.9 - Echec MAJ valeur d'un autre parametre" "PUT id inconnu"
do_put "${STR_URL}/${NULL_UUID}" '{"triggers_alert":true}'
assert_http_code "$RESP_CODE" "404" "1.9 HTTP"
assert_json_field "$RESP_BODY" "error_code" "RULE_NOT_FOUND"

test_header "1.10 - Remplacement complet de la liste" "PUT possible-values (replace)"
do_put "${STR_URL}" '{"values":[{"value":"Lent","triggers_alert":false},{"value":"Rapide","triggers_alert":true},{"value":"Stop","triggers_alert":true}]}'
assert_http_code "$RESP_CODE" "200" "1.10 HTTP"
assert_json_array_length "$RESP_BODY" "3" "1.10 len"

test_header "1.11 - Echec remplacement avec doublons" "PUT replace doublon"
do_put "${STR_URL}" '{"values":[{"value":"X"},{"value":"x"}]}'
assert_http_code "$RESP_CODE" "409" "1.11 HTTP"

test_header "1.12 - Echec remplacement liste vide" "PUT replace []"
do_put "${STR_URL}" '{"values":[]}'
assert_http_code "$RESP_CODE" "400" "1.12 HTTP"

test_header "1.13 - Suppression d'une valeur" "DELETE possible-values/{id}"
do_get "${STR_URL}"
DEL_PV=$(echo "$RESP_BODY" | jq -r ".[0].id")
do_delete "${STR_URL}/${DEL_PV}"
assert_http_code "$RESP_CODE" "204" "1.13 HTTP"
do_get "${STR_URL}"
assert_json_array_length "$RESP_BODY" "2" "1.13 after delete"

test_header "1.14 - Echec mauvais type de parametre" "possible-values sur param NUMERIC"
do_post "${PARAM_API}/${PARAM_NUM}/possible-values" '{"value":"x"}'
assert_http_code "$RESP_CODE" "400" "1.14 HTTP"
assert_json_field "$RESP_BODY" "error_code" "PARAMETER_TYPE_MISMATCH"

test_header "1.15 - Echec parametre inexistant" "possible-values sur param inconnu"
do_get "${PARAM_API}/${NULL_UUID}/possible-values"
assert_http_code "$RESP_CODE" "404" "1.15 HTTP"
assert_json_field "$RESP_BODY" "error_code" "PARAMETER_NOT_FOUND"

# ===========================================================================
section "2. REGLES NUMERIC - SEUILS SIMPLES"

test_header "2.1 - Aucune regle au depart" "GET numeric-rules"
do_get "${NUM_URL}"
assert_http_code "$RESP_CODE" "200" "2.1 HTTP"
assert_json_field "$RESP_BODY" "rule_type" "NONE"

test_header "2.2 - Definir seuil simple" "PUT numeric-rules/simple"
do_put "${NUM_URL}/simple" '{"min_threshold":10,"max_threshold":30,"alert_if_below":true,"alert_if_above":true}'
assert_http_code "$RESP_CODE" "200" "2.2 HTTP"
assert_json_field "$RESP_BODY" "rule_type" "SIMPLE"
assert_json_field "$RESP_BODY" "simple_threshold.min_threshold" "10"

test_header "2.3 - Echec min >= max" "PUT simple invalide"
do_put "${NUM_URL}/simple" '{"min_threshold":30,"max_threshold":10,"alert_if_below":true,"alert_if_above":true}'
assert_http_code "$RESP_CODE" "400" "2.3 HTTP"
assert_json_field "$RESP_BODY" "error_code" "INVALID_RULE_CONFIGURATION"

test_header "2.4 - Echec aucune alerte activee" "PUT simple sans alerte"
do_put "${NUM_URL}/simple" '{"min_threshold":10,"max_threshold":30,"alert_if_below":false,"alert_if_above":false}'
assert_http_code "$RESP_CODE" "400" "2.4 HTTP"

test_header "2.5 - Remplacement du seuil simple (meme type)" "PUT simple"
do_put "${NUM_URL}/simple" '{"min_threshold":5,"max_threshold":40,"alert_if_below":true,"alert_if_above":true}'
assert_http_code "$RESP_CODE" "200" "2.5 HTTP"
assert_json_field "$RESP_BODY" "simple_threshold.min_threshold" "5"

test_header "2.6 - Echec conflit : dynamique alors que simple existe" "PUT dynamic"
do_put "${NUM_URL}/dynamic" '{"time_slots":[{"start_time":"08:00","end_time":"12:00","min_threshold":5,"max_threshold":15,"alert_if_below":true,"alert_if_above":true}]}'
assert_http_code "$RESP_CODE" "409" "2.6 HTTP"
assert_json_field "$RESP_BODY" "error_code" "RULE_TYPE_ALREADY_CONFIGURED"

test_header "2.7 - Suppression des regles" "DELETE numeric-rules"
do_delete "${NUM_URL}"
assert_http_code "$RESP_CODE" "204" "2.7 HTTP"
do_get "${NUM_URL}"
assert_json_field "$RESP_BODY" "rule_type" "NONE"

# ===========================================================================
section "3. REGLES NUMERIC - SEUILS DYNAMIQUES (plages horaires)"

test_header "3.1 - Definir regle dynamique multi-plages" "PUT numeric-rules/dynamic"
do_put "${NUM_URL}/dynamic" '{"time_slots":[
    {"start_time":"08:00","end_time":"12:00","min_threshold":5,"max_threshold":15,"alert_if_below":true,"alert_if_above":true},
    {"start_time":"12:00","end_time":"18:00","min_threshold":10,"max_threshold":25,"alert_if_below":true,"alert_if_above":true}
]}'
assert_http_code "$RESP_CODE" "200" "3.1 HTTP"
assert_json_field "$RESP_BODY" "rule_type" "DYNAMIC"
assert_json_array_length "$(echo "$RESP_BODY" | jq '.dynamic_threshold.time_slots')" "2" "3.1 slots"

test_header "3.2 - Echec plages qui se chevauchent" "PUT dynamic overlap"
do_put "${NUM_URL}/dynamic" '{"time_slots":[
    {"start_time":"08:00","end_time":"12:00","min_threshold":5,"max_threshold":15,"alert_if_below":true,"alert_if_above":true},
    {"start_time":"11:00","end_time":"13:00","min_threshold":5,"max_threshold":15,"alert_if_below":true,"alert_if_above":true}
]}'
assert_http_code "$RESP_CODE" "400" "3.2 HTTP"
assert_json_field "$RESP_BODY" "error_code" "INVALID_RULE_CONFIGURATION"

test_header "3.3 - Plage chevauchant minuit acceptee" "PUT dynamic 22:00->06:00"
do_put "${NUM_URL}/dynamic" '{"time_slots":[
    {"start_time":"22:00","end_time":"06:00","min_threshold":0,"max_threshold":10,"alert_if_below":true,"alert_if_above":true},
    {"start_time":"06:00","end_time":"22:00","min_threshold":5,"max_threshold":30,"alert_if_below":true,"alert_if_above":true}
]}'
assert_http_code "$RESP_CODE" "200" "3.3 HTTP"

test_header "3.4 - Echec plage sans creneau" "PUT dynamic []"
do_put "${NUM_URL}/dynamic" '{"time_slots":[]}'
assert_http_code "$RESP_CODE" "400" "3.4 HTTP"

do_delete "${NUM_URL}"

# ===========================================================================
section "4. REGLES NUMERIC - TENDANCES"

test_header "4.1 - Definir regle de tendance (HAUSSE)" "PUT numeric-rules/trend"
do_put "${NUM_URL}/trend" '{"trend_type":"HAUSSE","percentage":20,"duration_minutes":30}'
assert_http_code "$RESP_CODE" "200" "4.1 HTTP"
assert_json_field "$RESP_BODY" "rule_type" "TREND"
assert_json_field "$RESP_BODY" "trend.trend_type" "HAUSSE"

test_header "4.2 - Echec pourcentage hors bornes" "PUT trend 150%"
do_put "${NUM_URL}/trend" '{"trend_type":"BAISSE","percentage":150,"duration_minutes":30}'
assert_http_code "$RESP_CODE" "400" "4.2 HTTP"

test_header "4.3 - Echec duree invalide" "PUT trend duration=0"
do_put "${NUM_URL}/trend" '{"trend_type":"VARIATION","percentage":10,"duration_minutes":0}'
assert_http_code "$RESP_CODE" "400" "4.3 HTTP"

test_header "4.4 - Echec trend_type manquant" "PUT trend sans type"
do_put "${NUM_URL}/trend" '{"percentage":10,"duration_minutes":30}'
assert_http_code "$RESP_CODE" "400" "4.4 HTTP"

test_header "4.5 - Echec conflit : simple alors que trend existe" "PUT simple"
do_put "${NUM_URL}/simple" '{"min_threshold":1,"max_threshold":2,"alert_if_below":true,"alert_if_above":true}'
assert_http_code "$RESP_CODE" "409" "4.5 HTTP"
assert_json_field "$RESP_BODY" "error_code" "RULE_TYPE_ALREADY_CONFIGURED"

do_delete "${NUM_URL}"

test_header "4.6 - Echec mauvais type (numeric-rules sur param STRING)" "PUT simple sur STRING"
do_put "${PARAM_API}/${PARAM_STR}/numeric-rules/simple" '{"min_threshold":1,"max_threshold":2,"alert_if_below":true,"alert_if_above":true}'
assert_http_code "$RESP_CODE" "400" "4.6 HTTP"
assert_json_field "$RESP_BODY" "error_code" "PARAMETER_TYPE_MISMATCH"

# ===========================================================================
section "5. REGLES GEOSPATIALES - ZONE CIRCULAIRE"

test_header "5.1 - Aucune regle au depart" "GET geospatial-rules"
do_get "${GEO_URL}"
assert_http_code "$RESP_CODE" "200" "5.1 HTTP"

test_header "5.2 - Definir zone circulaire" "PUT geospatial-rules/circle"
do_put "${GEO_URL}/circle" '{"center":{"type":"Point","coordinates":[2.35,48.85]},"radius_meters":500,"zone_rule_type":"INTERDITE_SORTIE"}'
assert_http_code "$RESP_CODE" "200" "5.2 HTTP"
assert_json_field "$RESP_BODY" "circle_zone.radius_meters" "500"
assert_json_field "$RESP_BODY" "circle_zone.center.type" "Point"

test_header "5.3 - Echec rayon non positif" "PUT circle radius=0"
do_put "${GEO_URL}/circle" '{"center":{"type":"Point","coordinates":[2.35,48.85]},"radius_meters":0,"zone_rule_type":"INTERDITE_SORTIE"}'
assert_http_code "$RESP_CODE" "400" "5.3 HTTP"

test_header "5.4 - Echec geometrie incorrecte (LineString comme centre)" "PUT circle"
do_put "${GEO_URL}/circle" '{"center":{"type":"LineString","coordinates":[[0,0],[1,1]]},"radius_meters":500,"zone_rule_type":"INTERDITE_SORTIE"}'
assert_http_code "$RESP_CODE" "400" "5.4 HTTP"
assert_json_field "$RESP_BODY" "error_code" "INVALID_RULE_CONFIGURATION"

test_header "5.5 - Echec zone_rule_type manquant" "PUT circle sans type"
do_put "${GEO_URL}/circle" '{"center":{"type":"Point","coordinates":[2.35,48.85]},"radius_meters":500}'
assert_http_code "$RESP_CODE" "400" "5.5 HTTP"

# ===========================================================================
section "6. REGLES GEOSPATIALES - ZONE POLYGONALE"

test_header "6.1 - Definir zone polygonale" "PUT geospatial-rules/polygon"
do_put "${GEO_URL}/polygon" '{"area":{"type":"Polygon","coordinates":[[[2.35,48.85],[2.36,48.85],[2.36,48.86],[2.35,48.86],[2.35,48.85]]]},"zone_rule_type":"INTERDITE_ENTREE"}'
assert_http_code "$RESP_CODE" "200" "6.1 HTTP"
assert_json_field "$RESP_BODY" "polygon_zone.area.type" "Polygon"
assert_json_field "$RESP_BODY" "polygon_zone.zone_rule_type" "INTERDITE_ENTREE"

test_header "6.2 - Echec polygone non ferme/invalide" "PUT polygon trop peu de points"
do_put "${GEO_URL}/polygon" '{"area":{"type":"Polygon","coordinates":[[[0,0],[1,1],[0,0]]]},"zone_rule_type":"INTERDITE_ENTREE"}'
assert_http_code "$RESP_CODE" "400" "6.2 HTTP"

test_header "6.3 - Circle et polygon coexistent" "GET geospatial-rules"
do_get "${GEO_URL}"
assert_http_code "$RESP_CODE" "200" "6.3 HTTP"
assert_json_not_null "$RESP_BODY" "circle_zone.id"
assert_json_not_null "$RESP_BODY" "polygon_zone.id"

# ===========================================================================
section "7. REGLES GEOSPATIALES - ITINERAIRE PREDEFINI"

test_header "7.1 - Definir itineraire" "PUT geospatial-rules/route"
do_put "${GEO_URL}/route" '{"name":"Tournee A","path":{"type":"LineString","coordinates":[[2.35,48.85],[2.36,48.86],[2.37,48.87]]},"tolerance_meters":50,"active":true}'
assert_http_code "$RESP_CODE" "200" "7.1 HTTP"
assert_json_field "$RESP_BODY" "route.name" "Tournee A"
assert_json_field "$RESP_BODY" "route.tolerance_meters" "50"
assert_json_field "$RESP_BODY" "route.path.type" "LineString"

test_header "7.2 - Echec itineraire avec un seul point" "PUT route 1 point"
do_put "${GEO_URL}/route" '{"name":"Bad","path":{"type":"LineString","coordinates":[[2.35,48.85]]},"tolerance_meters":50}'
assert_http_code "$RESP_CODE" "400" "7.2 HTTP"

test_header "7.3 - Echec nom manquant" "PUT route sans nom"
do_put "${GEO_URL}/route" '{"path":{"type":"LineString","coordinates":[[0,0],[1,1]]},"tolerance_meters":50}'
assert_http_code "$RESP_CODE" "400" "7.3 HTTP"

test_header "7.4 - Echec tolerance non positive" "PUT route tolerance=0"
do_put "${GEO_URL}/route" '{"name":"R","path":{"type":"LineString","coordinates":[[0,0],[1,1]]},"tolerance_meters":0}'
assert_http_code "$RESP_CODE" "400" "7.4 HTTP"

test_header "7.5 - Suppression de l'itineraire" "DELETE geospatial-rules/route"
do_delete "${GEO_URL}/route"
assert_http_code "$RESP_CODE" "204" "7.5 HTTP"

test_header "7.6 - Suppression zone circulaire" "DELETE geospatial-rules/circle"
do_delete "${GEO_URL}/circle"
assert_http_code "$RESP_CODE" "204" "7.6 HTTP"

test_header "7.7 - Echec mauvais type (geospatial-rules sur param NUMERIC)" "PUT circle sur NUMERIC"
do_put "${PARAM_API}/${PARAM_NUM}/geospatial-rules/circle" '{"center":{"type":"Point","coordinates":[0,0]},"radius_meters":100,"zone_rule_type":"INTERDITE_SORTIE"}'
assert_http_code "$RESP_CODE" "400" "7.7 HTTP"
assert_json_field "$RESP_BODY" "error_code" "PARAMETER_TYPE_MISMATCH"

# ===========================================================================
print_summary
[ "$FAILED" -eq 0 ]
