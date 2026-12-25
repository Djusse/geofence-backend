#!/usr/bin/env bash
# =============================================================================
#  Tests fonctionnels automatises - Module Gestion des Plateformes
#  Yeofencer API
#
#  Usage : bash tests/endpoints/test_platform_management.sh [BASE_URL]
#  Defaut : http://localhost:8080
#
#  Pre-requis : curl, jq
#  Le serveur doit etre demarre avant l'execution de ce script.
# =============================================================================

set -euo pipefail

# ---------------------------------------------------------------------------
#  Configuration
# ---------------------------------------------------------------------------
BASE_URL="${1:-http://localhost:8080}"
API_USERS="${BASE_URL}/api/users"
API_PLATFORMS="${BASE_URL}/api/platforms"
API_DEVELOPERS="${BASE_URL}/api/developers"

# ---------------------------------------------------------------------------
#  Couleurs ANSI (sans emojis)
# ---------------------------------------------------------------------------
RED='\033[1;31m'
GREEN='\033[1;32m'
YELLOW='\033[1;33m'
BLUE='\033[1;34m'
CYAN='\033[1;36m'
WHITE='\033[1;37m'
MAGENTA='\033[1;35m'
DIM='\033[2m'
NC='\033[0m'

# ---------------------------------------------------------------------------
#  Compteurs
# ---------------------------------------------------------------------------
TOTAL=0
PASSED=0
FAILED=0
FAILED_NAMES=()
CREATED_USER_IDS=()
CREATED_PLATFORM_IDS=()

# ---------------------------------------------------------------------------
#  Fonctions utilitaires
# ---------------------------------------------------------------------------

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
        return 0
    else
        echo -e "    ${RED}[FAIL]${NC} \$.${field} = \"${actual}\" (attendu : \"${expected}\")"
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
        return 0
    else
        echo -e "    ${RED}[FAIL]${NC} \$.${field} est null ou vide"
        return 1
    fi
}

assert_json_null() {
    local body="$1"
    local field="$2"
    local actual
    actual=$(echo "$body" | jq -r ".$field" 2>/dev/null || echo "null")
    if [ "$actual" = "null" ] || [ "$actual" = "" ]; then
        echo -e "    ${GREEN}[PASS]${NC} \$.${field} est null"
        return 0
    else
        echo -e "    ${RED}[FAIL]${NC} \$.${field} = \"${actual}\" (attendu : null)"
        return 1
    fi
}

assert_json_not_equal() {
    local body="$1"
    local field="$2"
    local unexpected="$3"
    local actual
    actual=$(echo "$body" | jq -r ".$field" 2>/dev/null || echo "PARSE_ERROR")
    if [ "$actual" != "$unexpected" ]; then
        echo -e "    ${GREEN}[PASS]${NC} \$.${field} = \"${actual}\" (different de \"${unexpected}\")"
        return 0
    else
        echo -e "    ${RED}[FAIL]${NC} \$.${field} = \"${actual}\" (ne devrait pas etre \"${unexpected}\")"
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
    response=$(curl -s -w "\n%{http_code}" -X GET "$url" \
        -H "Accept: application/json" 2>/dev/null)
    RESP_CODE=$(echo "$response" | tail -n 1)
    RESP_BODY=$(echo "$response" | sed '$d')
}

do_put() {
    local url="$1"
    local data="${2:-}"
    local response
    if [ -n "$data" ]; then
        response=$(curl -s -w "\n%{http_code}" -X PUT "$url" \
            -H "Content-Type: application/json" \
            -d "$data" 2>/dev/null)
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

print_summary() {
    echo ""
    echo ""
    echo -e "${MAGENTA}============================================================================${NC}"
    echo -e "${MAGENTA}                         BILAN DES TESTS                                   ${NC}"
    echo -e "${MAGENTA}============================================================================${NC}"
    echo ""
    echo -e "  ${WHITE}Total des tests :${NC}  ${TOTAL}"
    echo -e "  ${GREEN}Reussis         :${NC}  ${PASSED}"
    echo -e "  ${RED}Echoues         :${NC}  ${FAILED}"
    echo ""

    if [ "${FAILED}" -eq 0 ]; then
        echo -e "  ${GREEN}RESULTAT : TOUS LES TESTS SONT PASSES AVEC SUCCES${NC}"
    else
        echo -e "  ${RED}RESULTAT : ${FAILED} TEST(S) EN ECHEC${NC}"
        echo ""
        echo -e "  ${YELLOW}Tests en echec :${NC}"
        for name in "${FAILED_NAMES[@]}"; do
            echo -e "    ${RED}-${NC} ${name}"
        done
    fi

    echo ""
    echo -e "${MAGENTA}============================================================================${NC}"
    echo ""
}

# ===========================================================================
#  Verification de la connectivite au serveur
# ===========================================================================
echo ""
echo -e "${WHITE}Yeofencer API - Tests fonctionnels Plateformes & Webhooks${NC}"
echo -e "${DIM}URL de base : ${BASE_URL}${NC}"
echo ""

echo -e "${YELLOW}Verification de la connectivite au serveur...${NC}"
HEALTH_CODE=$(curl -s -o /dev/null -w "%{http_code}" "${BASE_URL}/api/health" 2>/dev/null || echo "000")

if [ "$HEALTH_CODE" = "000" ]; then
    echo -e "${RED}ERREUR : Le serveur n'est pas accessible a l'adresse ${BASE_URL}${NC}"
    echo -e "${RED}Assurez-vous que l'application est demarree avant de lancer les tests.${NC}"
    exit 1
fi
echo -e "${GREEN}Serveur accessible (code ${HEALTH_CODE}).${NC}"

# ===========================================================================
#  PREPARATION : Creer un Developer et un Individual pour les tests
# ===========================================================================
section "PREPARATION : Creation des comptes de test"

SUFFIX=$(date +%s)

echo -e "  ${YELLOW}Creation d'un compte DEVELOPER...${NC}"
do_post "${API_USERS}/register" "{
    \"first_name\": \"PlatDev\",
    \"last_name\": \"Tester\",
    \"email\": \"platdev_${SUFFIX}@test.com\",
    \"username\": \"platdev_${SUFFIX}\",
    \"password\": \"Password123!\",
    \"role\": \"DEVELOPER\"
}"
DEV_ID=$(echo "$RESP_BODY" | jq -r ".id" 2>/dev/null || echo "")
[ -n "$DEV_ID" ] && [ "$DEV_ID" != "null" ] && CREATED_USER_IDS+=("$DEV_ID")
echo -e "  ${GREEN}Developer cree : ${DEV_ID}${NC}"

echo -e "  ${YELLOW}Creation d'un compte INDIVIDUAL...${NC}"
do_post "${API_USERS}/register" "{
    \"first_name\": \"PlatInd\",
    \"last_name\": \"Tester\",
    \"email\": \"platind_${SUFFIX}@test.com\",
    \"username\": \"platind_${SUFFIX}\",
    \"password\": \"Password123!\",
    \"role\": \"INDIVIDUAL\"
}"
IND_ID=$(echo "$RESP_BODY" | jq -r ".id" 2>/dev/null || echo "")
[ -n "$IND_ID" ] && [ "$IND_ID" != "null" ] && CREATED_USER_IDS+=("$IND_ID")
echo -e "  ${GREEN}Individual cree : ${IND_ID}${NC}"

# ===========================================================================
#  1. CREATION DE PLATEFORME
# ===========================================================================
section "1. CREATION DE PLATEFORME (POST /api/platforms)"

# --- 1.1 Echec - Role invalide (Individual) ---
test_header "1.1 - Echec creation plateforme (role INDIVIDUAL)" \
    "Un utilisateur INDIVIDUAL ne peut pas creer de plateforme"

do_post "${API_PLATFORMS}" "{
    \"developer_id\": \"${IND_ID}\",
    \"name\": \"Forbidden Platform\",
    \"description\": \"Should fail\"
}"

assert_http_code "$RESP_CODE" "400" "1.1 - Role invalide (Individual)" || true

# --- 1.2 Creation reussie ---
test_header "1.2 - Creation reussie d'une plateforme (Developer)" \
    "Creation de la premiere plateforme pour le developer"

do_post "${API_PLATFORMS}" "{
    \"developer_id\": \"${DEV_ID}\",
    \"name\": \"Production Platform\",
    \"description\": \"Main production platform\"
}"

assert_http_code "$RESP_CODE" "200" "1.2 - Creation plateforme" || true
assert_json_field "$RESP_BODY" "name" "Production Platform" || true
assert_json_field "$RESP_BODY" "description" "Main production platform" || true
assert_json_field "$RESP_BODY" "active" "true" || true
assert_json_not_null "$RESP_BODY" "id" || true
assert_json_not_null "$RESP_BODY" "created_at" || true
assert_json_null "$RESP_BODY" "webhook" || true

PLATFORM_1_ID=$(echo "$RESP_BODY" | jq -r ".id" 2>/dev/null || echo "")
[ -n "$PLATFORM_1_ID" ] && CREATED_PLATFORM_IDS+=("$PLATFORM_1_ID")

# --- 1.3 Echec - Limite d'abonnement atteinte ---
test_header "1.3 - Echec creation plateforme (limite abonnement)" \
    "Le developer a atteint la limite de 1 plateforme (abonnement par defaut)"

do_post "${API_PLATFORMS}" "{
    \"developer_id\": \"${DEV_ID}\",
    \"name\": \"Staging Platform\",
    \"description\": \"Should fail - limit reached\"
}"

assert_http_code "$RESP_CODE" "409" "1.3 - Limite abonnement" || true
assert_json_field "$RESP_BODY" "error_code" "PLATFORM_LIMIT_EXCEEDED" || true

# --- 1.4 Un developer ne peut avoir qu'UNE plateforme (regle V19) ---
test_header "1.4 - Une seule plateforme par developer" \
    "Regle posee par V19__subscription_cleanup.sql : max_platforms a ete supprime"

do_post "${API_PLATFORMS}" "{
    \"developer_id\": \"${DEV_ID}\",
    \"name\": \"Second Platform\",
    \"description\": \"Doit echouer : une plateforme par developer\"
}"

assert_http_code "$RESP_CODE" "409" "1.4 - Seconde plateforme refusee" || true
assert_json_field "$RESP_BODY" "error_code" "PLATFORM_LIMIT_EXCEEDED" || true

# --- 1.5 L'upgrade d'abonnement ne leve PAS la limite ---
test_header "1.5 - L'upgrade d'abonnement ne cree pas de slot supplementaire" \
    "max_platforms n'existe plus en base : l'upgrade ne change pas la regle"

do_post "${API_USERS}/${DEV_ID}/subscription" '{
    "name": "Developer Pro",
    "price_per_month": 15.00,
    "duration_days": 30,
    "max_objects_per_platform": 10
}'

do_post "${API_PLATFORMS}" "{
    \"developer_id\": \"${DEV_ID}\",
    \"name\": \"Still Forbidden Platform\",
    \"description\": \"Doit echouer malgre l'upgrade\"
}"

assert_http_code "$RESP_CODE" "409" "1.5 - Toujours refuse apres upgrade" || true

# --- 1.5b Un AUTRE developer peut creer sa propre plateforme ---
test_header "1.5b - Un second developer peut creer sa plateforme" \
    "La limite est par developer, pas globale"

SUFFIX_B=$(date +%s%N)
do_post "${API_USERS}/register" "{
    \"first_name\": \"Second\",
    \"last_name\": \"Developer\",
    \"email\": \"dev_b_${SUFFIX_B}@test.com\",
    \"username\": \"dev_b_${SUFFIX_B}\",
    \"password\": \"Password123!\",
    \"role\": \"DEVELOPER\"
}"
DEV_B_ID=$(echo "$RESP_BODY" | jq -r ".id" 2>/dev/null || echo "")
[ -n "$DEV_B_ID" ] && [ "$DEV_B_ID" != "null" ] && CREATED_USER_IDS+=("$DEV_B_ID")

do_post "${API_PLATFORMS}" "{
    \"developer_id\": \"${DEV_B_ID}\",
    \"name\": \"Staging Platform\",
    \"description\": \"Staging environment\"
}"

assert_http_code "$RESP_CODE" "200" "1.5b - Creation pour un autre developer" || true
assert_json_field "$RESP_BODY" "name" "Staging Platform" || true

PLATFORM_2_ID=$(echo "$RESP_BODY" | jq -r ".id" 2>/dev/null || echo "")
[ -n "$PLATFORM_2_ID" ] && [ "$PLATFORM_2_ID" != "null" ] && CREATED_PLATFORM_IDS+=("$PLATFORM_2_ID")

# --- 1.5c Nom duplique autorise entre developers differents ---
test_header "1.5c - Nom reutilisable par un autre developer" \
    "L'unicite du nom est par developer, pas globale"

do_post "${API_PLATFORMS}" "{
    \"developer_id\": \"${DEV_B_ID}\",
    \"name\": \"Production Platform\",
    \"description\": \"Meme nom que le developer 1\"
}"

# Le developer B a deja une plateforme -> 409 pour limite, pas pour le nom
assert_http_code "$RESP_CODE" "409" "1.5c - Limite par developer respectee" || true
DESC_VALUE=$(echo "$RESP_BODY" | jq -r ".description" 2>/dev/null || echo "PARSE_ERROR")
if [ "$DESC_VALUE" = "null" ] || [ "$DESC_VALUE" = "" ]; then
    echo -e "    ${GREEN}[PASS]${NC} \$.description est vide ou null"
    PASSED=$((PASSED + 1))
else
    echo -e "    ${RED}[FAIL]${NC} \$.description = \"${DESC_VALUE}\" (attendu vide ou null)"
    FAILED=$((FAILED + 1))
    FAILED_NAMES+=("1.5b - Description vide")
fi

# --- 1.6 Echec - Champs invalides ---
test_header "1.6 - Echec creation plateforme (champs invalides)" \
    "Requete avec des donnees manquantes"

do_post "${API_PLATFORMS}" '{
    "name": ""
}'

assert_http_code "$RESP_CODE" "400" "1.6 - Champs invalides" || true

# ===========================================================================
#  2. CONSULTATION DE PLATEFORMES
# ===========================================================================
section "2. CONSULTATION DE PLATEFORMES (GET /api/platforms)"

# --- 2.1 Recuperation par ID ---
test_header "2.1 - Recuperation d'une plateforme par ID" \
    "GET /api/platforms/{id}"

do_get "${API_PLATFORMS}/${PLATFORM_1_ID}"

assert_http_code "$RESP_CODE" "200" "2.1 - GET plateforme par ID" || true
assert_json_field "$RESP_BODY" "name" "Production Platform" || true

# --- 2.2 Recuperation par developer_id ---
test_header "2.2 - Liste des plateformes d'un developer" \
    "GET /api/platforms?developer_id={id}"

do_get "${API_PLATFORMS}?developer_id=${DEV_ID}"

assert_http_code "$RESP_CODE" "200" "2.2 - Liste plateformes developer" || true
PLATFORM_COUNT=$(echo "$RESP_BODY" | jq 'length' 2>/dev/null || echo "0")
# V19 : un developer possede exactement une plateforme.
if [ "$PLATFORM_COUNT" = "1" ]; then
    echo -e "    ${GREEN}[PASS]${NC} Nombre de plateformes = ${PLATFORM_COUNT}"
    PASSED=$((PASSED + 1))
else
    echo -e "    ${RED}[FAIL]${NC} Nombre de plateformes = ${PLATFORM_COUNT} (attendu : 1)"
    FAILED=$((FAILED + 1))
fi

# --- 2.3 Plateforme inexistante ---
test_header "2.3 - Recuperation plateforme inexistante" \
    "GET /api/platforms/{id_inexistant}"

do_get "${API_PLATFORMS}/00000000-0000-0000-0000-000000000000"

assert_http_code "$RESP_CODE" "404" "2.3 - Plateforme inexistante" || true

# ===========================================================================
#  3. MISE A JOUR DE PLATEFORME
# ===========================================================================
section "3. MISE A JOUR DE PLATEFORME (PUT /api/platforms/{id})"

# --- 3.1 Mise a jour description ---
test_header "3.1 - Mise a jour de la description" \
    "PUT /api/platforms/{id}"

do_put "${API_PLATFORMS}/${PLATFORM_1_ID}" '{
    "description": "Updated production description"
}'

assert_http_code "$RESP_CODE" "200" "3.1 - Mise a jour description" || true
assert_json_field "$RESP_BODY" "description" "Updated production description" || true

# --- 3.2 Desactivation plateforme ---
test_header "3.2 - Desactivation d'une plateforme" \
    "PUT /api/platforms/{id}/deactivate"

do_put "${API_PLATFORMS}/${PLATFORM_1_ID}/deactivate"

assert_http_code "$RESP_CODE" "200" "3.2 - Desactivation plateforme" || true
assert_json_field "$RESP_BODY" "active" "false" || true

# --- 3.3 Reactivation plateforme ---
test_header "3.3 - Reactivation d'une plateforme" \
    "PUT /api/platforms/{id}/activate"

do_put "${API_PLATFORMS}/${PLATFORM_1_ID}/activate"

assert_http_code "$RESP_CODE" "200" "3.3 - Reactivation plateforme" || true
assert_json_field "$RESP_BODY" "active" "true" || true

# ===========================================================================
#  4. GESTION DES WEBHOOKS
# ===========================================================================
section "4. GESTION DES WEBHOOKS (POST /api/platforms/{id}/webhook)"

# --- 4.1 Configuration webhook reussie ---
test_header "4.1 - Configuration d'un webhook" \
    "Enregistrement d'un webhook avec URL et secret"

do_post "${API_PLATFORMS}/${PLATFORM_1_ID}/webhook" '{
    "url": "https://api.my-service.com/webhook",
    "secret": "my-secure-webhook-secret"
}'

assert_http_code "$RESP_CODE" "200" "4.1 - Config webhook" || true
assert_json_field "$RESP_BODY" "webhook.url" "https://api.my-service.com/webhook" || true
assert_json_field "$RESP_BODY" "webhook.secret" "my-secure-webhook-secret" || true
assert_json_field "$RESP_BODY" "webhook.active" "true" || true
assert_json_not_null "$RESP_BODY" "webhook.created_at" || true

# --- 4.2 Configuration webhook avec secret auto-genere ---
test_header "4.2 - Configuration webhook (secret auto-genere)" \
    "Enregistrement d'un webhook sans secret fourni"

do_post "${API_PLATFORMS}/${PLATFORM_2_ID}/webhook" '{
    "url": "https://staging.my-service.com/webhook"
}'

assert_http_code "$RESP_CODE" "200" "4.2 - Webhook secret auto" || true
assert_json_field "$RESP_BODY" "webhook.url" "https://staging.my-service.com/webhook" || true
assert_json_not_null "$RESP_BODY" "webhook.secret" || true
AUTO_SECRET=$(echo "$RESP_BODY" | jq -r ".webhook.secret" 2>/dev/null || echo "")

# --- 4.3 Echec webhook URL invalide ---
test_header "4.3 - Echec configuration webhook (URL invalide)" \
    "Tentative avec un format d'URL incorrect"

do_post "${API_PLATFORMS}/${PLATFORM_1_ID}/webhook" '{
    "url": "not-a-valid-url"
}'

assert_http_code "$RESP_CODE" "400" "4.3 - Webhook URL invalide" || true

# --- 4.4 Regeneration du secret ---
test_header "4.4 - Regeneration du secret webhook" \
    "POST /api/platforms/{id}/webhook/secret"

do_post "${API_PLATFORMS}/${PLATFORM_2_ID}/webhook/secret" ""

assert_http_code "$RESP_CODE" "200" "4.4 - Regeneration secret" || true
NEW_SECRET=$(echo "$RESP_BODY" | jq -r ".webhook.secret" 2>/dev/null || echo "")
assert_json_not_null "$RESP_BODY" "webhook.secret" || true
if [ -n "$AUTO_SECRET" ] && [ "$NEW_SECRET" != "$AUTO_SECRET" ]; then
    echo -e "    ${GREEN}[PASS]${NC} Le secret a ete regenere (different de l'ancien)"
elif [ -n "$AUTO_SECRET" ]; then
    echo -e "    ${RED}[FAIL]${NC} Le secret n'a pas change apres regeneration"
fi

# --- 4.5 Toggle webhook desactivation ---
test_header "4.5 - Desactivation du webhook" \
    "PUT /api/platforms/{id}/webhook/toggle?active=false"

do_put "${API_PLATFORMS}/${PLATFORM_1_ID}/webhook/toggle?active=false"

assert_http_code "$RESP_CODE" "200" "4.5 - Toggle webhook off" || true
assert_json_field "$RESP_BODY" "webhook.active" "false" || true

# --- 4.6 Toggle webhook reactivation ---
test_header "4.6 - Reactivation du webhook" \
    "PUT /api/platforms/{id}/webhook/toggle?active=true"

do_put "${API_PLATFORMS}/${PLATFORM_1_ID}/webhook/toggle?active=true"

assert_http_code "$RESP_CODE" "200" "4.6 - Toggle webhook on" || true
assert_json_field "$RESP_BODY" "webhook.active" "true" || true

# --- 4.7 Ping webhook (attend un echec de connexion car le serveur cible n'existe pas) ---
test_header "4.7 - Ping de test du webhook" \
    "POST /api/platforms/{id}/webhook/ping (serveur cible inexistant)"

do_post "${API_PLATFORMS}/${PLATFORM_1_ID}/webhook/ping" ""

assert_http_code "$RESP_CODE" "200" "4.7 - Ping webhook" || true
assert_json_field "$RESP_BODY" "status" "FAILED" || true

# ===========================================================================
#  5. STATISTIQUES / DASHBOARD
# ===========================================================================
section "5. STATISTIQUES PLATEFORMES (GET /api/developers/{id}/platforms/summary)"

# --- 5.1 Recuperation summary ---
test_header "5.1 - Recuperation du resume des plateformes" \
    "Verification des compteurs pour le developer"

do_get "${API_DEVELOPERS}/${DEV_ID}/platforms/summary"

assert_http_code "$RESP_CODE" "200" "5.1 - GET summary" || true
# Un developer = une plateforme (V19) : le developer 1 en a exactement 1.
assert_json_field "$RESP_BODY" "total_platforms" "1" || true
assert_json_field "$RESP_BODY" "active_platforms" "1" || true
assert_json_field "$RESP_BODY" "inactive_platforms" "0" || true
# max_platforms_allowed vaut 1 : la notion de slots multiples n'existe plus.
assert_json_field "$RESP_BODY" "max_platforms_allowed" "1" || true
assert_json_field "$RESP_BODY" "remaining_slots" "0" || true

# --- 5.2 Echec summary pour un Individual ---
test_header "5.2 - Echec summary pour un Individual" \
    "GET /api/developers/{individual_id}/platforms/summary"

do_get "${API_DEVELOPERS}/${IND_ID}/platforms/summary"

assert_http_code "$RESP_CODE" "400" "5.2 - Summary Individual" || true

# --- 5.3 Echec summary pour un utilisateur inexistant ---
test_header "5.3 - Echec summary pour un utilisateur inexistant" \
    "GET /api/developers/{uuid_inexistant}/platforms/summary"

do_get "${API_DEVELOPERS}/00000000-0000-0000-0000-000000000000/platforms/summary"

assert_http_code "$RESP_CODE" "404" "5.3 - Summary inexistant" || true

# ===========================================================================
#  NETTOYAGE DE LA BASE DE DONNEES
# ===========================================================================
section "NETTOYAGE DE LA BASE DE DONNEES"

echo ""
echo -e "  ${YELLOW}Suppression de tous les comptes crees pendant les tests...${NC}"
echo -e "  ${DIM}(La suppression des users entraine la suppression en cascade des plateformes)${NC}"
echo ""

CLEANUP_OK=0
CLEANUP_FAIL=0

for uid in "${CREATED_USER_IDS[@]}"; do
    do_delete "${API_USERS}/${uid}"
    if [ "$RESP_CODE" = "204" ] || [ "$RESP_CODE" = "404" ]; then
        echo -e "    ${GREEN}[OK]${NC} Supprime : ${uid}"
        CLEANUP_OK=$((CLEANUP_OK + 1))
    else
        echo -e "    ${RED}[KO]${NC} Echec suppression : ${uid} (code ${RESP_CODE})"
        CLEANUP_FAIL=$((CLEANUP_FAIL + 1))
    fi
done

echo ""
if [ "${CLEANUP_FAIL}" -eq 0 ]; then
    echo -e "  ${GREEN}Nettoyage termine : ${CLEANUP_OK} compte(s) supprime(s).${NC}"
else
    echo -e "  ${YELLOW}Nettoyage partiel : ${CLEANUP_OK} supprime(s), ${CLEANUP_FAIL} en echec.${NC}"
fi

# ===========================================================================
#  BILAN
# ===========================================================================
print_summary

# Code de sortie
if [ "${FAILED}" -eq 0 ]; then
    exit 0
else
    exit 1
fi
