#!/usr/bin/env bash
# Lance tous les tests fonctionnels HTTP (serveur requis sur :8080 par defaut).
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BASE_URL="${1:-http://localhost:8080}"

echo "URL de base : ${BASE_URL}"
HEALTH=$(curl -s -o /dev/null -w "%{http_code}" "${BASE_URL}/api/health" 2>/dev/null || echo "000")
if [ "$HEALTH" = "000" ]; then
    echo "ERREUR : demarrez l'API avant (ex. ./mvnw spring-boot:run)"
    exit 1
fi

FAILED=0
for script in test_user_management.sh test_platform_management.sh test_platform_object_management.sh test_parameter_rules.sh test_alert_generation.sh test_object_images.sh test_v1_device_ingestion_e2e.sh test_v1_plateforme_e2e.sh test_v1_utilisateur_e2e.sh test_v1_superadmin_e2e.sh; do
    echo ""
    echo ">>> ${script}"
    if ! bash "${ROOT}/${script}" "${BASE_URL}"; then
        FAILED=$((FAILED + 1))
    fi
done

if [ "$FAILED" -gt 0 ]; then
    echo ""
    echo "${FAILED} script(s) en echec."
    exit 1
fi
echo ""
echo "Tous les scripts endpoints ont reussi."
