#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Déclenche un déploiement sur EC2 depuis AWS CloudShell.
#
# SSM Run Command est utilisé (au lieu de `ssm start-session`) parce qu'il
# remonte la sortie standard, la sortie d'erreur ET le code d'échec.
#
# Utilisation :
#   export GEOFENCE_INSTANCE_ID=i-0123456789abcdef0
#   ./geofence-deploy.sh --backend-ref v1.4.0 --frontend-ref v1.4.0
#
# Codes de sortie : 0 succès | 1 échec du déploiement | 2 configuration
# ---------------------------------------------------------------------------
set -Eeuo pipefail

: "${GEOFENCE_INSTANCE_ID:?Definir GEOFENCE_INSTANCE_ID avant appel (export GEOFENCE_INSTANCE_ID=i-xxxxxxxx)}"
export AWS_PAGER=""

REMOTE_BIN="${GEOFENCE_REMOTE_BIN:-/opt/geofence/bin/geofence-deploy}"
POLL_SECONDS="${GEOFENCE_POLL_SECONDS:-3}"

ARGS="$*"
if [[ -n "$ARGS" ]]; then
    REMOTE_CMD="sudo -n $REMOTE_BIN $ARGS"
else
    REMOTE_CMD="sudo -n $REMOTE_BIN"
fi

echo "instance : $GEOFENCE_INSTANCE_ID"
echo "commande : $REMOTE_CMD"

PARAMS_FILE="$(mktemp)"
trap 'rm -f "$PARAMS_FILE"' EXIT
# JSON construit par python pour échapper correctement la commande distante.
python3 - "$REMOTE_CMD" > "$PARAMS_FILE" <<'PY'
import json, sys
print(json.dumps({"commands": [sys.argv[1]], "executionTimeout": ["3600"]}))
PY

CMD_ID="$(aws ssm send-command \
    --instance-ids "$GEOFENCE_INSTANCE_ID" \
    --document-name "AWS-RunShellScript" \
    --comment "geofence deploy" \
    --parameters "file://$PARAMS_FILE" \
    --query 'Command.CommandId' --output text)"

echo "command-id : $CMD_ID"

STATUS="Pending"
while :; do
    STATUS="$(aws ssm get-command-invocation --command-id "$CMD_ID" \
        --instance-id "$GEOFENCE_INSTANCE_ID" --query Status --output text 2>/dev/null || echo Pending)"
    case "$STATUS" in
        Pending|InProgress|Delayed) sleep "$POLL_SECONDS" ;;
        *) break ;;
    esac
done

echo "----- stdout -----"
aws ssm get-command-invocation --command-id "$CMD_ID" \
    --instance-id "$GEOFENCE_INSTANCE_ID" --query StandardOutputContent --output text
echo "----- stderr -----"
aws ssm get-command-invocation --command-id "$CMD_ID" \
    --instance-id "$GEOFENCE_INSTANCE_ID" --query StandardErrorContent --output text >&2
echo "statut SSM : $STATUS"

case "$STATUS" in
    Success) exit 0 ;;
    *)       exit 1 ;;
esac
