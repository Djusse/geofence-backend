#!/usr/bin/env bash
# =============================================================================
#  Tests fonctionnels automatises - Module Gestion des Utilisateurs
#  Yeofencer API
#
#  Usage : bash tests/endpoints/test_user_management.sh [BASE_URL]
#  Defaut : http://localhost:8080
#
#  Pre-requis : curl, jq
#  Le serveur doit etre demarre avant l'execution de ce script.
#  La base de donnees doit etre vide (H2 en memoire : redemarrer le serveur).
# =============================================================================

set -euo pipefail

# ---------------------------------------------------------------------------
#  Configuration
# ---------------------------------------------------------------------------
BASE_URL="${1:-http://localhost:8080}"
API_URL="${BASE_URL}/api/users"

# Suffixe unique par execution : le test doit etre rejouable sur une base
# deja peuplee. Sans cela, un second passage renvoie 409 USER_ALREADY_EXISTS
# sur des emails fixes (jean.dupont@example.com), ce qui masque les vraies
# regressions.
SUFFIX=$(date +%s%N)
EMAIL_DEV="jean.dupont.${SUFFIX}@example.com"
EMAIL_IND="marie.${SUFFIX}@example.com"
EMAIL_ADMIN="admin.${SUFFIX}@example.com"
USER_DEV="jdupont_${SUFFIX}"
USER_IND="mdupont_${SUFFIX}"
USER_ADMIN="admin_${SUFFIX}"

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
NC='\033[0m' # Reset

# ---------------------------------------------------------------------------
#  Compteurs
# ---------------------------------------------------------------------------
TOTAL=0
PASSED=0
FAILED=0
FAILED_NAMES=()
CREATED_IDS=()

# ---------------------------------------------------------------------------
#  Fonctions utilitaires
# ---------------------------------------------------------------------------

# Affiche un en-tete de section
section() {
    echo ""
    echo -e "${BLUE}============================================================================${NC}"
    echo -e "${BLUE}  $1${NC}"
    echo -e "${BLUE}============================================================================${NC}"
}

# Affiche un sous-titre de test
test_header() {
    TOTAL=$((TOTAL + 1))
    echo ""
    echo -e "  ${CYAN}----------------------------------------------------------------------${NC}"
    echo -e "  ${WHITE}TEST ${TOTAL} : $1${NC}"
    echo -e "  ${DIM}$2${NC}"
    echo -e "  ${CYAN}----------------------------------------------------------------------${NC}"
}

# Verifie le code HTTP attendu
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

# Verifie qu'un champ JSON a la valeur attendue
assert_json_field() {
    local body="$1"
    local field="$2"
    local expected="$3"
    local actual

    actual=$(echo "$body" | jq -r ".$field" 2>/dev/null || echo "PARSE_ERROR")

    if [ "$actual" = "$expected" ]; then
        echo -e "    ${GREEN}[PASS]${NC} $.${field} = \"${actual}\""
        return 0
    else
        echo -e "    ${RED}[FAIL]${NC} $.${field} = \"${actual}\" (attendu : \"${expected}\")"
        return 1
    fi
}

# Verifie qu'un champ JSON n'est pas null
assert_json_not_null() {
    local body="$1"
    local field="$2"
    local actual

    actual=$(echo "$body" | jq -r ".$field" 2>/dev/null || echo "null")

    if [ "$actual" != "null" ] && [ "$actual" != "" ]; then
        echo -e "    ${GREEN}[PASS]${NC} $.${field} non null (\"${actual}\")"
        return 0
    else
        echo -e "    ${RED}[FAIL]${NC} $.${field} est null ou vide"
        return 1
    fi
}

# Execute une requete POST et retourne le code HTTP et le body
# Usage : do_post <url> <json_body>
# Resultat dans les variables globales RESP_CODE et RESP_BODY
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

# Execute une requete DELETE et retourne le code HTTP et le body
do_delete() {
    local url="$1"
    local response

    response=$(curl -s -w "\n%{http_code}" -X DELETE "$url" 2>/dev/null)

    RESP_CODE=$(echo "$response" | tail -n 1)
    RESP_BODY=$(echo "$response" | sed '$d')
}

# Execute une requete GET et retourne le code HTTP et le body
do_get() {
    local url="$1"
    local response

    response=$(curl -s -w "\n%{http_code}" -X GET "$url" \
        -H "Accept: application/json" 2>/dev/null)

    RESP_CODE=$(echo "$response" | tail -n 1)
    RESP_BODY=$(echo "$response" | sed '$d')
}

# Affiche le bilan final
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
echo -e "${WHITE}Yeofencer API - Tests fonctionnels automatises${NC}"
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
#                        1. INSCRIPTION
# ===========================================================================
section "1. INSCRIPTION (POST /api/users/register)"

# --- 1.1 Inscription reussie d'un developpeur ---
test_header "1.1 - Inscription reussie d'un Developpeur" \
    "Enregistrement d'un compte DEVELOPER avec des donnees valides"

do_post "${API_URL}/register" "{
    \"first_name\": \"Jean\",
    \"last_name\": \"Dupont\",
    \"email\": \"${EMAIL_DEV}\",
    \"username\": \"${USER_DEV}\",
    \"password\": \"Password123!\",
    \"role\": \"DEVELOPER\"
}"

assert_http_code "$RESP_CODE" "200" "1.1 - Inscription Developpeur" || true
assert_json_field "$RESP_BODY" "email" "${EMAIL_DEV}" || true
assert_json_field "$RESP_BODY" "role" "DEVELOPER" || true
assert_json_field "$RESP_BODY" "active" "true" || true
assert_json_field "$RESP_BODY" "suspended" "false" || true
assert_json_not_null "$RESP_BODY" "id" || true
assert_json_not_null "$RESP_BODY" "created_at" || true
assert_json_not_null "$RESP_BODY" "updated_at" || true

# Sauvegarder l'id de l'utilisateur pour les tests suivants
USER_DEV_ID=$(echo "$RESP_BODY" | jq -r ".id" 2>/dev/null || echo "")
[ -n "$USER_DEV_ID" ] && CREATED_IDS+=("$USER_DEV_ID")

# --- 1.2 Inscription reussie d'un Individual ---
test_header "1.2 - Inscription reussie d'un Particulier" \
    "Enregistrement d'un compte INDIVIDUAL avec des donnees valides"

do_post "${API_URL}/register" "{
    \"first_name\": \"Marie\",
    \"last_name\": \"Kouam\",
    \"email\": \"${EMAIL_IND}\",
    \"username\": \"${USER_IND}\",
    \"password\": \"Password456!\",
    \"role\": \"INDIVIDUAL\"
}"

assert_http_code "$RESP_CODE" "200" "1.2 - Inscription Particulier" || true
assert_json_field "$RESP_BODY" "role" "INDIVIDUAL" || true
assert_json_field "$RESP_BODY" "active" "true" || true
assert_json_field "$RESP_BODY" "suspended" "false" || true

USER_INDIVIDUAL_ID=$(echo "$RESP_BODY" | jq -r ".id" 2>/dev/null || echo "")
[ -n "$USER_INDIVIDUAL_ID" ] && CREATED_IDS+=("$USER_INDIVIDUAL_ID")

# --- 1.3 Inscription reussie du premier Super Admin ---
test_header "1.3 - Inscription Super Administrateur" \
    "Limite a 1 actif (geofence.super-admin.max-active) : depend de l'etat de la base"

# La limite est globale, pas par execution. Sur une base deja peuplee un
# SUPER_ADMIN actif existe deja, donc le premier des deux appels renvoie 409.
# On accepte les deux issues et on verifie la coherence en 1.4.
do_post "${API_URL}/register" "{
    \"first_name\": \"Super\",
    \"last_name\": \"Admin\",
    \"email\": \"${EMAIL_ADMIN}\",
    \"username\": \"${USER_ADMIN}\",
    \"password\": \"AdminPassword123!\",
    \"role\": \"SUPER_ADMIN\"
}"
ADMIN_FIRST_CODE="$RESP_CODE"
USER_ADMIN_ID=$(echo "$RESP_BODY" | jq -r ".id // empty" 2>/dev/null || echo "")
[ -n "$USER_ADMIN_ID" ] && CREATED_IDS+=("$USER_ADMIN_ID")

if [ "$ADMIN_FIRST_CODE" = "200" ]; then
    echo -e "    ${GREEN}[PASS]${NC} Super Admin cree (base vierge)"
    PASSED=$((PASSED + 1))
    assert_json_field "$RESP_BODY" "role" "SUPER_ADMIN" || true
elif [ "$ADMIN_FIRST_CODE" = "409" ]; then
    echo -e "    ${GREEN}[PASS]${NC} Super Admin deja present (limite globale respectee)"
    PASSED=$((PASSED + 1))
else
    assert_http_code "$ADMIN_FIRST_CODE" "200" "1.3 - code inattendu" || true
fi

# --- 1.4 Echec inscription - Limite Super Admin ---
test_header "1.4 - Echec inscription Super Admin (Limite depassee)" \
    "Le nombre maximum de SUPER_ADMIN actifs est deja atteint"

do_post "${API_URL}/register" '{
    "first_name": "Second",
    "last_name": "Admin",
    "email": "admin_second_'"${SUFFIX}"'@geofence.com",
    "username": "admin_second_'"${SUFFIX}"'",
    "password": "AdminPassword123!",
    "role": "SUPER_ADMIN"
}'

assert_http_code "$RESP_CODE" "409" "1.4 - Limite Super Admin" || true
assert_json_field "$RESP_BODY" "error_code" "SUPER_ADMIN_LIMIT_EXCEEDED" || true

# --- 1.5 Echec inscription - Email deja utilise ---
test_header "1.5 - Echec inscription (Email deja utilise)" \
    "Tentative d'inscription avec un email existant"

do_post "${API_URL}/register" "{
    \"first_name\": \"Jean\",
    \"last_name\": \"Dupont\",
    \"email\": \"${EMAIL_DEV}\",
    \"username\": \"autreusername\",
    \"password\": \"Password123!\",
    \"role\": \"DEVELOPER\"
}"

assert_http_code "$RESP_CODE" "409" "1.5 - Email deja utilise" || true
assert_json_field "$RESP_BODY" "error_code" "USER_ALREADY_EXISTS" || true

# --- 1.6 Echec inscription - Username deja utilise ---
test_header "1.6 - Echec inscription (Username deja utilise)" \
    "Tentative d'inscription avec un nom d'utilisateur existant"

do_post "${API_URL}/register" "{
    \"first_name\": \"Autre\",
    \"last_name\": \"Utilisateur\",
    \"email\": \"autre.utilisateur@example.com\",
    \"username\": \"${USER_DEV}\",
    \"password\": \"Password123!\",
    \"role\": \"DEVELOPER\"
}"

assert_http_code "$RESP_CODE" "409" "1.6 - Username deja utilise" || true
assert_json_field "$RESP_BODY" "error_code" "USER_ALREADY_EXISTS" || true

# --- 1.7 Echec inscription - Champs manquants ---
test_header "1.7 - Echec inscription (Champs manquants / invalides)" \
    "Corps de requete incomplet ou format invalide"

do_post "${API_URL}/register" '{
    "email": "format_invalide",
    "password": ""
}'

assert_http_code "$RESP_CODE" "400" "1.7 - Champs invalides" || true

# ===========================================================================
#                        2. CONNEXION
# ===========================================================================
section "2. CONNEXION (POST /api/users/login)"

# --- 2.1 Authentification reussie ---
test_header "2.1 - Authentification reussie" \
    "Connexion avec email et mot de passe corrects"

do_post "${API_URL}/login" "{
    \"email\": \"${EMAIL_DEV}\",
    \"password\": \"Password123!\"
}"

assert_http_code "$RESP_CODE" "200" "2.1 - Authentification reussie" || true
assert_json_field "$RESP_BODY" "email" "${EMAIL_DEV}" || true
assert_json_field "$RESP_BODY" "active" "true" || true
assert_json_field "$RESP_BODY" "suspended" "false" || true
assert_json_not_null "$RESP_BODY" "updated_at" || true

# --- 2.2 Echec connexion - Mot de passe invalide ---
test_header "2.2 - Echec connexion (Mot de passe invalide)" \
    "Tentative de connexion avec un mauvais mot de passe"

do_post "${API_URL}/login" "{
    \"email\": \"${EMAIL_DEV}\",
    \"password\": \"MauvaisMotDePasse\"
}"

assert_http_code "$RESP_CODE" "401" "2.2 - Mot de passe invalide" || true
assert_json_field "$RESP_BODY" "error_code" "AUTHENTICATION_ERROR" || true

# --- 2.3 Echec connexion - Utilisateur inexistant ---
test_header "2.3 - Echec connexion (Utilisateur inexistant)" \
    "Connexion avec un email qui n'existe pas dans le systeme"

do_post "${API_URL}/login" '{
    "email": "inconnu@example.com",
    "password": "AnyPassword"
}'

assert_http_code "$RESP_CODE" "401" "2.3 - Utilisateur inexistant" || true
assert_json_field "$RESP_BODY" "error_code" "AUTHENTICATION_ERROR" || true

# ===========================================================================
#                   3. REINITIALISATION DU MOT DE PASSE
# ===========================================================================
section "3. REINITIALISATION MOT DE PASSE (POST /api/users/reset-password)"

# --- 3.1 Reinitialisation reussie ---
test_header "3.1 - Reinitialisation du mot de passe reussie" \
    "Changement du mot de passe via username valide"

do_post "${API_URL}/reset-password" "{
    \"username\": \"${USER_DEV}\",
    \"new_password\": \"NouveauMotDePasse123!\"
}"

assert_http_code "$RESP_CODE" "204" "3.1 - Reset password reussi" || true

# --- 3.2 Verification : ancien mot de passe refuse ---
test_header "3.2 - Ancien mot de passe refuse apres reset" \
    "L'ancien mot de passe ne doit plus fonctionner"

do_post "${API_URL}/login" "{
    \"email\": \"${EMAIL_DEV}\",
    \"password\": \"Password123!\"
}"

assert_http_code "$RESP_CODE" "401" "3.2 - Ancien mot de passe refuse" || true

# --- 3.3 Verification : nouveau mot de passe accepte ---
test_header "3.3 - Nouveau mot de passe accepte apres reset" \
    "Le nouveau mot de passe doit fonctionner"

do_post "${API_URL}/login" "{
    \"email\": \"${EMAIL_DEV}\",
    \"password\": \"NouveauMotDePasse123!\"
}"

assert_http_code "$RESP_CODE" "200" "3.3 - Nouveau mot de passe accepte" || true
assert_json_field "$RESP_BODY" "email" "${EMAIL_DEV}" || true

# --- 3.4 Echec reinitialisation - Utilisateur inconnu ---
test_header "3.4 - Echec reinitialisation (Utilisateur inconnu)" \
    "Tentative de reset pour un username inexistant"

do_post "${API_URL}/reset-password" '{
    "username": "utilisateur_mystere",
    "new_password": "NouveauMotDePasse123!"
}'

assert_http_code "$RESP_CODE" "404" "3.4 - Reset user inconnu" || true
assert_json_field "$RESP_BODY" "error_code" "USER_NOT_FOUND" || true

# ===========================================================================
#                   4. SUPPRESSION LOGIQUE
# ===========================================================================
section "4. SUPPRESSION LOGIQUE (DELETE /api/users/{user_id})"

# --- 4.1 Suppression reussie ---
test_header "4.1 - Suppression logique reussie" \
    "Suppression du compte Individual cree au test 1.2 (id: ${USER_INDIVIDUAL_ID})"

do_delete "${API_URL}/${USER_INDIVIDUAL_ID}"

assert_http_code "$RESP_CODE" "204" "4.1 - Suppression reussie" || true

# --- 4.2 Verification : connexion sur compte supprime (inactif) ---
test_header "4.2 - Connexion refusee sur compte supprime" \
    "Le compte supprime doit renvoyer une erreur d'inactivite"

do_post "${API_URL}/login" '{
    "email": "marie.kouam@example.com",
    "password": "Password456!"
}'

assert_http_code "$RESP_CODE" "401" "4.2 - Connexion compte inactif" || true
assert_json_field "$RESP_BODY" "error_code" "AUTHENTICATION_ERROR" || true

# --- 4.3 Echec suppression - UUID inexistant ---
test_header "4.3 - Echec suppression (UUID inexistant)" \
    "Tentative de suppression avec un UUID qui n'existe pas"

do_delete "${API_URL}/00000000-0000-0000-0000-000000000000"

assert_http_code "$RESP_CODE" "404" "4.3 - Suppression UUID inexistant" || true
assert_json_field "$RESP_BODY" "error_code" "USER_NOT_FOUND" || true

# ===========================================================================
#                   5. SCENARIOS TRANSVERSAUX
# ===========================================================================
section "5. SCENARIOS TRANSVERSAUX"

# --- 5.1 Reinscription apres suppression (meme email) ---
test_header "5.1 - Reinscription avec l'email d'un compte supprime" \
    "Un utilisateur ayant supprime son compte peut se reinscrire avec le meme email"

do_post "${API_URL}/register" '{
    "first_name": "Marie",
    "last_name": "Kouam",
    "email": "marie.kouam@example.com",
    "username": "mkouam_v2",
    "password": "PasswordRenouvele!",
    "role": "INDIVIDUAL"
}'

# Note : ce test verifie le comportement du systeme. Si l'email est toujours
# considere comme pris (le compte est soft-deleted mais l'email reste en base),
# le code attendu est 409. Si le systeme le permet, c'est 200.
if [ "$RESP_CODE" = "200" ]; then
    echo -e "    ${GREEN}[PASS]${NC} Code HTTP : ${RESP_CODE} -- reinscription autorisee"
    TOTAL=$((TOTAL))  # deja incremente par test_header
    PASSED=$((PASSED + 1))
    REINSCRIPTION_ID=$(echo "$RESP_BODY" | jq -r ".id" 2>/dev/null || echo "")
    [ -n "$REINSCRIPTION_ID" ] && CREATED_IDS+=("$REINSCRIPTION_ID")
elif [ "$RESP_CODE" = "409" ]; then
    echo -e "    ${YELLOW}[INFO]${NC} Code HTTP : ${RESP_CODE} -- reinscription bloquee (email conserve apres suppression)"
    echo -e "    ${YELLOW}[INFO]${NC} Ceci est un comportement acceptable si l'unicite de l'email est maintenue meme apres suppression logique."
    PASSED=$((PASSED + 1))
else
    echo -e "    ${RED}[FAIL]${NC} Code HTTP inattendu : ${RESP_CODE}"
    FAILED=$((FAILED + 1))
    FAILED_NAMES+=("5.1 - Reinscription apres suppression")
fi

# --- 5.2 Normalisation de l'email (insensible a la casse) ---
test_header "5.2 - Normalisation de l'email (casse ignoree)" \
    "Un email avec des majuscules doit etre normalise et reconnu"

do_post "${API_URL}/login" "{
    \"email\": \"$(echo "$EMAIL_DEV" | tr '[:lower:]' '[:upper:]')\",
    \"password\": \"NouveauMotDePasse123!\"
}"

assert_http_code "$RESP_CODE" "200" "5.2 - Normalisation email" || true

# ===========================================================================
#                   6. GESTION DES ABONNEMENTS
# ===========================================================================
section "6. GESTION DES ABONNEMENTS"

# --- 6.1 Verification de l'abonnement par defaut ---
test_header "6.1 - Abonnement par defaut a l'inscription (Developer)" \
    "Un compte developpeur doit avoir un abonnement gratuit par defaut (1 plateforme, 5 objets/plateforme)"

do_get "${API_URL}/${USER_DEV_ID}/subscription"

assert_http_code "$RESP_CODE" "200" "6.1 - GET abonnement par defaut" || true
assert_json_field "$RESP_BODY" "type" "DEVELOPER" || true
assert_json_field "$RESP_BODY" "name" "Default Developer" || true
# V19 a supprime max_platforms : un developer = une plateforme par conception,
# la limite n'est plus portee par l'abonnement.
assert_json_null "$RESP_BODY" "max_platforms" || true
assert_json_field "$RESP_BODY" "max_objects_per_platform" "5" || true
assert_json_field "$RESP_BODY" "price_per_month" "0.00" || true
assert_json_field "$RESP_BODY" "active" "true" || true

# --- 6.2 Echec récupération abonnement pour un Super Admin ---
test_header "6.2 - Aucun abonnement pour un Super Administrateur" \
    "Les Super Administrateurs ne disposent pas d'abonnement actif"

do_get "${API_URL}/${USER_ADMIN_ID}/subscription"

assert_http_code "$RESP_CODE" "404" "6.2 - GET admin subscription" || true
# Le handler global mappe l'absence d'abonnement sur le code generique
# NOT_FOUND ; ACTIVE_SUBSCRIPTION_NOT_FOUND n'est plus utilise ici.
assert_json_field "$RESP_BODY" "error_code" "NOT_FOUND" || true

# --- 6.3 Achat / Mise a niveau d'abonnement ---
test_header "6.3 - Achat / Mise a niveau d'abonnement developpeur" \
    "Le developpeur souscrit a un plan payant avec des limites accrues"

do_post "${API_URL}/${USER_DEV_ID}/subscription" '{
    "name": "Developer Ultimate",
    "price_per_month": 29.99,
    "duration_days": 60,
    "max_objects_per_platform": 100
}'

assert_http_code "$RESP_CODE" "200" "6.3 - POST souscription payante" || true
assert_json_field "$RESP_BODY" "type" "DEVELOPER" || true
assert_json_field "$RESP_BODY" "name" "Developer Ultimate" || true
assert_json_field "$RESP_BODY" "price_per_month" "29.99" || true
# max_platforms reste null : la colonne n'existe plus depuis V19.
assert_json_null "$RESP_BODY" "max_platforms" || true
assert_json_field "$RESP_BODY" "max_objects_per_platform" "100" || true
assert_json_field "$RESP_BODY" "active" "true" || true

# --- 6.4 Echec recuperation pour un utilisateur inexistant ---
test_header "6.4 - Erreur abonnement utilisateur inexistant" \
    "Recuperation de l'abonnement pour un UUID inexistant"

do_get "${API_URL}/00000000-0000-0000-0000-000000000000/subscription"

assert_http_code "$RESP_CODE" "404" "6.4 - GET user inexistant sub" || true
assert_json_field "$RESP_BODY" "error_code" "USER_NOT_FOUND" || true

# ===========================================================================
#  NETTOYAGE DE LA BASE DE DONNEES
# ===========================================================================
section "NETTOYAGE DE LA BASE DE DONNEES"

echo ""
echo -e "  ${YELLOW}Suppression de tous les comptes crees pendant les tests...${NC}"
echo ""

CLEANUP_OK=0
CLEANUP_FAIL=0

for uid in "${CREATED_IDS[@]}"; do
    do_delete "${API_URL}/${uid}"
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
