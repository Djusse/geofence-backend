#!/usr/bin/env bash
# Attend l'API puis lance le scenario E2E ingestion mobile.
#
# Usage : bash tests/endpoints/run_mobile_e2e.sh [BASE_URL]

set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BASE_URL="${1:-http://localhost:8080}"

bash "${ROOT}/wait_for_api.sh" "$BASE_URL"
bash "${ROOT}/test_v1_device_ingestion_e2e.sh" "$BASE_URL"
