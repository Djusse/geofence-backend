#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Déclenche un déploiement sur EC2 depuis AWS CloudShell.
#
# SSM Run Command est utilisé (au lieu de `ssm start-session`) parce qu'il
# remonte la sortie standard, la sortie d'erreur ET le code d'échec.
#
# Utilisation :
#   ./geofence-deploy.sh --backend-ref v1.4.0 --frontend-ref v1.4.0
#
#   Ou avec une instance spécifique :
#   GEOFENCE_INSTANCE_ID=i-0123456789abcdef0 ./geofence-deploy.sh
#
#   Ou avec un tag personnalisé :
#   GEOFENCE_TAG_NAME=Name GEOFENCE_TAG_VALUE=MyInstance ./geofence-deploy.sh
#
# Codes de sortie : 0 succès | 1 échec du déploiement | 2 configuration
# ---------------------------------------------------------------------------
set -Eeuo pipefail

export AWS_PAGER=""
GEOFENCE_TAG_NAME="${GEOFENCE_TAG_NAME:-Name}"
GEOFENCE_TAG_VALUE="${GEOFENCE_TAG_VALUE:-geofence}"

# ---------------------------------------------------------------------------
# Détection automatique de l'instance EC2
# ---------------------------------------------------------------------------
if [[ -z "${GEOFENCE_INSTANCE_ID:-}" ]]; then
    echo "🔍 Recherche automatique de l'instance EC2 avec le tag $GEOFENCE_TAG_NAME=$GEOFENCE_TAG_VALUE..."
    
    INSTANCES=$(aws ec2 describe-instances \
        --filters "Name=tag:$GEOFENCE_TAG_NAME,Values=$GEOFENCE_TAG_VALUE" \
                  "Name=instance-state-name,Values=running" \
        --query 'Reservations[].Instances[].[InstanceId,State.Name,Tags[?Key==`Name`].Value|[0],PrivateIpAddress]' \
        --output text)
    
    if [[ -z "$INSTANCES" ]]; then
        echo "❌ Aucune instance EC2 trouvée avec le tag $GEOFENCE_TAG_NAME=$GEOFENCE_TAG_VALUE (état: running)"
        echo ""
        echo "Solutions :"
        echo "  1. Définir manuellement : export GEOFENCE_INSTANCE_ID=i-xxxxxxxxx"
        echo "  2. Utiliser un autre tag : GEOFENCE_TAG_NAME=Environment GEOFENCE_TAG_VALUE=production $0"
        echo "  3. Vérifier que l'instance existe et est en état 'running'"
        exit 2
    fi
    
    INSTANCE_COUNT=$(echo "$INSTANCES" | wc -l)
    
    if [[ "$INSTANCE_COUNT" -gt 1 ]]; then
        echo "⚠️  Plusieurs instances trouvées avec le tag $GEOFENCE_TAG_NAME=$GEOFENCE_TAG_VALUE :"
        echo ""
        echo "$INSTANCES" | awk '{printf "  - %s (%s) IP: %s\n", $1, $3, $4}'
        echo ""
        echo "Veuillez spécifier l'instance : export GEOFENCE_INSTANCE_ID=i-xxxxxxxxx"
        exit 2
    fi
    
    GEOFENCE_INSTANCE_ID=$(echo "$INSTANCES" | awk '{print $1}')
    INSTANCE_NAME=$(echo "$INSTANCES" | awk '{print $3}')
    INSTANCE_IP=$(echo "$INSTANCES" | awk '{print $4}')
    
    echo "✅ Instance trouvée : $GEOFENCE_INSTANCE_ID ($INSTANCE_NAME) IP: $INSTANCE_IP"
else
    echo "📌 Utilisation de l'instance spécifiée : $GEOFENCE_INSTANCE_ID"
fi

# Vérification que SSM est disponible sur l'instance
echo "🔍 Vérification de la disponibilité SSM..."
SSM_STATUS=$(aws ssm describe-instance-information \
    --filters "Key=InstanceIds,Values=$GEOFENCE_INSTANCE_ID" \
    --query 'InstanceInformationList[0].PingStatus' \
    --output text 2>/dev/null || echo "NotFound")

if [[ "$SSM_STATUS" != "Online" ]]; then
    echo "❌ L'instance $GEOFENCE_INSTANCE_ID n'est pas accessible via SSM (statut: $SSM_STATUS)"
    echo ""
    echo "Solutions :"
    echo "  1. Vérifier que SSM Agent est installé et démarré sur l'instance"
    echo "  2. Vérifier que l'instance a le rôle IAM avec la policy AmazonSSMManagedInstanceCore"
    echo "  3. Attendre quelques minutes que l'agent SSM se connecte"
    exit 2
fi

echo "✅ SSM disponible (statut: $SSM_STATUS)"
echo ""

REMOTE_BIN="${GEOFENCE_REMOTE_BIN:-/opt/geofence/bin/geofence-deploy}"
POLL_SECONDS="${GEOFENCE_POLL_SECONDS:-3}"

ARGS="$*"
if [[ -n "$ARGS" ]]; then
    REMOTE_CMD="sudo -n $REMOTE_BIN $ARGS"
else
    REMOTE_CMD="sudo -n $REMOTE_BIN"
fi

echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "🚀 Déploiement Yowfencer"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "Instance : $GEOFENCE_INSTANCE_ID"
echo "Commande : $REMOTE_CMD"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo ""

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

echo "📤 Commande SSM envoyée : $CMD_ID"
echo "⏳ Attente de l'exécution (le premier build prend 10-20 min)..."
echo ""

# NOTE : ne JAMAIS utiliser ((DOTS++)) ici. Sous `set -e`, quand DOTS vaut 0,
# l'expression arithmétique renvoie le statut 1 (valeur 0 = faux) et le script
# s'arrête silencieusement après avoir affiché un seul point.
STATUS="Pending"
DOTS=0
START_TS=$SECONDS
LAST_LOG_LINES=0
while :; do
    STATUS="$(aws ssm get-command-invocation --command-id "$CMD_ID" \
        --instance-id "$GEOFENCE_INSTANCE_ID" --query Status --output text 2>/dev/null || echo Pending)"
    case "$STATUS" in
        Pending|InProgress|Delayed)
            printf "."
            DOTS=$((DOTS + 1))
            if [[ $DOTS -ge 60 ]]; then
                echo ""
                DOTS=0
                printf '   … %ds écoulées\n' "$((SECONDS - START_TS))"
            fi

            # Relais périodique de la sortie distante : sans cela, l'utilisateur
            # ne voit rien pendant 20 minutes (SSM ne remonte le stdout qu'à la fin).
            if (( ${GEOFENCE_LIVE_LOG:-1} )); then
                CURRENT_LINES=$(aws ssm get-command-invocation --command-id "$CMD_ID" \
                    --instance-id "$GEOFENCE_INSTANCE_ID" \
                    --query 'length(StandardOutputContent)' --output text 2>/dev/null || echo 0)
                if [[ "$CURRENT_LINES" =~ ^[0-9]+$ ]] && (( CURRENT_LINES > LAST_LOG_LINES )); then
                    echo ""
                    printf '   ── progression (release/build) ──\n'
                    aws ssm get-command-invocation --command-id "$CMD_ID" \
                        --instance-id "$GEOFENCE_INSTANCE_ID" \
                        --query StandardOutputContent --output text 2>/dev/null \
                        | tail -n 5 | sed 's/^/   /'
                    LAST_LOG_LINES=$CURRENT_LINES
                    echo ""
                fi
            fi

            sleep "$POLL_SECONDS"
            ;;
        *)
            [[ $DOTS -gt 0 ]] && echo ""
            break
            ;;
    esac
done

printf '   ⏱  durée totale : %ds\n' "$((SECONDS - START_TS))"

echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "📋 Résultat du déploiement"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo ""

echo "----- STDOUT -----"
aws ssm get-command-invocation --command-id "$CMD_ID" \
    --instance-id "$GEOFENCE_INSTANCE_ID" --query StandardOutputContent --output text

STDERR_CONTENT=$(aws ssm get-command-invocation --command-id "$CMD_ID" \
    --instance-id "$GEOFENCE_INSTANCE_ID" --query StandardErrorContent --output text)

if [[ -n "$STDERR_CONTENT" && "$STDERR_CONTENT" != "None" ]]; then
    echo ""
    echo "----- STDERR -----"
    echo "$STDERR_CONTENT" >&2
fi

echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

case "$STATUS" in
    Success) 
        echo "✅ Déploiement réussi !"
        echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
        exit 0 
        ;;
    Failed)
        echo "❌ Déploiement échoué (statut SSM : $STATUS)"
        echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
        echo ""
        echo "💡 Pour plus de détails, consultez les logs sur l'instance :"
        echo "   aws ssm start-session --target $GEOFENCE_INSTANCE_ID"
        echo "   sudo journalctl -u geofence-api -u geofence-web --since '10 minutes ago'"
        echo "   sudo tail -n 100 /var/log/geofence/deploy.log"
        exit 1
        ;;
    *)
        echo "⚠️  Statut inattendu : $STATUS"
        echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
        exit 1
        ;;
esac
