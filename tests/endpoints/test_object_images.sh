#!/usr/bin/env bash
# =============================================================================
#  Tests fonctionnels automatises - Images des objets
#  Yeofencer API
#
#  Usage : bash tests/endpoints/test_object_images.sh [BASE_URL]
#  Defaut : http://localhost:8080
#
#  Pre-requis : curl, jq, base64, dd
#  Le serveur doit etre demarre avant l'execution de ce script.
#  Reference : tests/endpoints/object_images_test_scenarios.md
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
TMP_DIR="$(mktemp -d)"
trap 'rm -rf "${TMP_DIR}"' EXIT

# 1x1 PNG transparent
PNG_FILE="${TMP_DIR}/pixel.png"
printf 'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==' | base64 -d > "${PNG_FILE}"
# Faux fichier non-image
PDF_FILE="${TMP_DIR}/not-an-image.txt"
printf 'this is definitely not an image' > "${PDF_FILE}"
# Fichier trop volumineux (> 10 Mo)
BIG_FILE="${TMP_DIR}/too-big.png"
dd if=/dev/zero of="${BIG_FILE}" bs=1048576 count=11 status=none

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
    local actual="$1"; local expected="$2"; local test_name="$3"
    if [ "$actual" = "$expected" ]; then
        echo -e "    ${GREEN}[PASS]${NC} Code HTTP : ${actual} (attendu : ${expected})"
        PASSED=$((PASSED + 1)); return 0
    else
        echo -e "    ${RED}[FAIL]${NC} Code HTTP : ${actual} (attendu : ${expected})"
        FAILED=$((FAILED + 1)); FAILED_NAMES+=("${test_name}"); return 1
    fi
}

assert_json_field() {
    local body="$1"; local field="$2"; local expected="$3"
    local actual
    actual=$(echo "$body" | jq -r ".$field" 2>/dev/null || echo "PARSE_ERROR")
    if [ "$actual" = "$expected" ]; then
        echo -e "    ${GREEN}[PASS]${NC} \$.${field} = \"${actual}\""
        PASSED=$((PASSED + 1)); return 0
    else
        echo -e "    ${RED}[FAIL]${NC} \$.${field} = \"${actual}\" (attendu : \"${expected}\")"
        FAILED=$((FAILED + 1)); FAILED_NAMES+=("\$.${field}=${expected}"); return 1
    fi
}

assert_json_not_null() {
    local body="$1"; local field="$2"
    local actual
    actual=$(echo "$body" | jq -r ".$field" 2>/dev/null || echo "null")
    if [ "$actual" != "null" ] && [ "$actual" != "" ]; then
        echo -e "    ${GREEN}[PASS]${NC} \$.${field} non null (\"${actual}\")"
        PASSED=$((PASSED + 1)); return 0
    else
        echo -e "    ${RED}[FAIL]${NC} \$.${field} est null ou vide"
        FAILED=$((FAILED + 1)); FAILED_NAMES+=("\$.${field} not null"); return 1
    fi
}

assert_json_array_length() {
    local body="$1"; local expected="$2"; local test_name="$3"
    local len
    len=$(echo "$body" | jq 'length' 2>/dev/null || echo "ERR")
    if [ "$len" = "$expected" ]; then
        echo -e "    ${GREEN}[PASS]${NC} Longueur tableau = ${len} (attendu : ${expected})"
        PASSED=$((PASSED + 1)); return 0
    else
        echo -e "    ${RED}[FAIL]${NC} Longueur tableau = ${len} (attendu : ${expected})"
        FAILED=$((FAILED + 1)); FAILED_NAMES+=("${test_name}"); return 1
    fi
}

do_post() {
    local url="$1"; local data="$2"; local response
    response=$(curl -s -w "\n%{http_code}" -X POST "$url" -H "Content-Type: application/json" -d "$data" 2>/dev/null)
    RESP_CODE=$(echo "$response" | tail -n 1); RESP_BODY=$(echo "$response" | sed '$d')
}
do_get() {
    local url="$1"; local response
    response=$(curl -s -w "\n%{http_code}" -X GET "$url" -H "Accept: application/json" 2>/dev/null)
    RESP_CODE=$(echo "$response" | tail -n 1); RESP_BODY=$(echo "$response" | sed '$d')
}
do_put() {
    local url="$1"; local response
    response=$(curl -s -w "\n%{http_code}" -X PUT "$url" 2>/dev/null)
    RESP_CODE=$(echo "$response" | tail -n 1); RESP_BODY=$(echo "$response" | sed '$d')
}
do_delete() {
    local url="$1"; local response
    response=$(curl -s -w "\n%{http_code}" -X DELETE "$url" 2>/dev/null)
    RESP_CODE=$(echo "$response" | tail -n 1); RESP_BODY=$(echo "$response" | sed '$d')
}
do_upload() {
    local url="$1"; local file="$2"; local mime="$3"; local response
    response=$(curl -s -w "\n%{http_code}" -X POST "$url" -F "file=@${file};type=${mime}" 2>/dev/null)
    RESP_CODE=$(echo "$response" | tail -n 1); RESP_BODY=$(echo "$response" | sed '$d')
}

images_url() { echo "${API_PLATFORMS}/$1/objects/$2/images"; }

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
echo -e "${WHITE}Yeofencer API - Tests Images d'objets${NC}"
echo -e "${DIM}URL : ${BASE_URL}${NC}"

HEALTH_CODE=$(curl -s -o /dev/null -w "%{http_code}" "${BASE_URL}/api/health" 2>/dev/null || echo "000")
if [ "$HEALTH_CODE" = "000" ]; then
    echo -e "${RED}Serveur inaccessible.${NC}"; exit 1
fi
echo -e "${GREEN}Serveur accessible (${HEALTH_CODE}).${NC}"

# ===========================================================================
section "0. PREPARATION"

SUFFIX=$(date +%s)

do_post "${API_USERS}/register" "{
    \"first_name\": \"ImgDev\", \"last_name\": \"Tester\",
    \"email\": \"imgdev_${SUFFIX}@test.com\", \"username\": \"imgdev_${SUFFIX}\",
    \"password\": \"Password123!\", \"role\": \"DEVELOPER\"
}"
DEV_ID=$(echo "$RESP_BODY" | jq -r ".id")
CREATED_USER_IDS+=("$DEV_ID")
echo -e "  Developer : ${DEV_ID}"

do_post "${API_USERS}/${DEV_ID}/subscription" '{
    "name": "Image Dev Plan", "price_per_month": 10.00, "duration_days": 30,
    "max_platforms": 3, "max_objects_per_platform": 20
}'

do_post "${API_PLATFORMS}" "{
    \"developer_id\": \"${DEV_ID}\", \"name\": \"Image Test Platform\",
    \"description\": \"Platform for image tests\"
}"
PLATFORM_ID=$(echo "$RESP_BODY" | jq -r ".id")
echo -e "  Platform  : ${PLATFORM_ID}"

do_post "${API_PLATFORMS}/${PLATFORM_ID}/objects" "{\"name\":\"Imaged Object\",\"external_identifier\":\"$(uuidgen 2>/dev/null || echo 22222222-2222-2222-2222-222222222201)\"}"
OBJECT_ID=$(echo "$RESP_BODY" | jq -r ".id")
echo -e "  Object    : ${OBJECT_ID}"

IMG_API="$(images_url "$PLATFORM_ID" "$OBJECT_ID")"

# ===========================================================================
section "1. UPLOAD D'IMAGES"

test_header "1.1 - Liste initiale vide" "GET .../images"
do_get "${IMG_API}"
assert_http_code "$RESP_CODE" "200" "1.1 HTTP" || true
assert_json_array_length "$RESP_BODY" "0" "1.1 empty list" || true

test_header "1.2 - Upload reussi (PNG)" "POST multipart .../images"
do_upload "${IMG_API}" "${PNG_FILE}" "image/png"
assert_http_code "$RESP_CODE" "201" "1.2 HTTP" || true
assert_json_field "$RESP_BODY" "content_type" "image/png" || true
assert_json_field "$RESP_BODY" "object_id" "${OBJECT_ID}" || true
assert_json_not_null "$RESP_BODY" "url" || true
assert_json_field "$RESP_BODY" "position" "0" || true
IMAGE_1_ID=$(echo "$RESP_BODY" | jq -r ".id")
IMAGE_1_URL=$(echo "$RESP_BODY" | jq -r ".url")

test_header "1.3 - Deuxieme upload (position incrementee)" "POST .../images"
do_upload "${IMG_API}" "${PNG_FILE}" "image/jpeg"
assert_http_code "$RESP_CODE" "201" "1.3 HTTP" || true
assert_json_field "$RESP_BODY" "position" "1" || true
IMAGE_2_ID=$(echo "$RESP_BODY" | jq -r ".id")

test_header "1.4 - L'image est servie par le handler statique" "GET url renvoyee"
SERVE_CODE=$(curl -s -o /dev/null -w "%{http_code}" "${BASE_URL}${IMAGE_1_URL}" 2>/dev/null || echo "000")
# url peut etre absolue ou relative
if [ "$SERVE_CODE" = "200" ]; then
    echo -e "    ${GREEN}[PASS]${NC} Image accessible (relative) : ${SERVE_CODE}"; PASSED=$((PASSED + 1))
else
    SERVE_CODE2=$(curl -s -o /dev/null -w "%{http_code}" "${IMAGE_1_URL}" 2>/dev/null || echo "000")
    if [ "$SERVE_CODE2" = "200" ]; then
        echo -e "    ${GREEN}[PASS]${NC} Image accessible (absolue) : ${SERVE_CODE2}"; PASSED=$((PASSED + 1))
    else
        echo -e "    ${RED}[FAIL]${NC} Image non servie (codes ${SERVE_CODE}/${SERVE_CODE2})"
        FAILED=$((FAILED + 1)); FAILED_NAMES+=("1.4 static serve")
    fi
fi

test_header "1.5 - Echec type non-image (415)" "POST application/pdf"
do_upload "${IMG_API}" "${PDF_FILE}" "application/pdf"
assert_http_code "$RESP_CODE" "415" "1.5 HTTP" || true
assert_json_field "$RESP_BODY" "error_code" "UNSUPPORTED_IMAGE_TYPE" || true

test_header "1.6 - Echec fichier trop volumineux (413)" "POST > 10 Mo"
do_upload "${IMG_API}" "${BIG_FILE}" "image/png"
assert_http_code "$RESP_CODE" "413" "1.6 HTTP" || true
assert_json_field "$RESP_BODY" "error_code" "IMAGE_TOO_LARGE" || true

test_header "1.7 - Echec objet inexistant (404)" "POST sur objet inconnu"
do_upload "$(images_url "$PLATFORM_ID" "$NULL_UUID")" "${PNG_FILE}" "image/png"
assert_http_code "$RESP_CODE" "404" "1.7 HTTP" || true
assert_json_field "$RESP_BODY" "error_code" "OBJECT_NOT_FOUND" || true

test_header "1.8 - Echec objet inactif (409)" "deactivate + upload"
do_put "${API_PLATFORMS}/${PLATFORM_ID}/objects/${OBJECT_ID}/deactivate"
do_upload "${IMG_API}" "${PNG_FILE}" "image/png"
assert_http_code "$RESP_CODE" "409" "1.8 HTTP" || true
assert_json_field "$RESP_BODY" "error_code" "INACTIVE_RESOURCE" || true
do_put "${API_PLATFORMS}/${PLATFORM_ID}/objects/${OBJECT_ID}/activate"

# ===========================================================================
section "2. CONSULTATION D'IMAGES"

test_header "2.1 - Liste des images" "GET .../images"
do_get "${IMG_API}"
assert_http_code "$RESP_CODE" "200" "2.1 HTTP" || true
assert_json_array_length "$RESP_BODY" "2" "2.1 length" || true

test_header "2.2 - GET image par ID" "GET .../images/{id}"
do_get "${IMG_API}/${IMAGE_1_ID}"
assert_http_code "$RESP_CODE" "200" "2.2 HTTP" || true
assert_json_field "$RESP_BODY" "id" "${IMAGE_1_ID}" || true

test_header "2.3 - Echec GET image inexistante" "GET unknown image"
do_get "${IMG_API}/${NULL_UUID}"
assert_http_code "$RESP_CODE" "404" "2.3 HTTP" || true
assert_json_field "$RESP_BODY" "error_code" "IMAGE_NOT_FOUND" || true

test_header "2.4 - Echec liste objet mauvaise plateforme" "GET wrong platform"
do_get "$(images_url "$NULL_UUID" "$OBJECT_ID")"
assert_http_code "$RESP_CODE" "404" "2.4 HTTP" || true

# ===========================================================================
section "3. SUPPRESSION D'IMAGES"

test_header "3.1 - Suppression image" "DELETE .../images/{id}"
do_delete "${IMG_API}/${IMAGE_2_ID}"
assert_http_code "$RESP_CODE" "204" "3.1 HTTP" || true

test_header "3.2 - Liste apres suppression" "GET .../images"
do_get "${IMG_API}"
assert_json_array_length "$RESP_BODY" "1" "3.2 length" || true

test_header "3.3 - Echec DELETE image deja supprimee" "DELETE twice"
do_delete "${IMG_API}/${IMAGE_2_ID}"
assert_http_code "$RESP_CODE" "404" "3.3 HTTP" || true

# ===========================================================================
section "4. PLAFOND PAR OBJET (max 10)"

test_header "4.1 - Atteindre la limite de 10 images" "Uploads jusqu'au plafond"
# Une image existe deja (IMAGE_1). On en ajoute 9 pour atteindre 10.
LIMIT_OK=1
for i in $(seq 1 9); do
    do_upload "${IMG_API}" "${PNG_FILE}" "image/png"
    if [ "$RESP_CODE" != "201" ]; then LIMIT_OK=0; fi
done
if [ "$LIMIT_OK" = "1" ]; then
    echo -e "    ${GREEN}[PASS]${NC} 9 images supplementaires acceptees (total 10)"; PASSED=$((PASSED + 1))
else
    echo -e "    ${RED}[FAIL]${NC} Une image dans le remplissage a echoue"; FAILED=$((FAILED + 1)); FAILED_NAMES+=("4.1 fill")
fi

test_header "4.2 - Echec 11e image (409)" "POST au-dela du plafond"
do_upload "${IMG_API}" "${PNG_FILE}" "image/png"
assert_http_code "$RESP_CODE" "409" "4.2 HTTP" || true
assert_json_field "$RESP_BODY" "error_code" "IMAGE_LIMIT_EXCEEDED" || true

# ===========================================================================
section "5. NETTOYAGE EN CASCADE A LA SUPPRESSION DE L'OBJET"

test_header "5.1 - Suppression objet purge ses images" "DELETE object + recreate + liste vide"
do_delete "${API_PLATFORMS}/${PLATFORM_ID}/objects/${OBJECT_ID}"
assert_http_code "$RESP_CODE" "204" "5.1a delete object" || true
do_get "${IMG_API}"
assert_http_code "$RESP_CODE" "404" "5.1b images of deleted object" || true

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
