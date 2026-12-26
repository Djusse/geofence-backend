# Scripts CloudShell pour Yowfencer

Ces scripts sont conçus pour être exécutés depuis **AWS CloudShell** et simplifient grandement les opérations de déploiement et de maintenance.

## 📦 Contenu

### `provision-instance.sh` ⭐ NOUVEAU
Script de provisionnement automatique d'une instance EC2 pour Yowfencer.

**Fonctionnalités :**
- ✅ Création complète de l'instance EC2 (Ubuntu 24.04 LTS)
- ✅ Types d'instances supportés : **t3.micro**, **t3.small**, **m7i-flex.large**
- ✅ Configuration automatique du réseau (VPC, subnet, security group)
- ✅ Rôle IAM pour SSM pré-configuré
- ✅ Installation automatique des dépendances (Java 21, Node.js 20, PostgreSQL, Nginx)
- ✅ Structure de répertoires Yowfencer créée
- ✅ Prêt pour le déploiement

**Utilisation :**
```bash
# Instance t3.small (recommandé pour staging/petite prod)
./provision-instance.sh --type t3.small --name geofence-prod

# Instance m7i-flex.large (production avec plus de ressources)
./provision-instance.sh --type m7i-flex.large --name geofence-prod --key-name ma-cle

# Instance t3.micro (dev/test uniquement)
./provision-instance.sh --type t3.micro --name geofence-dev --environment dev
```

**Recommandations par type d'instance :**

| Type | vCPU | RAM | Usage recommandé | Coût estimé/mois |
|------|------|-----|------------------|------------------|
| `t3.micro` | 2 | 1 GB | Dev/Test uniquement | ~$7 |
| `t3.small` | 2 | 2 GB | Staging, petite prod | ~$15 |
| `m7i-flex.large` | 2 | 8 GB | Production | ~$50 |

### `geofence-deploy.sh`
Script principal de déploiement sur EC2 via SSM Run Command.

**Fonctionnalités :**
- ✅ Détection automatique des instances EC2 par tag
- ✅ Vérification SSM préalable
- ✅ Interface utilisateur claire avec feedback visuel
- ✅ Gestion des erreurs avec solutions proposées

**Utilisation :**
```bash
# Déploiement standard (détection auto)
./geofence-deploy.sh --backend-ref v1.4.0 --frontend-ref v1.4.0

# Premier déploiement
./geofence-deploy.sh --first-deploy --backend-ref main --frontend-ref main

# Avec tag personnalisé
GEOFENCE_TAG_VALUE="mon-instance" ./geofence-deploy.sh --backend-ref v1.4.0

# Avec ID d'instance spécifique
GEOFENCE_INSTANCE_ID=i-xxxxxxxxx ./geofence-deploy.sh --backend-ref v1.4.0
```

### `gf-helper.sh`
Script helper pour les opérations quotidiennes.

**Commandes disponibles :**
```bash
./gf-helper.sh status              # État des services
./gf-helper.sh logs [service] [n]  # Logs (api, web, deploy, nginx, all)
./gf-helper.sh restart [service]   # Redémarrer (api, web, nginx, all)
./gf-helper.sh health              # Vérifier les endpoints de santé
./gf-helper.sh info                # Informations sur l'instance
./gf-helper.sh disk                # Utilisation du disque
./gf-helper.sh releases            # Liste des releases déployées
./gf-helper.sh backup              # Créer un backup manuel
./gf-helper.sh ssh                 # Ouvrir une session SSM
```

**Exemples :**
```bash
# Voir l'état de tous les services
./gf-helper.sh status

# Consulter les 200 dernières lignes des logs de l'API
./gf-helper.sh logs api 200

# Redémarrer l'API
./gf-helper.sh restart api

# Créer un backup
./gf-helper.sh backup
```

### `test-local.env.example`
Exemple de configuration pour tester les scripts en local (hors CloudShell).

**Utilisation :**
```bash
# Copier et adapter
cp test-local.env.example test-local.env
nano test-local.env

# Source avant d'exécuter les scripts
source test-local.env
./gf-helper.sh status
```

## 🚀 Installation dans CloudShell

```bash
# Créer un répertoire pour les scripts
mkdir -p ~/geofence
cd ~/geofence

# Télécharger les scripts
curl -o geofence-deploy.sh https://raw.githubusercontent.com/VOTRE-ORG/geofence/main/deploy/cloudshell/geofence-deploy.sh
curl -o gf-helper.sh https://raw.githubusercontent.com/VOTRE-ORG/geofence/main/deploy/cloudshell/gf-helper.sh

# Rendre les scripts exécutables
chmod +x geofence-deploy.sh gf-helper.sh

# Vérifier l'installation
./gf-helper.sh info
```

## ⚙️ Configuration

### Variables d'environnement

Toutes les variables sont optionnelles (détection automatique par défaut) :

| Variable | Description | Défaut |
|----------|-------------|--------|
| `GEOFENCE_INSTANCE_ID` | ID de l'instance EC2 | Détection auto |
| `GEOFENCE_TAG_NAME` | Nom du tag pour la détection | `Name` |
| `GEOFENCE_TAG_VALUE` | Valeur du tag pour la détection | `geofence` |
| `GEOFENCE_REMOTE_BIN` | Chemin du script sur l'instance | `/opt/geofence/bin/geofence-deploy` |
| `GEOFENCE_POLL_SECONDS` | Intervalle de polling SSM | `3` |

### Exemples de configuration

**Environnement de production :**
```bash
export GEOFENCE_TAG_VALUE="geofence-prod"
./geofence-deploy.sh --backend-ref v1.4.0
```

**Environnement avec tag personnalisé :**
```bash
export GEOFENCE_TAG_NAME="Environment"
export GEOFENCE_TAG_VALUE="staging"
./gf-helper.sh status
```

**Instance spécifique :**
```bash
export GEOFENCE_INSTANCE_ID=i-0123456789abcdef0
./gf-helper.sh logs api
```

## 🎯 Alias recommandés

Ajoutez ces alias dans `~/.bashrc` pour gagner du temps :

```bash
cat >> ~/.bashrc << 'EOF'
# Yowfencer aliases
alias gfd='~/geofence/geofence-deploy.sh'
alias gfh='~/geofence/gf-helper.sh'
alias gfs='~/geofence/gf-helper.sh status'
alias gfl='~/geofence/gf-helper.sh logs'
alias gfr='~/geofence/gf-helper.sh restart'
alias gfssh='~/geofence/gf-helper.sh ssh'
EOF

source ~/.bashrc
```

**Utilisation :**
```bash
gfd --backend-ref v1.5.0        # Déployer
gfs                             # Statut
gfl api                         # Logs API
gfr api                         # Redémarrer API
gfssh                           # SSH
```

## 🔍 Détection automatique des instances

Les scripts détectent automatiquement votre instance EC2 selon ce processus :

1. **Recherche par tag** : `Name=geofence` par défaut (personnalisable)
2. **Filtrage par état** : Uniquement les instances `running`
3. **Vérification d'unicité** : Erreur si plusieurs instances correspondent
4. **Validation SSM** : Vérification que l'agent SSM est en ligne

**Messages possibles :**

✅ **Succès :**
```
✅ Instance trouvée : i-xxxxxxxxx (geofence) IP: 10.0.1.42
✅ SSM disponible (statut: Online)
```

❌ **Aucune instance :**
```
❌ Aucune instance EC2 trouvée avec le tag Name=geofence (état: running)

Solutions :
  1. Définir manuellement : export GEOFENCE_INSTANCE_ID=i-xxxxxxxxx
  2. Utiliser un autre tag : GEOFENCE_TAG_VALUE=mon-instance
  3. Vérifier que l'instance existe et est en état 'running'
```

⚠️ **Plusieurs instances :**
```
⚠️  Plusieurs instances trouvées avec le tag Name=geofence :
  - i-xxxxxxxxx (geofence-prod) IP: 10.0.1.42
  - i-yyyyyyyyy (geofence-staging) IP: 10.0.2.42

Veuillez spécifier l'instance : export GEOFENCE_INSTANCE_ID=i-xxxxxxxxx
```

## 📚 Documentation complète

- [Guide de démarrage rapide](../QUICK_START.md)
- [Documentation complète](../README.md)
- [Référence AWS](../AWS_QUICK_REFERENCE.md)
- [Résumé des améliorations](../SUMMARY.md)

## 🆘 Troubleshooting

### Les scripts ne trouvent pas mon instance

**Vérification :**
```bash
aws ec2 describe-instances \
    --filters "Name=tag:Name,Values=geofence" \
    --query 'Reservations[].Instances[].[InstanceId,State.Name,Tags[?Key==`Name`].Value|[0]]' \
    --output table
```

**Solutions :**
1. Vérifier que l'instance a bien le tag `Name=geofence`
2. Vérifier que l'instance est en état `running`
3. Utiliser `GEOFENCE_TAG_VALUE` si le tag est différent
4. Définir `GEOFENCE_INSTANCE_ID` manuellement

### SSM n'est pas disponible

**Vérification :**
```bash
aws ssm describe-instance-information \
    --query 'InstanceInformationList[].[InstanceId,PingStatus]' \
    --output table
```

**Solutions :**
1. Installer SSM Agent : `sudo snap install amazon-ssm-agent --classic`
2. Vérifier le rôle IAM (doit avoir `AmazonSSMManagedInstanceCore`)
3. Attendre quelques minutes que l'agent se connecte
4. Vérifier les logs : `sudo journalctl -u amazon-ssm-agent`

### Permission denied

**Cause :** Scripts non exécutables

**Solution :**
```bash
chmod +x geofence-deploy.sh gf-helper.sh
```

### Les commandes AWS échouent

**Vérification :**
```bash
aws sts get-caller-identity
```

**Solutions :**
1. CloudShell configure automatiquement les credentials
2. En local : `aws configure`
3. Vérifier les permissions IAM (EC2, SSM)

---

**Besoin d'aide ?** Consultez la [documentation complète](../README.md#troubleshooting) ou ouvrez une issue.
