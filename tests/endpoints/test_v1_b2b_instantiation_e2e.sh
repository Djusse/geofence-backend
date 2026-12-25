#!/usr/bin/env bash
# =============================================================================
#  E2E — Instanciation B2B Plateforme
#
#  Teste l'intégralité du flux B2B :
#   1. Préparation : création compte développeur, plateforme, template
#   2. Génération d'une clé API plateforme (gf_org_...)
#   3. Authentification par Clé API (sans JWT)
#   4. Instanciation via POST /v1/instances (avec clé API uniquement)
#   5. Vérification du dispositif généré
#   6. Non-régression : les appels JWT particuliers restent intacts
#
#  Usage : bash tests/endpoints/test_v1_b2b_instantiation_e2e.sh [BASE_URL]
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
YELLOW='\033[1;33m'
WHITE='\033[1;37m'
DIM='\033[2m'
NC='\033[0m'

TOTAL=0
PASSED=0
FAILED=0

# ─── Helpers ────────────────────────────────────────────────────────────────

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

pass() { echo -e "    ${GREEN}[PASS]${NC} $1"; PASSED=$((PASSED + 1)); }
fail() { echo -e "    ${RED}[FAIL]${NC} $1\n      Body: ${RESP_BODY:-}"; FAILED=$((FAILED + 1)); }

assert_http_code() {
    local actual="$1" expected="$2"
    if [ "$actual" = "$expected" ]; then pass "HTTP $actual"
    else fail "HTTP $actual (attendu $expected)"; fi
}

assert_json_field() {
    local body="$1" field="$2" expected="$3"
    local actual
    actual=$(echo "$body" | jq -r ".${field}" 2>/dev/null || echo "null")
    if [ "$actual" = "$expected" ]; then pass "\$.${field} = $expected"
    else fail "\$.${field} = $actual (attendu $expected)"; fi
}

assert_json_not_null() {
    local body="$1" field="$2"
    local actual
    actual=$(echo "$body" | jq -r ".${field}" 2>/dev/null || echo "null")
    if [ "$actual" != "null" ] && [ -n "$actual" ]; then pass "\$.${field} présent"
    else fail "\$.${field} absent ou null"; fi
}

# HTTP helpers - do_post avec clé API ou JWT
do_post_jwt() {
    local url="$1" data="$2" token="$3"
    local response
    response=$(curl -s -w "\n%{http_code}" -X POST "$url" \
        -H "Content-Type: application/json" \
        -H "Authorization: Bearer ${token}" \
        -d "$data" 2>/dev/null)
    RESP_CODE=$(echo "$response" | tail -n 1)
    RESP_BODY=$(echo "$response" | sed '$d')
}

do_post_apikey() {
    local url="$1" data="$2" apikey="$3"
    local response
    response=$(curl -s -w "\n%{http_code}" -X POST "$url" \
        -H "Content-Type: application/json" \
        -H "Authorization: Bearer ${apikey}" \
        -d "$data" 2>/dev/null)
    RESP_CODE=$(echo "$response" | tail -n 1)
    RESP_BODY=$(echo "$response" | sed '$d')
}

do_post_no_auth() {
    local url="$1" data="$2"
    local response
    response=$(curl -s -w "\n%{http_code}" -X POST "$url" \
        -H "Content-Type: application/json" \
        -d "$data" 2>/dev/null)
    RESP_CODE=$(echo "$response" | tail -n 1)
    RESP_BODY=$(echo "$response" | sed '$d')
}

do_get_jwt() {
    local url="$1" token="$2"
    local response
    response=$(curl -s -w "\n%{http_code}" -X GET "$url" \
        -H "Accept: application/json" \
        -H "Authorization: Bearer ${token}" 2>/dev/null)
    RESP_CODE=$(echo "$response" | tail -n 1)
    RESP_BODY=$(echo "$response" | sed '$d')
}

do_post_mesure() {
    local url="$1" data="$2"
    local response
    response=$(curl -s -w "\n%{http_code}" -X POST "$url" \
        -H "Content-Type: application/json" \
        -d "$data" 2>/dev/null)
    RESP_CODE=$(echo "$response" | tail -n 1)
    RESP_BODY=$(echo "$response" | sed '$d')
}

# ─── Health check ────────────────────────────────────────────────────────────

echo ""
echo -e "${WHITE}╔══════════════════════════════════════════════════════════════╗${NC}"
echo -e "${WHITE}║     Yeofencer — E2E Tests B2B Instanciation Plateforme        ║${NC}"
echo -e "${WHITE}╚══════════════════════════════════════════════════════════════╝${NC}"
echo -e "${DIM}URL : ${BASE_URL}${NC}"

HEALTH_CODE=$(curl -s -o /dev/null -w "%{http_code}" "${BASE_URL}/api/health" 2>/dev/null || echo "000")
if [ "$HEALTH_CODE" = "000" ]; then
    echo -e "${RED}❌ Serveur inaccessible sur ${BASE_URL}. Démarrez l'API d'abord.${NC}"
    exit 1
fi
echo -e "${GREEN}✅ Serveur accessible (HTTP ${HEALTH_CODE})${NC}"

# ─── Phase 1 : Préparation ───────────────────────────────────────────────────

section "1. PREPARATION : Compte Développeur + Plateforme + Abonnement"

SUFFIX=$(date +%s)
EMAIL="b2b_e2e_${SUFFIX}@test.com"
PASSWORD="Password123!"

echo -e "  ${DIM}Email: ${EMAIL}${NC}"

test_header "Inscription compte développeur (DEVELOPER)" "POST /api/users/register"
do_post_no_auth "${API_USERS}/register" "{
  \"first_name\": \"B2B\",
  \"last_name\": \"Tester\",
  \"email\": \"${EMAIL}\",
  \"username\": \"b2b_e2e_${SUFFIX}\",
  \"password\": \"${PASSWORD}\",
  \"role\": \"DEVELOPER\"
}"
assert_http_code "$RESP_CODE" "200" || true
DEV_ID=$(echo "$RESP_BODY" | jq -r ".id")
assert_json_not_null "$RESP_BODY" "id" || true
echo -e "  ${DIM}DEV_ID = ${DEV_ID}${NC}"

test_header "Création de la plateforme" "POST /api/platforms"
do_post_no_auth "${API_PLATFORMS}" "{
  \"developer_id\": \"${DEV_ID}\",
  \"name\": \"FleetManager E2E\",
  \"description\": \"Plateforme de test B2B\"
}"
assert_http_code "$RESP_CODE" "200" || true
PLATFORM_ID=$(echo "$RESP_BODY" | jq -r ".id")
assert_json_not_null "$RESP_BODY" "id" || true
echo -e "  ${DIM}PLATFORM_ID = ${PLATFORM_ID}${NC}"

test_header "Login développeur pour JWT" "POST /v1/auth/login"
do_post_no_auth "${V1}/auth/login" "{
  \"email\": \"${EMAIL}\",
  \"motDePasse\": \"${PASSWORD}\",
  \"seRappelerDeMoi\": false
}"
assert_http_code "$RESP_CODE" "200" || true
JWT=$(echo "$RESP_BODY" | jq -r ".token")

if [ -z "$JWT" ] || [ "$JWT" = "null" ]; then
    echo -e "${RED}❌ Impossible d'obtenir un JWT. Arrêt du test.${NC}"
    exit 1
fi
echo -e "  ${DIM}JWT obtenu ✓${NC}"

# ─── Phase 2 : Template ──────────────────────────────────────────────────────

section "2. CREATION D'UN TEMPLATE (TypeObjet)"

test_header "Créer un template Véhicule" "POST /v1/plateforme/templates"
do_post_jwt "${V1}/plateforme/templates" "{
  \"nom\": \"Véhicule\",
  \"description\": \"Template flotte camions\",
  \"typesParametres\": [
    { \"nom\": \"Position\",         \"type\": \"GEOSPATIAL\",  \"obligatoire\": true },
    { \"nom\": \"Niveau carburant\",  \"type\": \"NUMERIQUE\",   \"obligatoire\": true, \"unite\": \"%\" },
    { \"nom\": \"Etat moteur\",       \"type\": \"CHAINE\",      \"obligatoire\": false }
  ]
}" "$JWT"
assert_http_code "$RESP_CODE" "201" || true
TEMPLATE_ID=$(echo "$RESP_BODY" | jq -r ".id")
assert_json_not_null "$RESP_BODY" "id" || true
assert_json_field "$RESP_BODY" "nom" "Véhicule" || true
echo -e "  ${DIM}TEMPLATE_ID = ${TEMPLATE_ID}${NC}"

if [ -z "$TEMPLATE_ID" ] || [ "$TEMPLATE_ID" = "null" ]; then
    echo -e "${YELLOW}⚠️  Template non créé, les tests suivants seront partiels.${NC}"
    TEMPLATE_ID="00000000-0000-0000-0000-000000000000"
fi

# ─── Phase 3 : Clé API Plateforme ────────────────────────────────────────────

section "3. GENERATION DE LA CLE API PLATEFORME (gf_org_...)"

test_header "Générer une clé API plateforme" "POST /v1/plateforme/cles-api"
do_post_jwt "${V1}/plateforme/cles-api" "{\"nom\": \"E2E B2B Integration Key\"}" "$JWT"
assert_http_code "$RESP_CODE" "201" || true
assert_json_not_null "$RESP_BODY" "cleComplete" || true
PLATFORM_API_KEY=$(echo "$RESP_BODY" | jq -r ".cleComplete")
echo -e "  ${DIM}Clé API = ${PLATFORM_API_KEY}${NC}"

if [ -z "$PLATFORM_API_KEY" ] || [ "$PLATFORM_API_KEY" = "null" ]; then
    echo -e "${RED}❌ Clé API non obtenue. Arrêt du test.${NC}"
    exit 1
fi

# ─── Phase 4 : Authentification par Clé API ──────────────────────────────────

section "4. AUTHENTIFICATION PAR CLE API (sans JWT)"

test_header "Refus sans auth" "POST /v1/instances sans token"
do_post_no_auth "${V1}/instances" "{\"typeObjetId\": \"${TEMPLATE_ID}\", \"nom\": \"Test\"}"
assert_http_code "$RESP_CODE" "401" || true

test_header "Refus avec clé API invalide" "Authorization: Bearer gf_org_invalide"
do_post_apikey "${V1}/instances" "{\"typeObjetId\": \"${TEMPLATE_ID}\", \"nom\": \"Test\"}" "gf_org_invalidkey00000"
assert_http_code "$RESP_CODE" "401" || true

test_header "Accès /v1/plateforme avec clé API" "GET /v1/plateforme (auth par clé API)"
RESP_CODE2=$(curl -s -o /dev/null -w "%{http_code}" -X GET "${V1}/plateforme" \
    -H "Authorization: Bearer ${PLATFORM_API_KEY}" 2>/dev/null)
# DEVELOPER role peut accéder à /v1/plateforme
if [ "$RESP_CODE2" = "200" ] || [ "$RESP_CODE2" = "403" ]; then
    pass "Clé API reconnue par le filtre (HTTP ${RESP_CODE2})"
else
    fail "Clé API non reconnue (HTTP ${RESP_CODE2})"
fi

# ─── Phase 5 : Instanciation B2B ─────────────────────────────────────────────

section "5. INSTANCIATION B2B — POST /v1/instances"

test_header "Instancier un objet avec paramètre géospatial" "POST /v1/instances (clé API)"
do_post_apikey "${V1}/instances" "{
  \"typeObjetId\": \"${TEMPLATE_ID}\",
  \"nom\": \"Camion 03\",
  \"identifiantUtilisateur\": \"usr_789456\",
  \"parametres\": [
    {
      \"nom\": \"Position\",
      \"type\": \"GEOSPATIAL\",
      \"typeParametreId\": null,
      \"configuration\": {
        \"zonesPolygone\": [
          {
            \"polygone\": {
              \"type\": \"Polygon\",
              \"coordinates\": [[[11.50, 3.85], [11.52, 3.85], [11.52, 3.87], [11.50, 3.87], [11.50, 3.85]]]
            },
            \"regles\": [{ \"type\": \"SORTIE\" }]
          }
        ]
      }
    }
  ]
}" "$PLATFORM_API_KEY"

echo -e "  ${DIM}Réponse (${RESP_CODE}) : ${RESP_BODY}${NC}"
assert_http_code "$RESP_CODE" "201" || true
assert_json_not_null "$RESP_BODY" "objetId" || true
assert_json_not_null "$RESP_BODY" "dispositif.cleAPI" || true
assert_json_not_null "$RESP_BODY" "dispositif.lienEnvoi" || true
assert_json_not_null "$RESP_BODY" "configurationMobile" || true
assert_json_field "$RESP_BODY" "configurationMobile.schema" "geofence-mobile-config" || true
assert_json_field "$RESP_BODY" "configurationMobile.v" "1" || true
assert_json_not_null "$RESP_BODY" "configurationMobile.lienEnvoi" || true
assert_json_not_null "$RESP_BODY" "configurationMobile.capteursCatalogue" || true
OBJET_ID=$(echo "$RESP_BODY" | jq -r ".objetId")
DEVICE_API_KEY=$(echo "$RESP_BODY" | jq -r ".dispositif.cleAPI")
LIEN_ENVOI=$(echo "$RESP_BODY" | jq -r ".dispositif.lienEnvoi")
echo -e "  ${DIM}OBJET_ID     = ${OBJET_ID}${NC}"
echo -e "  ${DIM}DEVICE_KEY   = ${DEVICE_API_KEY}${NC}"
echo -e "  ${DIM}LIEN_ENVOI   = ${LIEN_ENVOI}${NC}"

test_header "Instancier un objet avec paramètre numérique" "POST /v1/instances (clé API)"
do_post_apikey "${V1}/instances" "{
  \"typeObjetId\": \"${TEMPLATE_ID}\",
  \"nom\": \"Camion 04\",
  \"identifiantUtilisateur\": \"usr_112233\",
  \"parametres\": [
    {
      \"nom\": \"Niveau carburant\",
      \"type\": \"NUMERIQUE\",
      \"typeParametreId\": null,
      \"regles\": [
        { \"type\": \"SEUIL_SIMPLE\", \"direction\": \"min\", \"valeur\": 20 }
      ]
    }
  ]
}" "$PLATFORM_API_KEY"
echo -e "  ${DIM}Réponse (${RESP_CODE}) : ${RESP_BODY}${NC}"
assert_http_code "$RESP_CODE" "201" || true
assert_json_not_null "$RESP_BODY" "objetId" || true
OBJET_ID_2=$(echo "$RESP_BODY" | jq -r ".objetId")

test_header "Instancier un objet avec paramètre chaîne" "POST /v1/instances (clé API)"
do_post_apikey "${V1}/instances" "{
  \"typeObjetId\": \"${TEMPLATE_ID}\",
  \"nom\": \"Camion 05\",
  \"identifiantUtilisateur\": \"usr_445566\",
  \"parametres\": [
    {
      \"nom\": \"Etat moteur\",
      \"type\": \"CHAINE\",
      \"typeParametreId\": null,
      \"configuration\": {
        \"valeursAutorisees\": [\"EN_MARCHE\", \"EN_PANNE\", \"ARRETE\"],
        \"valeursDeclenchantes\": [\"EN_PANNE\"]
      }
    }
  ]
}" "$PLATFORM_API_KEY"
echo -e "  ${DIM}Réponse (${RESP_CODE}) : ${RESP_BODY}${NC}"
assert_http_code "$RESP_CODE" "201" || true
assert_json_not_null "$RESP_BODY" "objetId" || true

# ─── Phase 6 : Envoi de mesure via le dispositif ─────────────────────────────

section "6. ENVOI DE MESURE VIA LE DISPOSITIF INSTANCIE"

if [ -n "$OBJET_ID" ] && [ "$OBJET_ID" != "null" ] && [ -n "$DEVICE_API_KEY" ] && [ "$DEVICE_API_KEY" != "null" ]; then

    test_header "Envoi de mesure valide" "POST /v1/mesures/${OBJET_ID}"
    do_post_mesure "${V1}/mesures/${OBJET_ID}?apiKey=${DEVICE_API_KEY}" "{
      \"valeur\": \"{\\\"lat\\\": 3.86, \\\"lng\\\": 11.51}\",
      \"parametreNom\": \"Position\"
    }"
    assert_http_code "$RESP_CODE" "200" || true

    test_header "Envoi de mesure hors-zone (devrait déclencher alerte)" "POST /v1/mesures/${OBJET_ID}"
    do_post_mesure "${V1}/mesures/${OBJET_ID}?apiKey=${DEVICE_API_KEY}" "{
      \"valeur\": \"{\\\"lat\\\": 3.91, \\\"lng\\\": 11.55}\",
      \"parametreNom\": \"Position\"
    }"
    assert_http_code "$RESP_CODE" "200" || true
    echo -e "  ${DIM}(Si le webhook est configuré, un payload B2B sera envoyé)${NC}"

else
    echo -e "  ${YELLOW}⚠️  Pas d'objet ou de clé dispositif à tester (instanciation a échoué).${NC}"
fi

# ─── Phase 7 : Non-régression JWT particulier ────────────────────────────────

section "7. NON-REGRESSION — JWT Particulier"

PART_EMAIL="part_e2e_${SUFFIX}@test.com"

test_header "Inscription compte particulier" "POST /api/users/register"
do_post_no_auth "${API_USERS}/register" "{
  \"first_name\": \"Jean\",
  \"last_name\": \"Particulier\",
  \"email\": \"${PART_EMAIL}\",
  \"username\": \"part_e2e_${SUFFIX}\",
  \"password\": \"${PASSWORD}\",
  \"role\": \"INDIVIDUAL\"
}"
assert_http_code "$RESP_CODE" "200" || true

test_header "Login particulier" "POST /v1/auth/login"
do_post_no_auth "${V1}/auth/login" "{
  \"email\": \"${PART_EMAIL}\",
  \"motDePasse\": \"${PASSWORD}\",
  \"seRappelerDeMoi\": false
}"
assert_http_code "$RESP_CODE" "200" || true
PART_JWT=$(echo "$RESP_BODY" | jq -r ".token")

if [ -n "$PART_JWT" ] && [ "$PART_JWT" != "null" ]; then
    test_header "Accès /v1/objets (particulier avec JWT)" "GET /v1/objets"
    do_get_jwt "${V1}/objets" "$PART_JWT"
    assert_http_code "$RESP_CODE" "200" || true
    OBJETS_TYPE=$(echo "$RESP_BODY" | jq -r 'type' 2>/dev/null || echo "null")
    if [ "$OBJETS_TYPE" = "object" ] || [ "$OBJETS_TYPE" = "array" ]; then pass "Réponse JSON valide"
    else fail "Réponse attendue: object/array (obtenu ${OBJETS_TYPE})"; fi

    test_header "Refus clé API pour accès particulier" "JWT particulier vs clé API plateforme"
    # Un particulier ne peut pas créer d'instance (endpoint réservé DEVELOPER)
    do_post_jwt "${V1}/instances" "{\"typeObjetId\": \"${TEMPLATE_ID}\", \"nom\": \"Test\"}" "$PART_JWT"
    assert_http_code "$RESP_CODE" "403" || true
else
    echo -e "  ${YELLOW}⚠️  Impossible d'obtenir un JWT particulier.${NC}"
fi

# ─── Résumé ──────────────────────────────────────────────────────────────────

echo ""
echo -e "${WHITE}════════════════════════════════════════${NC}"
echo -e "${WHITE}  RÉSUMÉ DES TESTS B2B${NC}"
echo -e "${WHITE}════════════════════════════════════════${NC}"
echo ""
echo -e "  Total   : ${TOTAL}"
echo -e "  ${GREEN}Passés${NC}  : ${PASSED}"
echo -e "  ${RED}Échoués${NC} : ${FAILED}"
echo ""

if [ "$FAILED" -gt 0 ]; then
    echo -e "${RED}❌ ${FAILED} test(s) en échec.${NC}"
    exit 1
else
    echo -e "${GREEN}✅ Tous les tests B2B sont passés !${NC}"
    exit 0
fi
