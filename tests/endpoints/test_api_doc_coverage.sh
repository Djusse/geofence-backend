#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Vérifie que CHAQUE endpoint publié sur /documentation-api existe réellement
# dans le backend. Objectif : détecter la dérive entre la doc marketing et
# l'implémentation (route renommée, supprimée, jamais livrée).
#
# Un endpoint est considéré valide s'il répond autre chose que 404/405 :
# un 401 sur une route protégée prouve que la route existe.
#
# Usage :
#   bash tests/endpoints/test_api_doc_coverage.sh [base_url]
#   BASE_URL par défaut : http://localhost:8080
# ---------------------------------------------------------------------------
set -uo pipefail

BASE_URL="${1:-http://localhost:8080}"
BASE_URL="${BASE_URL%/}"
FAKE_UUID="00000000-0000-0000-0000-000000000001"
FAKE_JWT="eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ0ZXN0In0.invalid-signature"

OK=0
FAILED=0
FAILED_LIST=()

# check METHOD PATH AUTH
check() {
    local method="$1" path="$2" auth="${3:-none}"
    local url="${BASE_URL}${path}"
    local code
    local args=(-s -o /dev/null -w '%{http_code}' -X "$method" --max-time 10)

    case "$auth" in
        jwt)          args+=(-H "Authorization: Bearer $FAKE_JWT") ;;
        apikey)       args+=(-H "X-Api-Key: dev_invalid") ;;
        platformkey)  args+=(-H "Authorization: Bearer gf_org_invalid") ;;
    esac
    if [[ "$method" =~ ^(POST|PUT|PATCH)$ ]]; then
        args+=(-H "Content-Type: application/json" -d '{}')
    fi

    code="$(curl "${args[@]}" "$url" 2>/dev/null || echo 000)"

    if [[ "$code" == "404" || "$code" == "405" ]]; then
        FAILED=$((FAILED + 1))
        FAILED_LIST+=("${method} ${path} -> ${code}")
        printf '  [ABSENT] %-6s %-60s %s\n' "$method" "$path" "$code"
    elif [[ "$code" == "000" ]]; then
        FAILED=$((FAILED + 1))
        FAILED_LIST+=("${method} ${path} -> réseau")
        printf '  [RESEAU] %-6s %-60s\n' "$method" "$path"
    elif [[ "$code" -ge 500 ]]; then
        FAILED=$((FAILED + 1))
        FAILED_LIST+=("${method} ${path} -> ${code}")
        printf '  [ERREUR] %-6s %-60s %s\n' "$method" "$path" "$code"
    else
        OK=$((OK + 1))
        printf '  [OK    ] %-6s %-60s %s\n' "$method" "$path" "$code"
    fi
}

echo "Base URL : $BASE_URL"
echo

# --- Authentification ---
check POST   "/v1/auth/register" none
check POST   "/v1/auth/verify-email" none
check POST   "/v1/auth/resend-verification" none
check POST   "/v1/auth/login" none
check POST   "/v1/auth/mot-de-passe-oublie" none
check POST   "/v1/auth/reinitialiser-mot-de-passe" none
check GET    "/v1/auth/me" jwt
check POST   "/v1/auth/refresh" jwt
check POST   "/v1/auth/logout" jwt

# --- Abonnement ---
check GET    "/v1/plans" none
check GET    "/v1/abonnement" jwt
check GET    "/v1/abonnement/historique" jwt
check POST   "/v1/abonnement/changer-plan" jwt

# --- Objets ---
check GET    "/v1/objets" jwt
check POST   "/v1/objets" jwt
check GET    "/v1/objets/${FAKE_UUID}" jwt
check PUT    "/v1/objets/${FAKE_UUID}" jwt
check DELETE "/v1/objets/${FAKE_UUID}" jwt

# --- Paramètres ---
check GET    "/v1/objets/${FAKE_UUID}/parametres" jwt
check POST   "/v1/objets/${FAKE_UUID}/parametres" jwt
check GET    "/v1/objets/${FAKE_UUID}/parametres/${FAKE_UUID}" jwt
check PUT    "/v1/objets/${FAKE_UUID}/parametres/${FAKE_UUID}" jwt
check DELETE "/v1/objets/${FAKE_UUID}/parametres/${FAKE_UUID}" jwt

# --- Appareil ---
check GET    "/v1/objets/${FAKE_UUID}/appareil" jwt
check POST   "/v1/objets/${FAKE_UUID}/appareil/regenerer-cle" jwt

# --- Mesures ---
check POST   "/v1/mesures/${FAKE_UUID}" apikey
check POST   "/v1/mesures/${FAKE_UUID}/lot" apikey
check GET    "/v1/mesures/${FAKE_UUID}/ping" apikey
check GET    "/v1/objets/${FAKE_UUID}/mesures" jwt

# --- Géospatial ---
check GET    "/v1/objets/${FAKE_UUID}/position" jwt
check GET    "/v1/objets/${FAKE_UUID}/historique" jwt
check GET    "/v1/objets/${FAKE_UUID}/eta" jwt

# --- Alertes ---
check GET    "/v1/alertes" jwt
check GET    "/v1/alertes/${FAKE_UUID}" jwt
check PATCH  "/v1/alertes/${FAKE_UUID}" jwt
check POST   "/v1/alertes/${FAKE_UUID}/marquer-lue" jwt
check POST   "/v1/alertes/${FAKE_UUID}/marquer-non-lue" jwt
check POST   "/v1/alertes/marquer-toutes-lues" jwt
check DELETE "/v1/alertes/${FAKE_UUID}" jwt

# --- Profil ---
check PATCH  "/v1/profil" jwt
check PATCH  "/v1/profil/preferences" jwt
check POST   "/v1/profil/changer-mot-de-passe" jwt
check POST   "/v1/profil/changer-email" jwt
check GET    "/v1/profil/sessions" jwt
check POST   "/v1/profil/sessions/deconnecter-autres" jwt
check DELETE "/v1/profil" jwt

# --- Photos ---
check GET    "/v1/objets/${FAKE_UUID}/photos" jwt
check POST   "/v1/objets/${FAKE_UUID}/photos" jwt
check DELETE "/v1/objets/${FAKE_UUID}/photos/${FAKE_UUID}" jwt

# --- Export et rapports ---
check POST   "/v1/export/mesures" jwt
check POST   "/v1/rapports/generer" jwt
check GET    "/v1/rapports/planifies" jwt
check POST   "/v1/rapports/planifies" jwt
check PATCH  "/v1/rapports/planifies/${FAKE_UUID}" jwt
check DELETE "/v1/rapports/planifies/${FAKE_UUID}" jwt

# --- Instanciation B2B ---
check POST   "/v1/instances" platformkey

# --- Plateforme ---
check GET    "/v1/plateforme" jwt
check GET    "/v1/plateforme/statistiques" jwt
check GET    "/v1/plateforme/appareils-inactifs" jwt
check GET    "/v1/plateforme/templates" jwt
check POST   "/v1/plateforme/templates" jwt
check PATCH  "/v1/plateforme/templates/${FAKE_UUID}" jwt
check DELETE "/v1/plateforme/templates/${FAKE_UUID}" jwt
check GET    "/v1/plateforme/webhook" jwt
check PATCH  "/v1/plateforme/webhook" jwt
check POST   "/v1/plateforme/webhook/test" jwt
check GET    "/v1/plateforme/webhook/livraisons" jwt
check GET    "/v1/plateforme/cles-api" jwt
check POST   "/v1/plateforme/cles-api" jwt
check DELETE "/v1/plateforme/cles-api/${FAKE_UUID}" jwt

# --- Santé ---
check GET    "/api/health" none

echo
echo "======================================================"
echo "Routes valides : ${OK}/$((OK + FAILED))"

if [[ "$FAILED" -gt 0 ]]; then
    echo "Échecs :"
    printf '  - %s\n' "${FAILED_LIST[@]}"
    exit 1
fi
echo "Tous les endpoints de la documentation existent."
