#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Provisionnement automatique d'une instance EC2 pour Yeofencer
#
# Ce script crée une instance EC2 configurée pour héberger Yeofencer avec :
# - Ubuntu 24.04 LTS
# - Type d'instance : t3.micro, t3.small, ou m7i-flex.large
# - SSM Agent pré-installé
# - Rôle IAM avec les permissions nécessaires
# - Tags appropriés
# - Groupe de sécurité HTTP/HTTPS/SSH
#
# Utilisation :
#   ./provision-instance.sh --type t3.small --name geofence-prod
#   ./provision-instance.sh --type m7i-flex.large --name geofence-prod --key-name ma-cle
#
# Codes de sortie : 0 succès | 1 échec | 2 configuration
# ---------------------------------------------------------------------------
set -Eeuo pipefail

export AWS_PAGER=""

# ---------------------------------------------------------------------------
# Configuration par défaut
# ---------------------------------------------------------------------------
INSTANCE_TYPE="${GEOFENCE_INSTANCE_TYPE:-t3.small}"
INSTANCE_NAME="${GEOFENCE_INSTANCE_NAME:-geofence}"
KEY_NAME="${GEOFENCE_KEY_NAME:-}"
REGION="${AWS_REGION:-$(aws configure get region || echo 'us-east-1')}"
SUBNET_ID="${GEOFENCE_SUBNET_ID:-}"
VOLUME_SIZE="${GEOFENCE_VOLUME_SIZE:-30}"
ENVIRONMENT="${GEOFENCE_ENVIRONMENT:-production}"

# Types d'instances autorisés
ALLOWED_TYPES="t3.micro t3.small m7i-flex.large"

# ---------------------------------------------------------------------------
# Fonctions utilitaires
# ---------------------------------------------------------------------------
log() { echo "$(date -u +%Y-%m-%dT%H:%M:%SZ) [provision] $*"; }
ok() { log "✅ $*"; }
warn() { log "⚠️  $*"; }
die() { log "❌ $*"; exit "${2:-1}"; }

usage() {
    cat <<'USAGE'
Usage: provision-instance.sh [options]

Options:
  --type TYPE          Type d'instance (t3.micro, t3.small, m7i-flex.large)
                       Défaut: t3.small
  --name NAME          Nom de l'instance (tag Name)
                       Défaut: geofence
  --key-name KEY       Nom de la clé SSH (optionnel, recommandé pour debug)
  --subnet-id SUBNET   ID du subnet (détection auto si omis)
  --volume-size SIZE   Taille du volume EBS en GB
                       Défaut: 30
  --environment ENV    Environnement (dev, staging, production)
                       Défaut: production
  --region REGION      Région AWS
                       Défaut: région configurée dans AWS CLI

Exemples:
  # Instance t3.small dans le subnet par défaut
  ./provision-instance.sh --type t3.small --name geofence-prod

  # Instance m7i-flex.large avec clé SSH et subnet spécifique
  ./provision-instance.sh --type m7i-flex.large --name geofence-prod \
      --key-name ma-cle --subnet-id subnet-xxxxxxxxx

  # Instance de développement minimale
  ./provision-instance.sh --type t3.micro --name geofence-dev \
      --environment dev --volume-size 20

Types d'instances disponibles :
  - t3.micro       : 2 vCPU, 1 GB RAM   (dev/test)
  - t3.small       : 2 vCPU, 2 GB RAM   (staging/small prod)
  - m7i-flex.large : 2 vCPU, 8 GB RAM   (production)
USAGE
    exit 0
}

# ---------------------------------------------------------------------------
# Parsing des arguments
# ---------------------------------------------------------------------------
while [[ $# -gt 0 ]]; do
    case "$1" in
        -h|--help) usage ;;
        --type) INSTANCE_TYPE="$2"; shift 2 ;;
        --name) INSTANCE_NAME="$2"; shift 2 ;;
        --key-name) KEY_NAME="$2"; shift 2 ;;
        --subnet-id) SUBNET_ID="$2"; shift 2 ;;
        --volume-size) VOLUME_SIZE="$2"; shift 2 ;;
        --environment) ENVIRONMENT="$2"; shift 2 ;;
        --region) REGION="$2"; shift 2 ;;
        *) die "Option inconnue: $1" 2 ;;
    esac
done

# ---------------------------------------------------------------------------
# Validation
# ---------------------------------------------------------------------------
log "🔍 Validation de la configuration..."

# Valider le type d'instance
if ! echo "$ALLOWED_TYPES" | grep -qw "$INSTANCE_TYPE"; then
    die "Type d'instance '$INSTANCE_TYPE' non autorisé. Types disponibles : $ALLOWED_TYPES" 2
fi

# Valider la région
export AWS_REGION="$REGION"
log "📍 Région : $REGION"

# Vérifier que l'instance n'existe pas déjà
EXISTING=$(aws ec2 describe-instances \
    --filters "Name=tag:Name,Values=$INSTANCE_NAME" \
              "Name=instance-state-name,Values=pending,running,stopping,stopped" \
    --query 'Reservations[].Instances[].InstanceId' \
    --output text 2>/dev/null || echo "")

if [[ -n "$EXISTING" ]]; then
    die "Une instance avec le nom '$INSTANCE_NAME' existe déjà (ID: $EXISTING). Utilisez un autre nom ou supprimez l'instance existante." 2
fi

ok "Validation réussie"

# ---------------------------------------------------------------------------
# Récupération de l'AMI Ubuntu 24.04
# ---------------------------------------------------------------------------
log "🔍 Recherche de l'AMI Ubuntu 24.04 LTS..."

AMI_ID=$(aws ec2 describe-images \
    --owners 099720109477 \
    --filters "Name=name,Values=ubuntu/images/hvm-ssd-gp3/ubuntu-noble-24.04-amd64-server-*" \
              "Name=state,Values=available" \
              "Name=architecture,Values=x86_64" \
    --query 'Images | sort_by(@, &CreationDate) | [-1].ImageId' \
    --output text)

if [[ -z "$AMI_ID" || "$AMI_ID" == "None" ]]; then
    die "Impossible de trouver une AMI Ubuntu 24.04 LTS dans la région $REGION" 1
fi

ok "AMI trouvée : $AMI_ID"

# ---------------------------------------------------------------------------
# VPC et Subnet
# ---------------------------------------------------------------------------
log "🔍 Configuration réseau..."

if [[ -z "$SUBNET_ID" ]]; then
    # Trouver le VPC par défaut
    VPC_ID=$(aws ec2 describe-vpcs \
        --filters "Name=is-default,Values=true" \
        --query 'Vpcs[0].VpcId' \
        --output text 2>/dev/null || echo "")
    
    if [[ -z "$VPC_ID" || "$VPC_ID" == "None" ]]; then
        die "Aucun VPC par défaut trouvé. Spécifiez --subnet-id explicitement." 2
    fi
    
    # Trouver le premier subnet public
    SUBNET_ID=$(aws ec2 describe-subnets \
        --filters "Name=vpc-id,Values=$VPC_ID" \
                  "Name=default-for-az,Values=true" \
        --query 'Subnets[0].SubnetId' \
        --output text 2>/dev/null || echo "")
    
    if [[ -z "$SUBNET_ID" || "$SUBNET_ID" == "None" ]]; then
        die "Aucun subnet par défaut trouvé dans le VPC $VPC_ID. Spécifiez --subnet-id explicitement." 2
    fi
    
    ok "VPC par défaut : $VPC_ID"
else
    VPC_ID=$(aws ec2 describe-subnets \
        --subnet-ids "$SUBNET_ID" \
        --query 'Subnets[0].VpcId' \
        --output text 2>/dev/null || echo "")
    
    if [[ -z "$VPC_ID" || "$VPC_ID" == "None" ]]; then
        die "Subnet $SUBNET_ID introuvable" 2
    fi
fi

ok "Subnet : $SUBNET_ID (VPC: $VPC_ID)"

# ---------------------------------------------------------------------------
# Groupe de sécurité
# ---------------------------------------------------------------------------
log "🔒 Configuration du groupe de sécurité..."

SG_NAME="geofence-sg"
SG_DESCRIPTION="Security group for Yeofencer application (HTTP, HTTPS, SSH)"

# Vérifier si le groupe existe déjà
SG_ID=$(aws ec2 describe-security-groups \
    --filters "Name=group-name,Values=$SG_NAME" \
              "Name=vpc-id,Values=$VPC_ID" \
    --query 'SecurityGroups[0].GroupId' \
    --output text 2>/dev/null || echo "None")

if [[ "$SG_ID" == "None" ]]; then
    log "Création du groupe de sécurité '$SG_NAME'..."
    
    SG_ID=$(aws ec2 create-security-group \
        --group-name "$SG_NAME" \
        --description "$SG_DESCRIPTION" \
        --vpc-id "$VPC_ID" \
        --query 'GroupId' \
        --output text)
    
    # Attendre que le groupe soit créé
    sleep 2
    
    # Ajouter les règles
    log "Ajout des règles de sécurité..."
    
    # SSH (22)
    aws ec2 authorize-security-group-ingress \
        --group-id "$SG_ID" \
        --protocol tcp \
        --port 22 \
        --cidr 0.0.0.0/0 \
        --description "SSH access" >/dev/null 2>&1 || true
    
    # HTTP (80)
    aws ec2 authorize-security-group-ingress \
        --group-id "$SG_ID" \
        --protocol tcp \
        --port 80 \
        --cidr 0.0.0.0/0 \
        --description "HTTP access" >/dev/null 2>&1 || true
    
    # HTTPS (443)
    aws ec2 authorize-security-group-ingress \
        --group-id "$SG_ID" \
        --protocol tcp \
        --port 443 \
        --cidr 0.0.0.0/0 \
        --description "HTTPS access" >/dev/null 2>&1 || true
    
    ok "Groupe de sécurité créé : $SG_ID"
else
    ok "Groupe de sécurité existant : $SG_ID"
fi

# ---------------------------------------------------------------------------
# Rôle IAM pour SSM
# ---------------------------------------------------------------------------
log "🔑 Configuration du rôle IAM..."

ROLE_NAME="GeofenceEC2SSMRole"
INSTANCE_PROFILE_NAME="GeofenceEC2InstanceProfile"

# Vérifier si le rôle existe
ROLE_ARN=$(aws iam get-role --role-name "$ROLE_NAME" \
    --query 'Role.Arn' --output text 2>/dev/null || echo "None")

if [[ "$ROLE_ARN" == "None" ]]; then
    log "Création du rôle IAM '$ROLE_NAME'..."
    
    # Créer le rôle
    cat > /tmp/trust-policy.json <<'EOF'
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Effect": "Allow",
      "Principal": {
        "Service": "ec2.amazonaws.com"
      },
      "Action": "sts:AssumeRole"
    }
  ]
}
EOF
    
    aws iam create-role \
        --role-name "$ROLE_NAME" \
        --assume-role-policy-document file:///tmp/trust-policy.json \
        --description "Role for Yeofencer EC2 instances with SSM access" >/dev/null
    
    # Attacher la policy SSM
    aws iam attach-role-policy \
        --role-name "$ROLE_NAME" \
        --policy-arn "arn:aws:iam::aws:policy/AmazonSSMManagedInstanceCore" >/dev/null
    
    ok "Rôle IAM créé"
    
    # Créer le profil d'instance
    aws iam create-instance-profile \
        --instance-profile-name "$INSTANCE_PROFILE_NAME" >/dev/null 2>&1 || true
    
    # Attacher le rôle au profil
    aws iam add-role-to-instance-profile \
        --instance-profile-name "$INSTANCE_PROFILE_NAME" \
        --role-name "$ROLE_NAME" >/dev/null 2>&1 || true
    
    # Attendre que le profil soit prêt
    log "Attente de la propagation du rôle IAM (30 secondes)..."
    sleep 30
else
    ok "Rôle IAM existant : $ROLE_NAME"
fi

# ---------------------------------------------------------------------------
# User Data pour l'initialisation
# ---------------------------------------------------------------------------
log "📝 Préparation du script d'initialisation..."

cat > /tmp/user-data.sh <<'USERDATA'
#!/bin/bash
# Log complet du provisionnement (utile pour le debug via SSM)
exec > >(tee -a /var/log/geofence-provision.log) 2>&1
set -Eeuo pipefail

# Mise à jour du système
apt-get update
DEBIAN_FRONTEND=noninteractive apt-get upgrade -y

# Installation des dépendances de base
# NOTE : Ubuntu 24.04 (Noble) ne propose pas postgresql-14 : on utilise
# postgresql-16. Si l'instance tourne sur une autre version d'Ubuntu,
# on détecte automatiquement le paquet disponible.
PG_PACKAGE="postgresql-16"
if ! apt-cache show "$PG_PACKAGE" >/dev/null 2>&1; then
    for candidate in postgresql-17 postgresql-15 postgresql-14; do
        if apt-cache show "$candidate" >/dev/null 2>&1; then
            PG_PACKAGE="$candidate"
            break
        fi
    done
fi
echo ">>> Provisionnement : paquet PostgreSQL sélectionné = $PG_PACKAGE"

DEBIAN_FRONTEND=noninteractive apt-get install -y \
    curl wget git unzip openssl \
    openjdk-21-jdk \
    "$PG_PACKAGE" postgresql-contrib \
    nginx \
    ca-certificates gnupg

# Installation de Node.js 20 LTS
mkdir -p /etc/apt/keyrings
curl -fsSL https://deb.nodesource.com/gpgkey/nodesource-repo.gpg.key | \
    gpg --dearmor -o /etc/apt/keyrings/nodesource.gpg
echo "deb [signed-by=/etc/apt/keyrings/nodesource.gpg] https://deb.nodesource.com/node_20.x nodistro main" | \
    tee /etc/apt/sources.list.d/nodesource.list
apt-get update
DEBIAN_FRONTEND=noninteractive apt-get install -y nodejs

# Créer l'utilisateur geofence
if ! id -u geofence >/dev/null 2>&1; then
    useradd -r -m -s /bin/bash geofence
fi

# Créer la structure de répertoires
mkdir -p /opt/geofence/{bin,repos,releases,.cache/m2}
mkdir -p /var/lib/geofence/{object-images,frontend,backups}
mkdir -p /var/log/geofence
mkdir -p /etc/geofence

# Permissions
chown -R geofence:geofence /opt/geofence
chown -R geofence:geofence /var/lib/geofence
chown -R geofence:geofence /var/log/geofence
chown root:geofence /etc/geofence
chmod 750 /etc/geofence

# ---------------------------------------------------------------------------
# Dépôt ops + binaires installés dans /opt/geofence/bin
# Le dépôt peut être privé : GEOFENCE_REPO_TOKEN (PAT GitHub) est injecté
# au moment du lancement via la variable GEOFENCE_REPO_TOKEN du user-data
# finalisé par le script de provisionnement.
# ---------------------------------------------------------------------------
REPO_URL="${GEOFENCE_REPO_URL:-https://github.com/Djusse/geofence-backend.git}"
REPO_REF="${GEOFENCE_REPO_REF:-feat/deploiement-ec2-plateforme}"
TOKEN_FILE="/etc/geofence/.repo-token"

if [[ -n "${GEOFENCE_REPO_TOKEN:-}" ]]; then
    CLONE_URL="https://${GEOFENCE_REPO_TOKEN}@${REPO_URL#https://}"
else
    CLONE_URL="$REPO_URL"
fi

if [[ ! -d /opt/geofence/repos/geofence-backend/.git ]]; then
    echo ">>> Clonage du dépôt ops ($REPO_URL, ref $REPO_REF)..."
    runuser -u geofence -- git clone --branch "$REPO_REF" \
        "$CLONE_URL" /opt/geofence/repos/geofence-backend \
        || echo ">>> WARN: clonage échoué (dépôt privé sans token ?). À faire manuellement."
fi

# Retirer le token de l'URL distante (il reste dans .git/config sinon)
if [[ -d /opt/geofence/repos/geofence-backend/.git && -n "${GEOFENCE_REPO_TOKEN:-}" ]]; then
    git -C /opt/geofence/repos/geofence-backend remote set-url origin "$REPO_URL"
fi

# Installer les binaires depuis le dépôt cloné
if [[ -f /opt/geofence/repos/geofence-backend/deploy/bin/geofence-deploy ]]; then
    install -o root -g geofence -m 750 \
        /opt/geofence/repos/geofence-backend/deploy/bin/geofence-deploy \
        /opt/geofence/bin/geofence-deploy
    install -o root -g geofence -m 750 \
        /opt/geofence/repos/geofence-backend/deploy/bin/geofence-init-env \
        /opt/geofence/bin/geofence-init-env
    echo ">>> Binaires installés dans /opt/geofence/bin/"
else
    echo ">>> WARN: binaires absents du dépôt cloné (installation manuelle requise)"
fi

# Marquer l'initialisation comme terminée
touch /var/lib/geofence/.provisioned
echo "$(date -u +%Y-%m-%dT%H:%M:%SZ)" > /var/lib/geofence/.provisioned

# SSM Agent : sur Ubuntu 24.04 il est fourni via snap (amazon-ssm-agent.snap).
# On gère les deux cas : service systemd classique OU snap.
if systemctl list-unit-files | grep -q '^amazon-ssm-agent.service'; then
    systemctl enable amazon-ssm-agent
    systemctl restart amazon-ssm-agent
elif snap list amazon-ssm-agent >/dev/null 2>&1; then
    snap restart amazon-ssm-agent || true
    echo ">>> SSM Agent géré via snap (pas d'unité systemd classique)"
else
    # Dernier recours : installation via snap
    snap install amazon-ssm-agent --classic || echo ">>> WARN: installation SSM Agent échouée"
    snap restart amazon-ssm-agent || true
fi

echo ">>> Provisionnement terminé"
USERDATA

# ---------------------------------------------------------------------------
# Finalisation du user-data : injection du token GitHub (dépôt privé)
# Le token est passé via la variable d'environnement GEOFENCE_REPO_TOKEN
# (facultatif si le dépôt est public).
# ---------------------------------------------------------------------------
log "📝 Finalisation du user-data..."

REPO_TOKEN="${GEOFENCE_REPO_TOKEN:-}"
if [[ -n "$REPO_TOKEN" ]]; then
    echo "export GEOFENCE_REPO_TOKEN=\"$REPO_TOKEN\"" >> /tmp/user-data.sh
    log "🔑 Token GitHub injecté dans le user-data (clonage du dépôt privé)"
else
    log "ℹ️  Pas de GEOFENCE_REPO_TOKEN : le clonage ne réussira que si le dépôt est public"
fi

# ---------------------------------------------------------------------------
# Lancement de l'instance
# ---------------------------------------------------------------------------
log "🚀 Lancement de l'instance EC2..."

# Construire les paramètres de lancement
LAUNCH_PARAMS=(
    --image-id "$AMI_ID"
    --instance-type "$INSTANCE_TYPE"
    --subnet-id "$SUBNET_ID"
    --security-group-ids "$SG_ID"
    --iam-instance-profile "Name=$INSTANCE_PROFILE_NAME"
    --user-data "file:///tmp/user-data.sh"
    --block-device-mappings "DeviceName=/dev/sda1,Ebs={VolumeSize=$VOLUME_SIZE,VolumeType=gp3,DeleteOnTermination=true}"
    --tag-specifications "ResourceType=instance,Tags=[{Key=Name,Value=$INSTANCE_NAME},{Key=Environment,Value=$ENVIRONMENT},{Key=ManagedBy,Value=geofence-provision-script}]"
    --metadata-options "HttpTokens=required,HttpPutResponseHopLimit=1,InstanceMetadataTags=enabled"
    --monitoring "Enabled=false"
)

if [[ -n "$KEY_NAME" ]]; then
    LAUNCH_PARAMS+=(--key-name "$KEY_NAME")
fi

INSTANCE_ID=$(aws ec2 run-instances "${LAUNCH_PARAMS[@]}" \
    --query 'Instances[0].InstanceId' \
    --output text)

if [[ -z "$INSTANCE_ID" || "$INSTANCE_ID" == "None" ]]; then
    die "Échec du lancement de l'instance" 1
fi

ok "Instance créée : $INSTANCE_ID"

# ---------------------------------------------------------------------------
# Attente du démarrage
# ---------------------------------------------------------------------------
log "⏳ Attente du démarrage de l'instance..."

aws ec2 wait instance-running --instance-ids "$INSTANCE_ID"
ok "Instance en cours d'exécution"

# Récupérer les informations
INSTANCE_INFO=$(aws ec2 describe-instances \
    --instance-ids "$INSTANCE_ID" \
    --query 'Reservations[0].Instances[0].[PublicIpAddress,PrivateIpAddress]' \
    --output text)

PUBLIC_IP=$(echo "$INSTANCE_INFO" | awk '{print $1}')
PRIVATE_IP=$(echo "$INSTANCE_INFO" | awk '{print $2}')

# Attendre que SSM soit prêt
log "⏳ Attente de la connexion SSM (cela peut prendre 2-3 minutes)..."

MAX_WAIT=180
ELAPSED=0
while [[ $ELAPSED -lt $MAX_WAIT ]]; do
    SSM_STATUS=$(aws ssm describe-instance-information \
        --filters "Key=InstanceIds,Values=$INSTANCE_ID" \
        --query 'InstanceInformationList[0].PingStatus' \
        --output text 2>/dev/null || echo "None")
    
    if [[ "$SSM_STATUS" == "Online" ]]; then
        break
    fi
    
    printf "."
    sleep 10
    ((ELAPSED+=10))
done
echo ""

if [[ "$SSM_STATUS" != "Online" ]]; then
    warn "SSM n'est pas encore en ligne. L'instance est créée mais pas encore prête pour le déploiement."
    warn "Attendez quelques minutes puis vérifiez avec : aws ssm describe-instance-information --filters Key=InstanceIds,Values=$INSTANCE_ID"
else
    ok "SSM en ligne"
fi

# ---------------------------------------------------------------------------
# Résumé
# ---------------------------------------------------------------------------
echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "✅ Instance Yeofencer provisionnée avec succès !"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo ""
echo "📋 Informations de l'instance :"
echo "   ID             : $INSTANCE_ID"
echo "   Nom            : $INSTANCE_NAME"
echo "   Type           : $INSTANCE_TYPE"
echo "   Région         : $REGION"
echo "   IP publique    : ${PUBLIC_IP:-En attente}"
echo "   IP privée      : ${PRIVATE_IP:-En attente}"
echo "   Groupe sécu    : $SG_ID"
echo "   Rôle IAM       : $ROLE_NAME"
echo "   Volume         : ${VOLUME_SIZE}GB gp3"
echo ""
echo "🔐 Accès :"
if [[ -n "$KEY_NAME" ]]; then
    echo "   SSH            : ssh -i ~/.ssh/$KEY_NAME.pem ubuntu@$PUBLIC_IP"
fi
echo "   SSM            : aws ssm start-session --target $INSTANCE_ID"
echo ""
echo "📦 Prochaines étapes :"
echo ""
echo "   1. Configurer les variables d'environnement :"
echo "      export GEOFENCE_INSTANCE_ID=$INSTANCE_ID"
echo ""
echo "   2. Se connecter et initialiser les secrets :"
echo "      aws ssm start-session --target $INSTANCE_ID"
echo "      sudo /opt/geofence/bin/geofence-init-env"
echo ""
echo "   3. Déployer l'application :"
echo "      ./geofence-deploy.sh --first-deploy --backend-ref main --frontend-ref main"
echo ""
echo "   4. (Optionnel) Configurer un nom de domaine et HTTPS"
echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

# Sauvegarder les infos dans un fichier
cat > "$INSTANCE_NAME-info.txt" <<INFO
Instance Yeofencer: $INSTANCE_NAME
ID: $INSTANCE_ID
Type: $INSTANCE_TYPE
Région: $REGION
IP publique: $PUBLIC_IP
IP privée: $PRIVATE_IP
Créée le: $(date -u +%Y-%m-%dT%H:%M:%SZ)

Connexion SSM:
  aws ssm start-session --target $INSTANCE_ID

Export pour les scripts:
  export GEOFENCE_INSTANCE_ID=$INSTANCE_ID
INFO

ok "Informations sauvegardées dans $INSTANCE_NAME-info.txt"

exit 0
