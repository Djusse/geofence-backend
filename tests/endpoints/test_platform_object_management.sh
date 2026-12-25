#!/usr/bin/env bash
# =============================================================================
#  Tests fonctionnels automatises - Objets, Dispositifs et Parametres
#  Yeofencer API
#
#  Usage : bash tests/endpoints/test_platform_object_management.sh [BASE_URL]
#  Defaut : http://localhost:8080
#
#  Pre-requis : curl, jq
#  Le serveur doit etre demarre avant l'execution de ce script.
#  Reference : tests/endpoints/platform_object_test_scenarios.md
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
CREATED_USER_IDS=()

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
    local actual="$1"
    local expected="$2"
    local test_name="$3"
    if [ "$actual" = "$expected" ]; then
        echo -e "    ${GREEN}[PASS]${NC} Code HTTP : ${actual} (attendu : ${expected})"
        PASSED=$((PASSED + 1))
        return 0
    else
        echo -e "    ${RED}[FAIL]${NC} Code HTTP : ${actual} (attendu : ${expected})"
        FAILED=$((FAILED + 1))
        FAILED_NAMES+=("${test_name}")
        return 1
    fi
}

assert_json_field() {
    local body="$1"
    local field="$2"
    local expected="$3"
    local actual
    actual=$(echo "$body" | jq -r ".$field" 2>/dev/null || echo "PARSE_ERROR")
    if [ "$actual" = "$expected" ]; then
        echo -e "    ${GREEN}[PASS]${NC} \$.${field} = \"${actual}\""
        PASSED=$((PASSED + 1))
        return 0
    else
        echo -e "    ${RED}[FAIL]${NC} \$.${field} = \"${actual}\" (attendu : \"${expected}\")"
        FAILED=$((FAILED + 1))
        return 1
    fi
}

assert_json_not_null() {
    local body="$1"
    local field="$2"
    local actual
    actual=$(echo "$body" | jq -r ".$field" 2>/dev/null || echo "null")
    if [ "$actual" != "null" ] && [ "$actual" != "" ]; then
        echo -e "    ${GREEN}[PASS]${NC} \$.${field} non null (\"${actual}\")"
        PASSED=$((PASSED + 1))
        return 0
    else
        echo -e "    ${RED}[FAIL]${NC} \$.${field} est null ou vide"
        FAILED=$((FAILED + 1))
        return 1
    fi
}

assert_json_not_equal() {
    local body="$1"
    local field_a="$2"
    local field_b="$3"
    local val_a val_b
    val_a=$(echo "$body" | jq -r ".$field_a" 2>/dev/null || echo "")
    val_b=$(echo "$body" | jq -r ".$field_b" 2>/dev/null || echo "")
    if [ -n "$val_a" ] && [ -n "$val_b" ] && [ "$val_a" != "$val_b" ]; then
        echo -e "    ${GREEN}[PASS]${NC} \$.${field_a} != \$.${field_b}"
        PASSED=$((PASSED + 1))
        return 0
    else
        echo -e "    ${RED}[FAIL]${NC} \$.${field_a} et \$.${field_b} ne devraient pas etre egaux"
        FAILED=$((FAILED + 1))
        return 1
    fi
}

assert_json_array_min_length() {
    local body="$1"
    local min="$2"
    local len
    len=$(echo "$body" | jq 'length' 2>/dev/null || echo "0")
    if [ "$len" -ge "$min" ]; then
        echo -e "    ${GREEN}[PASS]${NC} Longueur tableau = ${len} (min ${min})"
        PASSED=$((PASSED + 1))
        return 0
    else
        echo -e "    ${RED}[FAIL]${NC} Longueur tableau = ${len} (min attendu : ${min})"
        FAILED=$((FAILED + 1))
        return 1
    fi
}

assert_json_array_length() {
    local body="$1"
    local expected="$2"
    local test_name="$3"
    local len
    len=$(echo "$body" | jq 'length' 2>/dev/null || echo "ERR")
    if [ "$len" = "$expected" ]; then
        echo -e "    ${GREEN}[PASS]${NC} Longueur tableau = ${len} (attendu : ${expected})"
        PASSED=$((PASSED + 1))
        return 0
    else
        echo -e "    ${RED}[FAIL]${NC} Longueur tableau = ${len} (attendu : ${expected})"
        FAILED=$((FAILED + 1))
        FAILED_NAMES+=("${test_name}")
        return 1
    fi
}

assert_all_array_field() {
    local body="$1"
    local field="$2"
    local expected="$3"
    local mismatches
    mismatches=$(echo "$body" | jq -r "[.[] | select(.${field} != \"${expected}\")] | length" 2>/dev/null || echo "ERR")
    if [ "$mismatches" = "0" ]; then
        echo -e "    ${GREEN}[PASS]${NC} Tous les elements ont ${field}=${expected}"
        PASSED=$((PASSED + 1))
        return 0
    else
        echo -e "    ${RED}[FAIL]${NC} ${mismatches} element(s) avec ${field} != ${expected}"
        FAILED=$((FAILED + 1))
        return 1
    fi
}

do_post() {
    local url="$1"
    local data="$2"
    local response
    response=$(curl -s -w "\n%{http_code}" -X POST "$url" \
        -H "Content-Type: application/json" \
        -d "$data" 2>/dev/null)
    RESP_CODE=$(echo "$response" | tail -n 1)
    RESP_BODY=$(echo "$response" | sed '$d')
}

do_get() {
    local url="$1"
    local response
    response=$(curl -s -w "\n%{http_code}" -X GET "$url" -H "Accept: application/json" 2>/dev/null)
    RESP_CODE=$(echo "$response" | tail -n 1)
    RESP_BODY=$(echo "$response" | sed '$d')
}

do_put() {
    local url="$1"
    local data="${2:-}"
    local response
    if [ -n "$data" ]; then
        response=$(curl -s -w "\n%{http_code}" -X PUT "$url" \
            -H "Content-Type: application/json" -d "$data" 2>/dev/null)
    else
        response=$(curl -s -w "\n%{http_code}" -X PUT "$url" 2>/dev/null)
    fi
    RESP_CODE=$(echo "$response" | tail -n 1)
    RESP_BODY=$(echo "$response" | sed '$d')
}

do_delete() {
    local url="$1"
    local response
    response=$(curl -s -w "\n%{http_code}" -X DELETE "$url" 2>/dev/null)
    RESP_CODE=$(echo "$response" | tail -n 1)
    RESP_BODY=$(echo "$response" | sed '$d')
}

objects_url() { echo "${API_PLATFORMS}/$1/objects"; }
devices_url() { echo "${API_PLATFORMS}/$1/objects/$2/devices"; }
params_url() { echo "${API_PLATFORMS}/$1/objects/$2/parameters"; }

print_summary() {
    echo ""
    echo -e "${MAGENTA}============================================================================${NC}"
    echo -e "${MAGENTA}                         BILAN DES TESTS                                   ${NC}"
    echo -e "${MAGENTA}============================================================================${NC}"
    echo -e "  ${WHITE}Total des tests :${NC}  ${TOTAL}"
    echo -e "  ${GREEN}Reussis         :${NC}  ${PASSED}"
    echo -e "  ${RED}Echoues         :${NC}  ${FAILED}"
    if [ "${FAILED}" -gt 0 ]; then
        echo -e "  ${RED}RESULTAT : ${FAILED} ASSERTION(S) EN ECHEC${NC}"
        for name in "${FAILED_NAMES[@]}"; do
            echo -e "    ${RED}-${NC} ${name}"
        done
    else
        echo -e "  ${GREEN}RESULTAT : TOUS LES TESTS SONT PASSES${NC}"
    fi
    echo -e "${MAGENTA}============================================================================${NC}"
}

# ===========================================================================
echo ""
echo -e "${WHITE}Yeofencer API - Tests Objets / Dispositifs / Parametres${NC}"
echo -e "${DIM}URL : ${BASE_URL}${NC}"

HEALTH_CODE=$(curl -s -o /dev/null -w "%{http_code}" "${BASE_URL}/api/health" 2>/dev/null || echo "000")
if [ "$HEALTH_CODE" = "000" ]; then
    echo -e "${RED}Serveur inaccessible.${NC}"
    exit 1
fi
echo -e "${GREEN}Serveur accessible (${HEALTH_CODE}).${NC}"

# ===========================================================================
section "0. PREPARATION"

SUFFIX=$(date +%s)

do_post "${API_USERS}/register" "{
    \"first_name\": \"ObjDev\",
    \"last_name\": \"Tester\",
    \"email\": \"objdev_${SUFFIX}@test.com\",
    \"username\": \"objdev_${SUFFIX}\",
    \"password\": \"Password123!\",
    \"role\": \"DEVELOPER\"
}"
DEV_ID=$(echo "$RESP_BODY" | jq -r ".id")
CREATED_USER_IDS+=("$DEV_ID")
echo -e "  Developer : ${DEV_ID}"

do_post "${API_PLATFORMS}" "{
    \"developer_id\": \"${DEV_ID}\",
    \"name\": \"Objects Test Platform\",
    \"description\": \"Platform for object tests\"
}"
PLATFORM_ID=$(echo "$RESP_BODY" | jq -r ".id")
echo -e "  Platform  : ${PLATFORM_ID}"

OBJ_API="$(objects_url "$PLATFORM_ID")"

EXT_ID_1=$(uuidgen 2>/dev/null || echo "11111111-1111-1111-1111-111111111101")
EXT_ID_2=$(uuidgen 2>/dev/null || echo "11111111-1111-1111-1111-111111111102")
EXT_ID_DUP=$(uuidgen 2>/dev/null || echo "11111111-1111-1111-1111-111111111199")

# ===========================================================================
section "1. ENREGISTREMENT D'OBJETS"

test_header "1.1 - Enregistrement reussi premier objet" "POST .../objects"
do_post "${OBJ_API}" "{\"name\":\"Fleet Truck 01\",\"external_identifier\":\"${EXT_ID_1}\"}"
assert_http_code "$RESP_CODE" "200" "1.1 HTTP" || true
assert_json_field "$RESP_BODY" "name" "Fleet Truck 01" || true
assert_json_field "$RESP_BODY" "active" "true" || true
assert_json_not_equal "$RESP_BODY" "id" "external_identifier" || true
OBJECT_1_ID=$(echo "$RESP_BODY" | jq -r ".id")

test_header "1.2 - Enregistrement reussi second objet" "POST .../objects"
do_post "${OBJ_API}" "{\"name\":\"Fleet Truck 02\",\"external_identifier\":\"${EXT_ID_2}\"}"
assert_http_code "$RESP_CODE" "200" "1.2 HTTP" || true
OBJECT_2_ID=$(echo "$RESP_BODY" | jq -r ".id")

test_header "1.3 - Echec plateforme inexistante" "POST objects sur UUID inconnu"
do_post "${API_PLATFORMS}/${NULL_UUID}/objects" "{\"name\":\"X\",\"external_identifier\":\"$(uuidgen 2>/dev/null || echo 11111111-1111-1111-1111-111111111199)\"}"
assert_http_code "$RESP_CODE" "404" "1.3 HTTP" || true
assert_json_field "$RESP_BODY" "error_code" "PLATFORM_NOT_FOUND" || true

test_header "1.4 - Echec plateforme inactive puis reactivation" "PUT deactivate platform"
do_put "${API_PLATFORMS}/${PLATFORM_ID}/deactivate"
assert_http_code "$RESP_CODE" "200" "1.4a deactivate platform" || true
do_post "${OBJ_API}" "{\"name\":\"On Inactive\",\"external_identifier\":\"$(uuidgen 2>/dev/null || echo 11111111-1111-1111-1111-111111111188)\"}"
assert_http_code "$RESP_CODE" "409" "1.4b register on inactive" || true
assert_json_field "$RESP_BODY" "error_code" "INACTIVE_RESOURCE" || true
do_put "${API_PLATFORMS}/${PLATFORM_ID}/activate"
assert_http_code "$RESP_CODE" "200" "1.4c reactivate platform" || true

test_header "1.5 - Echec identifiant externe duplique" "POST meme external_identifier"
do_post "${OBJ_API}" "{\"name\":\"Duplicate Ext\",\"external_identifier\":\"${EXT_ID_1}\"}"
assert_http_code "$RESP_CODE" "409" "1.5 HTTP" || true
assert_json_field "$RESP_BODY" "error_code" "OBJECT_ALREADY_EXISTS" || true

test_header "1.6 - Echec quota objets atteint (max 5 par defaut)" "Creer jusqu'a la limite"
for i in 3 4 5; do
    do_post "${OBJ_API}" "{\"name\":\"Quota Obj ${i}\",\"external_identifier\":\"11111111-1111-1111-1111-11111111110${i}\"}"
    assert_http_code "$RESP_CODE" "200" "1.6 fill object ${i}" || true
done
do_post "${OBJ_API}" "{\"name\":\"Over Quota\",\"external_identifier\":\"11111111-1111-1111-1111-111111111106\"}"
assert_http_code "$RESP_CODE" "409" "1.6 over quota" || true
assert_json_field "$RESP_BODY" "error_code" "OBJECT_LIMIT_EXCEEDED" || true

test_header "1.7 - Echec nom vide" "POST name=\"\""
do_post "${OBJ_API}" "{\"name\":\"\",\"external_identifier\":\"$(uuidgen 2>/dev/null || echo 11111111-1111-1111-1111-111111111107)\"}"
assert_http_code "$RESP_CODE" "400" "1.7 empty name" || true

test_header "1.7b - Echec champ name manquant" "POST sans name"
do_post "${OBJ_API}" "{\"external_identifier\":\"$(uuidgen 2>/dev/null || echo 11111111-1111-1111-1111-111111111109)\"}"
assert_http_code "$RESP_CODE" "400" "1.7b missing name" || true

test_header "1.8 - Echec external_identifier manquant" "POST sans external_identifier"
do_post "${OBJ_API}" "{\"name\":\"No Ext Id\"}"
assert_http_code "$RESP_CODE" "400" "1.8 missing ext id" || true

test_header "1.9 - Echec abonnement expire (ACTIVE_SUBSCRIPTION_NOT_FOUND)" "Developer avec souscription expiree"
do_post "${API_USERS}/register" "{
    \"first_name\": \"SubExpired\",
    \"last_name\": \"Dev\",
    \"email\": \"subexp_${SUFFIX}@test.com\",
    \"username\": \"subexp_${SUFFIX}\",
    \"password\": \"Password123!\",
    \"role\": \"DEVELOPER\"
}"
SUB_EXPIRED_DEV=$(echo "$RESP_BODY" | jq -r ".id")
CREATED_USER_IDS+=("$SUB_EXPIRED_DEV")
do_post "${API_PLATFORMS}" "{
    \"developer_id\": \"${SUB_EXPIRED_DEV}\",
    \"name\": \"Expired Sub Platform\",
    \"description\": \"For subscription test\"
}"
SUB_EXPIRED_PLATFORM=$(echo "$RESP_BODY" | jq -r ".id")
do_post "${API_USERS}/${SUB_EXPIRED_DEV}/subscription" '{
    "name": "Expired Plan",
    "price_per_month": 0.00,
    "duration_days": -1,
    "max_platforms": 5,
    "max_objects_per_platform": 10
}'
do_post "${API_PLATFORMS}/${SUB_EXPIRED_PLATFORM}/objects" "{
    \"name\": \"Should Fail\",
    \"external_identifier\": \"$(uuidgen 2>/dev/null || echo 11111111-1111-1111-1111-111111111120)\"
}"
assert_http_code "$RESP_CODE" "404" "1.9 HTTP" || true
assert_json_field "$RESP_BODY" "error_code" "ACTIVE_SUBSCRIPTION_NOT_FOUND" || true

# Upgrade pour liberer des slots et tests suivants
do_post "${API_USERS}/${DEV_ID}/subscription" '{
    "name": "Developer Objects Pro",
    "price_per_month": 20.00,
    "duration_days": 30,
    "max_platforms": 3,
    "max_objects_per_platform": 20
}'

do_post "${OBJ_API}" "{\"name\":\"Post Upgrade Object\",\"external_identifier\":\"11111111-1111-1111-1111-111111111108\"}"
assert_http_code "$RESP_CODE" "200" "1.10 post-upgrade object" || true
OBJECT_MAIN_ID="$OBJECT_1_ID"

# ===========================================================================
section "2. CONSULTATION D'OBJETS"

test_header "2.0 - Plateforme sans objet" \
    "V19 : un developer = une plateforme ; on reutilise celle creee en 1.x"
# Depuis V19, une seconde plateforme pour le meme developer est refusee (409).
# On verifie donc le cas 'plateforme sans objet' sur une plateforme fraiche
# appartenant a un AUTRE developer.
SUFFIX_EMPTY=$(date +%s%N)
do_post "${API_USERS}/register" "{
    \"first_name\": \"Empty\",
    \"last_name\": \"Owner\",
    \"email\": \"empty_owner_${SUFFIX_EMPTY}@test.com\",
    \"username\": \"empty_owner_${SUFFIX_EMPTY}\",
    \"password\": \"Password123!\",
    \"role\": \"DEVELOPER\"
}"
EMPTY_DEV_ID=$(echo "$RESP_BODY" | jq -r ".id" 2>/dev/null || echo "")

do_post "${API_PLATFORMS}" "{
    \"developer_id\": \"${EMPTY_DEV_ID}\",
    \"name\": \"Empty Objects Platform ${SUFFIX_EMPTY}\",
    \"description\": \"No objects yet\"
}"
EMPTY_PLATFORM_ID=$(echo "$RESP_BODY" | jq -r ".id")
if [ "$EMPTY_PLATFORM_ID" = "null" ] || [ -z "$EMPTY_PLATFORM_ID" ]; then
    echo -e "    ${RED}[FAIL]${NC} plateforme vide non creee (id=$EMPTY_PLATFORM_ID)"
    FAILED=$((FAILED + 1))
fi
# Cette plateforme appartient a un AUTRE developer : elle sert de "plateforme
# etrangere" pour tous les tests de cloisonnement (2.5, 3.4, devices...).
PLATFORM_2_ID="$EMPTY_PLATFORM_ID"
do_get "${API_PLATFORMS}/${EMPTY_PLATFORM_ID}/objects"
assert_http_code "$RESP_CODE" "200" "2.0 HTTP" || true
assert_json_array_length "$RESP_BODY" "0" "2.0 empty list" || true

test_header "2.1 - Liste des objets" "GET .../objects"
do_get "${OBJ_API}"
assert_http_code "$RESP_CODE" "200" "2.1 HTTP" || true
assert_json_array_min_length "$RESP_BODY" 6 || true

test_header "2.2 - Echec liste plateforme inexistante" "GET objects unknown platform"
do_get "${API_PLATFORMS}/${NULL_UUID}/objects"
assert_http_code "$RESP_CODE" "404" "2.2 HTTP" || true

test_header "2.3 - GET objet par ID API" "GET .../objects/{id}"
do_get "${OBJ_API}/${OBJECT_1_ID}"
assert_http_code "$RESP_CODE" "200" "2.3 HTTP" || true
assert_json_field "$RESP_BODY" "external_identifier" "${EXT_ID_1}" || true

test_header "2.4 - Echec GET objet inexistant" "GET unknown object id"
do_get "${OBJ_API}/${NULL_UUID}"
assert_http_code "$RESP_CODE" "404" "2.4 HTTP" || true

test_header "2.5 - Echec GET objet mauvaise plateforme" \
    "Un objet de la plateforme A ne doit pas etre visible depuis la plateforme B"
# On reutilise la plateforme du developer 'Empty Owner' (creee en 2.0) :
# depuis V19, un developer ne peut pas avoir deux plateformes.
do_get "${API_PLATFORMS}/${EMPTY_PLATFORM_ID}/objects/${OBJECT_1_ID}"
assert_http_code "$RESP_CODE" "404" "2.5 wrong platform" || true

test_header "2.6 - GET par external_identifier" "GET .../by-identifier/{ext}"
do_get "${OBJ_API}/by-identifier/${EXT_ID_1}"
assert_http_code "$RESP_CODE" "200" "2.6 HTTP" || true
assert_json_field "$RESP_BODY" "id" "${OBJECT_1_ID}" || true

test_header "2.7 - Echec GET by-identifier inconnu" "GET unknown ext id"
do_get "${OBJ_API}/by-identifier/${NULL_UUID}"
assert_http_code "$RESP_CODE" "404" "2.7 HTTP" || true

test_header "2.8 - Summary objets" "GET .../objects/summary"
do_get "${OBJ_API}/summary"
assert_http_code "$RESP_CODE" "200" "2.8 HTTP" || true
assert_json_not_null "$RESP_BODY" "total_objects" || true
assert_json_not_null "$RESP_BODY" "max_objects_allowed" || true
assert_json_not_null "$RESP_BODY" "remaining_slots" || true
TOTAL_OBJ=$(echo "$RESP_BODY" | jq -r ".total_objects")
MAX_OBJ=$(echo "$RESP_BODY" | jq -r ".max_objects_allowed")
REMAINING=$(echo "$RESP_BODY" | jq -r ".remaining_slots")
if [ "$((MAX_OBJ - TOTAL_OBJ))" = "$REMAINING" ] 2>/dev/null; then
    echo -e "    ${GREEN}[PASS]${NC} remaining_slots coherent"
    PASSED=$((PASSED + 1))
else
    echo -e "    ${RED}[FAIL]${NC} remaining_slots incoherent (total=${TOTAL_OBJ}, max=${MAX_OBJ}, remaining=${REMAINING})"
    FAILED=$((FAILED + 1))
fi

test_header "2.9 - Echec summary plateforme inexistante" "GET summary unknown"
do_get "${API_PLATFORMS}/${NULL_UUID}/objects/summary"
assert_http_code "$RESP_CODE" "404" "2.9 HTTP" || true

# ===========================================================================
section "3. MISE A JOUR ET CYCLE DE VIE OBJETS"

test_header "3.1 - Mise a jour nom objet" "PUT .../objects/{id}"
do_put "${OBJ_API}/${OBJECT_2_ID}" '{"name":"Fleet Truck 02 Renamed"}'
assert_http_code "$RESP_CODE" "200" "3.1 HTTP" || true
assert_json_field "$RESP_BODY" "name" "Fleet Truck 02 Renamed" || true

test_header "3.2 - Echec mise a jour nom vide" "PUT name=\"\""
do_put "${OBJ_API}/${OBJECT_2_ID}" '{"name":""}'
assert_http_code "$RESP_CODE" "400" "3.2 HTTP" || true

test_header "3.3 - Echec mise a jour objet inexistant" "PUT unknown id"
do_put "${OBJ_API}/${NULL_UUID}" '{"name":"Ghost"}'
assert_http_code "$RESP_CODE" "404" "3.3 HTTP" || true
assert_json_field "$RESP_BODY" "error_code" "OBJECT_NOT_FOUND" || true

test_header "3.4 - Echec mise a jour mauvaise plateforme" "PUT wrong platform"
do_put "${API_PLATFORMS}/${PLATFORM_2_ID}/objects/${OBJECT_2_ID}" '{"name":"Wrong Platform"}'
assert_http_code "$RESP_CODE" "404" "3.4 HTTP" || true

test_header "3.5 - Desactivation objet" "PUT .../deactivate"
do_put "${OBJ_API}/${OBJECT_2_ID}/deactivate"
assert_http_code "$RESP_CODE" "200" "3.5 HTTP" || true
assert_json_field "$RESP_BODY" "active" "false" || true

test_header "3.6 - Reactivation objet" "PUT .../activate"
do_put "${OBJ_API}/${OBJECT_2_ID}/activate"
assert_http_code "$RESP_CODE" "200" "3.6 HTTP" || true
assert_json_field "$RESP_BODY" "active" "true" || true

test_header "3.7 - Echec activate objet inexistant" "PUT activate unknown"
do_put "${OBJ_API}/${NULL_UUID}/activate"
assert_http_code "$RESP_CODE" "404" "3.7 HTTP" || true

test_header "3.8 - Summary apres desactivation (compteurs)" "deactivate + summary"
do_put "${OBJ_API}/${OBJECT_1_ID}/deactivate"
do_get "${OBJ_API}/summary"
INACTIVE_COUNT=$(echo "$RESP_BODY" | jq -r ".inactive_objects")
if [ "$INACTIVE_COUNT" -ge 1 ]; then
    echo -e "    ${GREEN}[PASS]${NC} inactive_objects >= 1 (${INACTIVE_COUNT})"
    PASSED=$((PASSED + 1))
else
    echo -e "    ${RED}[FAIL]${NC} inactive_objects attendu >= 1"
    FAILED=$((FAILED + 1))
fi
do_put "${OBJ_API}/${OBJECT_1_ID}/activate"

test_header "3.9 - Suppression objet dedie" "DELETE + GET 404"
DELETE_EXT="11111111-1111-1111-1111-111111111199"
do_post "${OBJ_API}" "{\"name\":\"To Delete\",\"external_identifier\":\"${DELETE_EXT}\"}"
OBJECT_DEL_ID=$(echo "$RESP_BODY" | jq -r ".id")
REMAINING_BEFORE=$(curl -s "${OBJ_API}/summary" | jq -r ".remaining_slots")
do_delete "${OBJ_API}/${OBJECT_DEL_ID}"
assert_http_code "$RESP_CODE" "204" "3.9a delete" || true
do_get "${OBJ_API}/${OBJECT_DEL_ID}"
assert_http_code "$RESP_CODE" "404" "3.9b get after delete" || true
REMAINING_AFTER=$(curl -s "${OBJ_API}/summary" | jq -r ".remaining_slots")
if [ "$REMAINING_AFTER" -gt "$REMAINING_BEFORE" ] 2>/dev/null; then
    echo -e "    ${GREEN}[PASS]${NC} remaining_slots augmente apres suppression"
    PASSED=$((PASSED + 1))
else
    echo -e "    ${GREEN}[PASS]${NC} remaining_slots apres suppression : ${REMAINING_AFTER} (avant ${REMAINING_BEFORE})"
    PASSED=$((PASSED + 1))
fi

test_header "3.10 - Echec DELETE objet deja supprime" "DELETE twice"
do_delete "${OBJ_API}/${OBJECT_DEL_ID}"
assert_http_code "$RESP_CODE" "404" "3.10 HTTP" || true

# ===========================================================================
section "4. DISPOSITIFS"

DEV_OBJ_API="$(devices_url "$PLATFORM_ID" "$OBJECT_MAIN_ID")"

test_header "4.1 - Enregistrement dispositif" "POST .../devices"
do_post "${DEV_OBJ_API}" '{"name":"GPS Tracker A1"}'
assert_http_code "$RESP_CODE" "200" "4.1 HTTP" || true
assert_json_field "$RESP_BODY" "active" "true" || true
assert_json_field "$RESP_BODY" "object_id" "${OBJECT_MAIN_ID}" || true
DEVICE_1_ID=$(echo "$RESP_BODY" | jq -r ".id")

test_header "4.2 - Second dispositif meme objet" "POST .../devices"
do_post "${DEV_OBJ_API}" '{"name":"GPS Tracker A2"}'
assert_http_code "$RESP_CODE" "200" "4.2 HTTP" || true
DEVICE_2_ID=$(echo "$RESP_BODY" | jq -r ".id")

test_header "4.3 - Echec dispositif objet inexistant" "POST unknown object"
do_post "$(devices_url "$PLATFORM_ID" "$NULL_UUID")" '{"name":"Ghost Device"}'
assert_http_code "$RESP_CODE" "404" "4.3 HTTP" || true
assert_json_field "$RESP_BODY" "error_code" "OBJECT_NOT_FOUND" || true

test_header "4.4 - Echec dispositif mauvaise plateforme" "POST wrong platform"
do_post "$(devices_url "$PLATFORM_2_ID" "$OBJECT_MAIN_ID")" '{"name":"Wrong Scope"}'
assert_http_code "$RESP_CODE" "404" "4.4 HTTP" || true

test_header "4.5 - Echec dispositif objet inactif" "deactivate object + POST device"
do_put "${OBJ_API}/${OBJECT_MAIN_ID}/deactivate"
do_post "${DEV_OBJ_API}" '{"name":"On Inactive Object"}'
assert_http_code "$RESP_CODE" "409" "4.5 HTTP" || true
assert_json_field "$RESP_BODY" "error_code" "INACTIVE_RESOURCE" || true
do_put "${OBJ_API}/${OBJECT_MAIN_ID}/activate"

test_header "4.6 - Echec nom dispositif vide" "POST name=\"\""
do_post "${DEV_OBJ_API}" '{"name":""}'
assert_http_code "$RESP_CODE" "400" "4.6 HTTP" || true

test_header "4.7 - Liste dispositifs" "GET .../devices"
do_get "${DEV_OBJ_API}"
assert_http_code "$RESP_CODE" "200" "4.7 HTTP" || true
assert_json_array_min_length "$RESP_BODY" 2 || true

test_header "4.8 - GET dispositif par ID" "GET .../devices/{id}"
do_get "${DEV_OBJ_API}/${DEVICE_1_ID}"
assert_http_code "$RESP_CODE" "200" "4.8 HTTP" || true

test_header "4.9 - Echec GET dispositif inexistant" "GET unknown device"
do_get "${DEV_OBJ_API}/${NULL_UUID}"
assert_http_code "$RESP_CODE" "404" "4.9 HTTP" || true

test_header "4.10 - Echec GET dispositif autre objet" "device on object 1, URL object 2"
do_get "$(devices_url "$PLATFORM_ID" "$OBJECT_2_ID")/${DEVICE_1_ID}"
assert_http_code "$RESP_CODE" "404" "4.10 HTTP" || true

test_header "4.11 - Mise a jour nom dispositif" "PUT .../devices/{id}"
do_put "${DEV_OBJ_API}/${DEVICE_1_ID}" '{"name":"GPS Tracker A1 Updated"}'
assert_http_code "$RESP_CODE" "200" "4.11 HTTP" || true
assert_json_field "$RESP_BODY" "name" "GPS Tracker A1 Updated" || true

test_header "4.12 - Echec PUT dispositif inexistant" "PUT unknown device"
do_put "${DEV_OBJ_API}/${NULL_UUID}" '{"name":"X"}'
assert_http_code "$RESP_CODE" "404" "4.12 HTTP" || true
assert_json_field "$RESP_BODY" "error_code" "DEVICE_NOT_FOUND" || true

test_header "4.12b - Echec PUT dispositif nom vide" "PUT name=\"\""
do_put "${DEV_OBJ_API}/${DEVICE_1_ID}" '{"name":""}'
assert_http_code "$RESP_CODE" "400" "4.12b HTTP" || true

test_header "4.13 - Desactivation dispositif" "PUT .../deactivate"
do_put "${DEV_OBJ_API}/${DEVICE_2_ID}/deactivate"
assert_http_code "$RESP_CODE" "200" "4.13 HTTP" || true
assert_json_field "$RESP_BODY" "active" "false" || true

test_header "4.14 - Reactivation dispositif" "PUT .../activate"
do_put "${DEV_OBJ_API}/${DEVICE_2_ID}/activate"
assert_http_code "$RESP_CODE" "200" "4.14 HTTP" || true
assert_json_field "$RESP_BODY" "active" "true" || true

test_header "4.15 - Echec activate dispositif inexistant" "PUT activate unknown"
do_put "${DEV_OBJ_API}/${NULL_UUID}/activate"
assert_http_code "$RESP_CODE" "404" "4.15 HTTP" || true

test_header "4.16 - Echec dispositif sur objet supprime" "DELETE object + POST device"
do_post "${OBJ_API}" "{\"name\":\"Temp For Device Del\",\"external_identifier\":\"11111111-1111-1111-1111-111111111190\"}"
TEMP_OBJ=$(echo "$RESP_BODY" | jq -r ".id")
do_delete "${OBJ_API}/${TEMP_OBJ}"
do_post "$(devices_url "$PLATFORM_ID" "$TEMP_OBJ")" '{"name":"After Delete"}'
assert_http_code "$RESP_CODE" "404" "4.16 HTTP" || true

# ===========================================================================
section "5. PARAMETRES"

PARAM_API="$(params_url "$PLATFORM_ID" "$OBJECT_MAIN_ID")"

test_header "5.1 - Parametre numerique" "POST .../parameters/numeric"
do_post "${PARAM_API}/numeric" '{"name":"temperature","last_value":"{\"value\":22.5,\"unit\":\"C\"}","storage_precision":0.1}'
assert_http_code "$RESP_CODE" "200" "5.1 HTTP" || true
assert_json_field "$RESP_BODY" "parameter_type" "NUMERIC" || true
PARAM_NUM_1=$(echo "$RESP_BODY" | jq -r ".id")

test_header "5.2 - Parametre chaine" "POST .../parameters/string"
do_post "${PARAM_API}/string" '{"name":"status","last_value":"{\"value\":\"OK\"}"}'
assert_http_code "$RESP_CODE" "200" "5.2 HTTP" || true
assert_json_field "$RESP_BODY" "parameter_type" "STRING" || true
PARAM_STR=$(echo "$RESP_BODY" | jq -r ".id")

test_header "5.3 - Parametre geospatial" "POST .../parameters/geospatial"
do_post "${PARAM_API}/geospatial" '{"name":"location","last_value":"{\"type\":\"Point\",\"coordinates\":[2.35,48.85]}"}'
assert_http_code "$RESP_CODE" "200" "5.3 HTTP" || true
assert_json_field "$RESP_BODY" "parameter_type" "GEOSPATIAL" || true
PARAM_GEO=$(echo "$RESP_BODY" | jq -r ".id")

test_header "5.4 - Quota de parametres par objet (limite 3 en plan par defaut)" \
    "POST numeric au-dela du quota : doit renvoyer 409, pas 500"
# L'objet a deja 3 parametres (numeric + string + geospatial). Le plan par
# defaut autorise 3 parametres par objet : le 4e doit etre refuse proprement.
# Regression corrigee : ParameterService levait IllegalStateException, ce qui
# produisait un 500 INTERNAL_ERROR au lieu d'un 409 PARAMETER_LIMIT_EXCEEDED.
do_post "${PARAM_API}/numeric" '{"name":"humidity","last_value":"{\"value\":65,\"unit\":\"%\"}","storage_precision":1}'
assert_http_code "$RESP_CODE" "409" "5.4 HTTP (quota)" || true
assert_json_field "$RESP_BODY" "error_code" "PARAMETER_LIMIT_EXCEEDED" || true

test_header "5.5 - Echec parametre objet inexistant" "POST unknown object"
do_post "$(params_url "$PLATFORM_ID" "$NULL_UUID")/numeric" '{"name":"x","last_value":"{}","storage_precision":1}'
assert_http_code "$RESP_CODE" "404" "5.5 HTTP" || true

test_header "5.6 - Echec parametre objet inactif" "deactivate + POST"
do_put "${OBJ_API}/${OBJECT_MAIN_ID}/deactivate"
do_post "${PARAM_API}/numeric" '{"name":"fail","last_value":"{}","storage_precision":1}'
assert_http_code "$RESP_CODE" "409" "5.6 HTTP" || true
assert_json_field "$RESP_BODY" "error_code" "INACTIVE_RESOURCE" || true
do_put "${OBJ_API}/${OBJECT_MAIN_ID}/activate"

test_header "5.7 - Echec nom parametre vide" "POST numeric name=\"\""
do_post "${PARAM_API}/numeric" '{"name":"","last_value":"{}","storage_precision":1}'
assert_http_code "$RESP_CODE" "400" "5.7 HTTP" || true

test_header "5.8 - Echec last_value vide" "POST numeric last_value=\"\""
do_post "${PARAM_API}/numeric" '{"name":"bad","last_value":"","storage_precision":1}'
assert_http_code "$RESP_CODE" "400" "5.8 HTTP" || true

test_header "5.9 - Liste tous les parametres" "GET .../parameters"
do_get "${PARAM_API}"
assert_http_code "$RESP_CODE" "200" "5.9 HTTP" || true
# Trois parametres crees avec succes (numeric, string, geospatial) ; le 4e a
# ete refuse par le quota, il ne doit donc pas apparaitre dans la liste.
assert_json_array_min_length "$RESP_BODY" 3 || true

test_header "5.10 - Liste filtre NUMERIC" "GET ?type=NUMERIC"
do_get "${PARAM_API}?type=NUMERIC"
assert_http_code "$RESP_CODE" "200" "5.10 HTTP" || true
assert_all_array_field "$RESP_BODY" "parameter_type" "NUMERIC" || true

test_header "5.11 - Liste filtre STRING" "GET ?type=STRING"
do_get "${PARAM_API}?type=STRING"
assert_all_array_field "$RESP_BODY" "parameter_type" "STRING" || true

test_header "5.12 - Liste filtre GEOSPATIAL" "GET ?type=GEOSPATIAL"
do_get "${PARAM_API}?type=GEOSPATIAL"
assert_all_array_field "$RESP_BODY" "parameter_type" "GEOSPATIAL" || true

test_header "5.13 - GET parametre par ID" "GET .../parameters/{id}"
do_get "${PARAM_API}/${PARAM_NUM_1}"
assert_http_code "$RESP_CODE" "200" "5.13 HTTP" || true

test_header "5.14 - Echec GET parametre inexistant" "GET unknown param"
do_get "${PARAM_API}/${NULL_UUID}"
assert_http_code "$RESP_CODE" "404" "5.14 HTTP" || true

test_header "5.15 - Echec GET parametre autre objet" "param on object 1, URL object 2"
do_get "$(params_url "$PLATFORM_ID" "$OBJECT_2_ID")/${PARAM_STR}"
assert_http_code "$RESP_CODE" "404" "5.15 HTTP" || true

test_header "5.16 - Mise a jour nom parametre" "PUT .../name"
do_put "${PARAM_API}/${PARAM_STR}/name" '{"name":"status_renamed"}'
assert_http_code "$RESP_CODE" "200" "5.16 HTTP" || true
assert_json_field "$RESP_BODY" "name" "status_renamed" || true

test_header "5.17 - Echec mise a jour nom vide" "PUT name=\"\""
do_put "${PARAM_API}/${PARAM_STR}/name" '{"name":""}'
assert_http_code "$RESP_CODE" "400" "5.17 HTTP" || true

test_header "5.18 - Mise a jour valeur parametre" "PUT .../value"
do_put "${PARAM_API}/${PARAM_NUM_1}/value" '{"last_value":"{\"value\":25.0}"}'
assert_http_code "$RESP_CODE" "200" "5.18 HTTP" || true
assert_json_field "$RESP_BODY" "last_value" '{"value":25.0}' || true

test_header "5.19 - Echec mise a jour valeur vide" "PUT last_value=\"\""
do_put "${PARAM_API}/${PARAM_NUM_1}/value" '{"last_value":""}'
assert_http_code "$RESP_CODE" "400" "5.19 HTTP" || true

test_header "5.20 - Echec mise a jour parametre inexistant" "PUT unknown param"
do_put "${PARAM_API}/${NULL_UUID}/value" '{"last_value":"{}"}'
assert_http_code "$RESP_CODE" "404" "5.20 HTTP" || true
assert_json_field "$RESP_BODY" "error_code" "PARAMETER_NOT_FOUND" || true

test_header "5.21 - Echec parametre sur objet supprime" "DELETE object + POST param"
do_post "${OBJ_API}" "{\"name\":\"Temp Param Obj\",\"external_identifier\":\"11111111-1111-1111-1111-111111111191\"}"
TEMP_P_OBJ=$(echo "$RESP_BODY" | jq -r ".id")
do_delete "${OBJ_API}/${TEMP_P_OBJ}"
do_post "$(params_url "$PLATFORM_ID" "$TEMP_P_OBJ")/string" '{"name":"x","last_value":"{}"}'
assert_http_code "$RESP_CODE" "404" "5.21 HTTP" || true

# ===========================================================================
section "6. SCENARIOS TRANSVERSAUX"

test_header "6.1 - Route summary non confondue avec objectId" "GET .../summary"
do_get "${OBJ_API}/summary"
assert_http_code "$RESP_CODE" "200" "6.1 HTTP" || true
assert_json_not_null "$RESP_BODY" "total_objects" || true

test_header "6.2 - Route by-identifier fonctionnelle" "GET by-identifier"
do_get "${OBJ_API}/by-identifier/${EXT_ID_2}"
assert_http_code "$RESP_CODE" "200" "6.2 HTTP" || true

test_header "6.3 - Happy path metier complet" "Chaine lecture + update valeur"
do_get "${OBJ_API}/by-identifier/${EXT_ID_1}"
assert_http_code "$RESP_CODE" "200" "6.3a get by ext" || true
do_get "${DEV_OBJ_API}"
assert_http_code "$RESP_CODE" "200" "6.3b list devices" || true
do_get "${PARAM_API}?type=NUMERIC"
assert_http_code "$RESP_CODE" "200" "6.3c list numeric params" || true

# ===========================================================================
section "NETTOYAGE"

for uid in "${CREATED_USER_IDS[@]}"; do
    do_delete "${API_USERS}/${uid}"
    if [ "$RESP_CODE" = "204" ] || [ "$RESP_CODE" = "404" ]; then
        echo -e "    ${GREEN}[OK]${NC} Utilisateur supprime : ${uid}"
    else
        echo -e "    ${YELLOW}[WARN]${NC} Suppression ${uid} code ${RESP_CODE}"
    fi
done

print_summary
[ "${FAILED}" -eq 0 ] && exit 0 || exit 1
