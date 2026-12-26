#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Helper script pour simplifier les opérations courantes Yowfencer sur AWS
#
# Utilisation :
#   ./gf-helper.sh status           # État des services
#   ./gf-helper.sh logs [service]   # Logs (api, web, ou all)
#   ./gf-helper.sh restart [service]# Redémarrer un service
#   ./gf-helper.sh ssh              # Ouvrir une session SSM
#   ./gf-helper.sh backup           # Créer un backup manuel
#   ./gf-helper.sh info             # Informations sur l'instance
# ---------------------------------------------------------------------------
set -Eeuo pipefail

export AWS_PAGER=""
GEOFENCE_TAG_NAME="${GEOFENCE_TAG_NAME:-Name}"
GEOFENCE_TAG_VALUE="${GEOFENCE_TAG_VALUE:-geofence}"

# ---------------------------------------------------------------------------
# Détection automatique de l'instance
# ---------------------------------------------------------------------------
get_instance_id() {
    if [[ -n "${GEOFENCE_INSTANCE_ID:-}" ]]; then
        echo "$GEOFENCE_INSTANCE_ID"
        return 0
    fi
    
    aws ec2 describe-instances \
        --filters "Name=tag:$GEOFENCE_TAG_NAME,Values=$GEOFENCE_TAG_VALUE" \
                  "Name=instance-state-name,Values=running" \
        --query 'Reservations[0].Instances[0].InstanceId' \
        --output text 2>/dev/null || echo ""
}

# ---------------------------------------------------------------------------
# Exécuter une commande et attendre le résultat
# ---------------------------------------------------------------------------
run_command() {
    local instance_id="$1"
    local command="$2"
    local timeout="${3:-30}"
    
    local cmd_id
    cmd_id=$(aws ssm send-command \
        --instance-ids "$instance_id" \
        --document-name "AWS-RunShellScript" \
        --parameters "commands=[\"$command\"]" \
        --query 'Command.CommandId' \
        --output text)
    
    echo "⏳ Exécution de la commande (ID: $cmd_id)..."
    
    local elapsed=0
    local status="Pending"
    while [[ $elapsed -lt $timeout ]]; do
        status=$(aws ssm get-command-invocation \
            --command-id "$cmd_id" \
            --instance-id "$instance_id" \
            --query 'Status' \
            --output text 2>/dev/null || echo "Pending")
        
        case "$status" in
            Pending|InProgress|Delayed) 
                sleep 2
                ((elapsed+=2))
                ;;
            *) break ;;
        esac
    done
    
    if [[ "$status" == "Success" ]]; then
        echo "✅ Commande réussie"
        echo ""
        aws ssm get-command-invocation \
            --command-id "$cmd_id" \
            --instance-id "$instance_id" \
            --query 'StandardOutputContent' \
            --output text
    else
        echo "❌ Commande échouée (statut: $status)"
        echo ""
        echo "--- STDOUT ---"
        aws ssm get-command-invocation \
            --command-id "$cmd_id" \
            --instance-id "$instance_id" \
            --query 'StandardOutputContent' \
            --output text || true
        echo ""
        echo "--- STDERR ---"
        aws ssm get-command-invocation \
            --command-id "$cmd_id" \
            --instance-id "$instance_id" \
            --query 'StandardErrorContent' \
            --output text || true
        return 1
    fi
}

# ---------------------------------------------------------------------------
# Commandes
# ---------------------------------------------------------------------------
cmd_info() {
    local instance_id="$1"
    
    echo "🔍 Informations sur l'instance Yowfencer"
    echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
    
    aws ec2 describe-instances \
        --instance-ids "$instance_id" \
        --query 'Reservations[0].Instances[0].[InstanceId,InstanceType,State.Name,PublicIpAddress,PrivateIpAddress,LaunchTime,Tags[?Key==`Name`].Value|[0]]' \
        --output text | awk '{
            printf "Instance ID     : %s\n", $1
            printf "Type            : %s\n", $2
            printf "État            : %s\n", $3
            printf "IP publique     : %s\n", $4
            printf "IP privée       : %s\n", $5
            printf "Lancée le       : %s\n", $6
            printf "Nom             : %s\n", $7
        }'
    
    echo ""
    echo "🔌 Statut SSM"
    echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
    
    aws ssm describe-instance-information \
        --filters "Key=InstanceIds,Values=$instance_id" \
        --query 'InstanceInformationList[0].[PingStatus,PlatformName,PlatformVersion,AgentVersion,LastPingDateTime]' \
        --output text | awk '{
            printf "Ping Status     : %s\n", $1
            printf "Plateforme      : %s %s\n", $2, $3
            printf "Agent Version   : %s\n", $4
            printf "Dernier ping    : %s\n", $5
        }'
}

cmd_status() {
    local instance_id="$1"
    
    echo "📊 État des services Yowfencer"
    echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
    echo ""
    
    run_command "$instance_id" "sudo systemctl status geofence-api geofence-web nginx postgresql --no-pager" 60
}

cmd_logs() {
    local instance_id="$1"
    local service="${2:-all}"
    local lines="${3:-100}"
    
    echo "📋 Logs Yowfencer - Service: $service"
    echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
    echo ""
    
    case "$service" in
        api)
            run_command "$instance_id" "sudo journalctl -u geofence-api -n $lines --no-pager" 60
            ;;
        web)
            run_command "$instance_id" "sudo journalctl -u geofence-web -n $lines --no-pager" 60
            ;;
        deploy)
            run_command "$instance_id" "sudo tail -n $lines /var/log/geofence/deploy.log" 60
            ;;
        nginx)
            run_command "$instance_id" "sudo tail -n $lines /var/log/nginx/error.log" 60
            ;;
        all)
            run_command "$instance_id" "sudo journalctl -u geofence-api -u geofence-web -n $lines --no-pager" 60
            ;;
        *)
            echo "❌ Service invalide. Choix: api, web, deploy, nginx, all"
            return 1
            ;;
    esac
}

cmd_restart() {
    local instance_id="$1"
    local service="${2:-all}"
    
    echo "🔄 Redémarrage du service: $service"
    echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
    echo ""
    
    case "$service" in
        api)
            run_command "$instance_id" "sudo systemctl restart geofence-api && sudo systemctl status geofence-api --no-pager" 60
            ;;
        web)
            run_command "$instance_id" "sudo systemctl restart geofence-web && sudo systemctl status geofence-web --no-pager" 60
            ;;
        nginx)
            run_command "$instance_id" "sudo systemctl restart nginx && sudo systemctl status nginx --no-pager" 60
            ;;
        all)
            run_command "$instance_id" "sudo systemctl restart geofence-api geofence-web nginx && sudo systemctl status geofence-api geofence-web nginx --no-pager" 60
            ;;
        *)
            echo "❌ Service invalide. Choix: api, web, nginx, all"
            return 1
            ;;
    esac
}

cmd_ssh() {
    local instance_id="$1"
    
    echo "🔌 Connexion SSH à l'instance $instance_id"
    echo ""
    
    aws ssm start-session --target "$instance_id"
}

cmd_backup() {
    local instance_id="$1"
    local timestamp
    timestamp=$(date -u +%Y%m%dT%H%M%SZ)
    
    echo "💾 Création d'un backup manuel"
    echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
    echo ""
    
    run_command "$instance_id" "sudo -u postgres pg_dump geofence | sudo tee /var/lib/geofence/backups/manual-$timestamp.dump > /dev/null && ls -lh /var/lib/geofence/backups/manual-$timestamp.dump" 120
    
    echo ""
    echo "✅ Backup créé : /var/lib/geofence/backups/manual-$timestamp.dump"
}

cmd_health() {
    local instance_id="$1"
    
    echo "🏥 Vérification de santé des services"
    echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
    echo ""
    
    run_command "$instance_id" "curl -f http://localhost:8080/actuator/health && echo && curl -f http://localhost:3000/api/health" 60
}

cmd_disk() {
    local instance_id="$1"
    
    echo "💽 Utilisation du disque"
    echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
    echo ""
    
    run_command "$instance_id" "df -h / && echo && du -sh /opt/geofence/* /var/lib/geofence/* 2>/dev/null | sort -h" 60
}

cmd_releases() {
    local instance_id="$1"
    
    echo "📦 Releases déployées"
    echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
    echo ""
    
    run_command "$instance_id" "ls -lh /opt/geofence/releases/ && echo && echo 'Release actuelle:' && readlink /opt/geofence/current" 60
}

usage() {
    cat <<'USAGE'
Helper Yowfencer - Opérations courantes sur AWS

Usage: gf-helper.sh <commande> [options]

Commandes:
  info                  Informations sur l'instance EC2
  status                État des services (api, web, nginx, postgresql)
  logs [service] [n]    Logs d'un service (api, web, deploy, nginx, all) [100 lignes par défaut]
  restart [service]     Redémarrer un service (api, web, nginx, all)
  ssh                   Ouvrir une session SSM interactive
  backup                Créer un backup manuel de la base de données
  health                Vérifier les endpoints de santé
  disk                  Vérifier l'utilisation du disque
  releases              Lister les releases déployées

Variables d'environnement:
  GEOFENCE_INSTANCE_ID       ID de l'instance (détection auto si non défini)
  GEOFENCE_TAG_NAME          Nom du tag pour la détection auto [Name]
  GEOFENCE_TAG_VALUE         Valeur du tag pour la détection auto [geofence]

Exemples:
  ./gf-helper.sh status
  ./gf-helper.sh logs api 200
  ./gf-helper.sh restart api
  GEOFENCE_TAG_VALUE=prod ./gf-helper.sh ssh
USAGE
    exit 0
}

# ---------------------------------------------------------------------------
# Main
# ---------------------------------------------------------------------------
[[ "${1:-}" == "-h" || "${1:-}" == "--help" ]] && usage

COMMAND="${1:-}"
[[ -z "$COMMAND" ]] && usage

echo "🔍 Détection de l'instance Yowfencer..."
INSTANCE_ID=$(get_instance_id)

if [[ -z "$INSTANCE_ID" || "$INSTANCE_ID" == "None" ]]; then
    echo "❌ Aucune instance trouvée avec le tag $GEOFENCE_TAG_NAME=$GEOFENCE_TAG_VALUE"
    echo ""
    echo "Solutions:"
    echo "  1. Définir manuellement : export GEOFENCE_INSTANCE_ID=i-xxxxxxxxx"
    echo "  2. Utiliser un autre tag : GEOFENCE_TAG_VALUE=mon-instance $0 $COMMAND"
    exit 2
fi

echo "✅ Instance détectée : $INSTANCE_ID"
echo ""

case "$COMMAND" in
    info)       cmd_info "$INSTANCE_ID" ;;
    status)     cmd_status "$INSTANCE_ID" ;;
    logs)       cmd_logs "$INSTANCE_ID" "${2:-all}" "${3:-100}" ;;
    restart)    cmd_restart "$INSTANCE_ID" "${2:-all}" ;;
    ssh)        cmd_ssh "$INSTANCE_ID" ;;
    backup)     cmd_backup "$INSTANCE_ID" ;;
    health)     cmd_health "$INSTANCE_ID" ;;
    disk)       cmd_disk "$INSTANCE_ID" ;;
    releases)   cmd_releases "$INSTANCE_ID" ;;
    *)
        echo "❌ Commande inconnue: $COMMAND"
        echo ""
        usage
        ;;
esac
