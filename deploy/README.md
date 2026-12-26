# Déploiement EC2 — Yowfencer

Ce répertoire contient tout ce qui est nécessaire pour déployer le backend et le
frontend sur **une seule** instance EC2 Ubuntu 24.04 LTS, pilotée depuis AWS
CloudShell.

**🚀 Nouveau déploiement ?** Consultez le [guide de démarrage rapide](QUICK_START.md) (15 minutes).

**📚 Toute la documentation ?** Consultez l'[INDEX.md](INDEX.md) pour naviguer facilement.

Le plan détaillé (diagnostic, corrections, préparation de l'infrastructure) est
dans [`plans/plan-deploiement-ec2.md`](../../plans/plan-deploiement-ec2.md).

---

## Prérequis

### Option A : Provisionner une nouvelle instance automatiquement ⭐

**Le moyen le plus rapide !** Utilisez notre script de provisionnement :

```bash
# Depuis AWS CloudShell
curl -o provision-instance.sh https://raw.githubusercontent.com/VOTRE-ORG/geofence/main/deploy/cloudshell/provision-instance.sh
chmod +x provision-instance.sh

# Créer l'instance (3-4 minutes)
./provision-instance.sh --type t3.small --name geofence-prod --key-name votre-cle
```

**Types d'instances disponibles :**
- `t3.micro` : 2 vCPU, 1 GB RAM (dev/test uniquement)
- `t3.small` : 2 vCPU, 2 GB RAM (**recommandé** - staging/prod légère)
- `m7i-flex.large` : 2 vCPU, 8 GB RAM (production intensive)

📘 **Guide complet** : [PROVISIONING.md](PROVISIONING.md)

---

### Option B : Instance EC2 existante

Si vous avez déjà une instance, vérifiez qu'elle a :

- **Instance EC2 Ubuntu 24.04 LTS** avec :
  - Tag `Name=geofence` (ou personnalisable via `GEOFENCE_TAG_VALUE`)
  - Rôle IAM attaché avec la policy `AmazonSSMManagedInstanceCore`
  - SSM Agent installé et démarré
  - Groupe de sécurité autorisant le trafic HTTP/HTTPS
  
- **CloudShell** avec les permissions :
  - `ec2:DescribeInstances`
  - `ssm:DescribeInstanceInformation`
  - `ssm:SendCommand`
  - `ssm:GetCommandInvocation`

### Sur l'instance EC2

- **Java** : OpenJDK 21 ou supérieur
- **Node.js** : v20 LTS ou supérieur
- **PostgreSQL** : 14 ou supérieur
- **Nginx** : dernière version stable
- Utilisateur système `geofence` créé
- Répertoire `/opt/geofence` initialisé

---

## Contenu

| Fichier | Rôle | Où il est installé |
|---|---|---|
| [`QUICK_START.md`](QUICK_START.md) | 🚀 **Guide de démarrage rapide** (premier déploiement en 15 min) | Documentation |
| [`PROVISIONING.md`](PROVISIONING.md) | 🏗️ **Guide de provisionnement EC2** (créer l'instance automatiquement) | Documentation |
| [`cloudshell/provision-instance.sh`](cloudshell/provision-instance.sh) | 🆕 Script de création automatique d'instance EC2 | `~/provision-instance.sh` (CloudShell) |
| [`deploy.sh`](deploy.sh) | Script de déploiement atomique (build, migrations, bascule, santé, rollback) | exécuté depuis le clone ops |
| [`versions.env`](versions.env) | Révisions Git par défaut (`BACKEND_REF`, `FRONTEND_REF`) | versionné, lu par `deploy.sh` |
| [`bin/geofence-deploy`](bin/geofence-deploy) | Wrapper stable : met à jour le clone ops puis exécute `deploy.sh` | `/opt/geofence/bin/geofence-deploy` |
| [`cloudshell/geofence-deploy.sh`](cloudshell/geofence-deploy.sh) | Déclencheur CloudShell via SSM Run Command (détection automatique d'instance) | `~/geofence-deploy.sh` (CloudShell) |
| [`cloudshell/gf-helper.sh`](cloudshell/gf-helper.sh) | 🛠️ Script helper pour opérations courantes (logs, status, restart, etc.) | `~/gf-helper.sh` (CloudShell) |
| [`systemd/geofence-api.service`](systemd/geofence-api.service) | Unité Spring Boot, `Restart=always` | `/etc/systemd/system/` |
| [`systemd/geofence-web.service`](systemd/geofence-web.service) | Unité Next.js, `127.0.0.1:3000` | `/etc/systemd/system/` |
| [`nginx/geofence.conf`](nginx/geofence.conf) | Reverse proxy, routage frontend/API/médias | `/etc/nginx/sites-available/geofence` |
| [`bin/geofence-init-env`](bin/geofence-init-env) | Crée `api.env` interactivement, secrets lus sans écho | `/opt/geofence/bin/geofence-init-env` |
| [`api.env.example`](api.env.example) | Modèle des secrets runtime | `/etc/geofence/api.env` (640) |
| [`deploy.env.example`](deploy.env.example) | Modèle des paramètres publics | `/etc/geofence/deploy.env` (644) |
| [`AWS_QUICK_REFERENCE.md`](AWS_QUICK_REFERENCE.md) | 📘 Guide de référence des commandes AWS sans ID manuel | Documentation |

---

## Où se trouve `/etc/geofence/api.env` ?

Ce fichier **n'existe pas dans le dépôt** et **n'existe pas encore** sur une
instance fraîche. C'est un fichier local à l'instance EC2, créé une seule fois
lors de la préparation. Il est volontairement absent de Git : il contient le mot
de passe SMTP, le secret JWT et le mot de passe PostgreSQL.

Trois façons de le créer, de la plus sûre à la moins sûre :

```bash
# 1. Recommandé : script interactif, secrets lus sans écho (pas d'historique bash)
sudo /opt/geofence/bin/geofence-init-env

# 2. Depuis le modèle, puis édition manuelle
sudo install -m 640 -o root -g geofence deploy/api.env.example /etc/geofence/api.env
sudo nano /etc/geofence/api.env

# 3. À éviter : `sudo tee <<EOF` avec le mot de passe dans la commande
#    (le secret reste dans l'historique bash et dans /proc/<pid>/cmdline)
```

Vérification après création :

```bash
sudo stat -c '%a %U:%G %n' /etc/geofence/api.env   # attendu 640 root:geofence
sudo grep -c '=' /etc/geofence/api.env             # nombre de variables définies
```

Le service lit ce fichier via `EnvironmentFile=/etc/geofence/api.env`
(cf. [`systemd/geofence-api.service`](systemd/geofence-api.service:11)).
Après toute modification, redémarrer : `sudo systemctl restart geofence-api`.

---

## Commandes

### Configuration initiale (CloudShell)

```bash
# Télécharger les scripts
curl -O https://raw.githubusercontent.com/votre-org/geofence/main/deploy/cloudshell/geofence-deploy.sh
curl -O https://raw.githubusercontent.com/votre-org/geofence/main/deploy/cloudshell/gf-helper.sh
chmod +x geofence-deploy.sh gf-helper.sh
```

Le script détecte automatiquement votre instance EC2 via le tag `Name=geofence`.
Si vous utilisez un autre nom ou tag :

```bash
# Utiliser un autre nom d'instance
export GEOFENCE_TAG_VALUE="mon-instance-prod"

# Utiliser un autre type de tag
export GEOFENCE_TAG_NAME="Environment"
export GEOFENCE_TAG_VALUE="production"

# Ou spécifier directement l'ID d'instance
export GEOFENCE_INSTANCE_ID=i-0123456789abcdef0
```

### Opérations courantes avec le helper

Le script `gf-helper.sh` simplifie les opérations quotidiennes :

```bash
# Voir l'état des services
./gf-helper.sh status

# Consulter les logs (100 dernières lignes par défaut)
./gf-helper.sh logs api
./gf-helper.sh logs web 200
./gf-helper.sh logs all

# Redémarrer un service
./gf-helper.sh restart api
./gf-helper.sh restart all

# Vérifier la santé des endpoints
./gf-helper.sh health

# Informations sur l'instance
./gf-helper.sh info

# Espace disque
./gf-helper.sh disk

# Lister les releases
./gf-helper.sh releases

# Backup manuel
./gf-helper.sh backup

# Session SSH interactive
./gf-helper.sh ssh
```

Pour plus de détails, consultez le [guide de référence AWS](AWS_QUICK_REFERENCE.md).

### Premier déploiement (CloudShell)

```bash
# Détection automatique de l'instance
~/geofence-deploy.sh --first-deploy --backend-ref main --frontend-ref main

# Avec une instance spécifique
GEOFENCE_INSTANCE_ID=i-0123456789abcdef0 ~/geofence-deploy.sh --first-deploy --backend-ref main --frontend-ref main
```

### Mise à jour courante (CloudShell)

```bash
# Détection automatique (recommandé)
~/geofence-deploy.sh --backend-ref v1.4.0 --frontend-ref v1.4.0

# Ou utiliser les versions par défaut de versions.env
~/geofence-deploy.sh
```

Sans argument, les révisions de [`versions.env`](versions.env) sont utilisées.

### Opérations sur l'instance (SSM ou SSH)

```bash
sudo -n /opt/geofence/bin/geofence-deploy --rollback
sudo -n /opt/geofence/bin/geofence-deploy --dry-run --backend-ref v1.5.0-rc1
sudo -n /opt/geofence/bin/geofence-deploy --restore-db /var/lib/geofence/backups/pre-XXXX.dump
```

---

## Troubleshooting

### Erreur : "Aucune instance EC2 trouvée"

**Cause** : Le tag `Name=geofence` n'existe pas ou l'instance n'est pas en état `running`.

**Solutions** :
```bash
# Lister toutes vos instances
aws ec2 describe-instances --query 'Reservations[].Instances[].[InstanceId,State.Name,Tags[?Key==`Name`].Value|[0]]' --output table

# Utiliser un autre tag
GEOFENCE_TAG_VALUE="mon-instance" ~/geofence-deploy.sh

# Spécifier l'ID directement
GEOFENCE_INSTANCE_ID=i-xxxxxxxxx ~/geofence-deploy.sh
```

### Erreur : "L'instance n'est pas accessible via SSM"

**Cause** : SSM Agent non installé, rôle IAM manquant, ou agent non connecté.

**Solutions** :
```bash
# Vérifier le statut SSM de toutes vos instances
aws ssm describe-instance-information --query 'InstanceInformationList[].[InstanceId,PingStatus,PlatformName]' --output table

# Vérifier le rôle IAM de l'instance
aws ec2 describe-instances --instance-ids i-xxxxxxxxx --query 'Reservations[].Instances[].IamInstanceProfile.Arn'

# Se connecter via SSH pour diagnostiquer
ssh ubuntu@<instance-ip>
sudo systemctl status amazon-ssm-agent
sudo journalctl -u amazon-ssm-agent -n 50
```

### Erreur : "Build échoué" (code 3)

**Cause** : Erreur de compilation Maven ou Next.js.

**Solutions** :
```bash
# Vérifier les logs détaillés
aws ssm start-session --target $GEOFENCE_INSTANCE_ID
sudo tail -n 200 /var/log/geofence/deploy.log

# Tester le build en local
cd geofence-backend && ./mvnw clean package -DskipTests
cd geofence-frontend && npm run build
```

### Erreur : "Migration BD en échec" (code 4)

**Cause** : Migration Flyway incompatible ou destructive.

**Solutions** :
```bash
# Lister les migrations appliquées
aws ssm start-session --target $GEOFENCE_INSTANCE_ID
sudo -u postgres psql geofence -c "SELECT * FROM flyway_schema_history ORDER BY installed_rank;"

# Restaurer une sauvegarde
sudo /opt/geofence/bin/geofence-deploy --restore-db /var/lib/geofence/backups/pre-20261120T120000Z.dump

# Autoriser une migration destructive (avec précaution !)
sudo /opt/geofence/bin/geofence-deploy --acknowledge-destructive --backend-ref v1.5.0
```

### Erreur : "Santé en échec" (code 5)

**Cause** : L'application ne répond pas aux endpoints de santé après le déploiement.

**Solutions** :
```bash
# Vérifier les services
aws ssm start-session --target $GEOFENCE_INSTANCE_ID
sudo systemctl status geofence-api geofence-web

# Vérifier les logs applicatifs
sudo journalctl -u geofence-api -n 100 --no-pager
sudo journalctl -u geofence-web -n 100 --no-pager

# Tester les endpoints de santé
curl -v http://localhost:8080/actuator/health
curl -v http://localhost:3000/api/health

# Rollback manuel si nécessaire
sudo /opt/geofence/bin/geofence-deploy --rollback
```

### Logs utiles

```bash
# Logs de déploiement
sudo tail -f /var/log/geofence/deploy.log

# Logs de l'API Spring Boot
sudo journalctl -u geofence-api -f

# Logs du frontend Next.js
sudo journalctl -u geofence-web -f

# Logs Nginx
sudo tail -f /var/log/nginx/error.log
sudo tail -f /var/log/nginx/access.log

# État complet du système
sudo systemctl status geofence-api geofence-web nginx postgresql
```

---

## Codes de sortie

| Code | Signification | Action |
|---|---|---|
| 0 | Succès | — |
| 2 | Préflight : ref invalide, disque plein, configuration ou secrets absents | Corriger, relancer |
| 3 | Build échoué (Maven ou Next.js) | La production n'a pas été touchée |
| 4 | Migration Flyway en échec ou migration destructive non autorisée | Lire les logs, dump disponible |
| 5 | Santé en échec | Rollback automatique tenté, voir les logs |

---

## Points de vigilance

1. **`PUBLIC_API_URL` est inlinée au build.** Modifier une URL dans `deploy.env`
   exige un nouveau déploiement du frontend, pas un simple rechargement Nginx.
2. **Les migrations destructives sont bloquées.** Le script refuse une migration
   non appliquée contenant `DROP TABLE`, `DROP COLUMN`, `TRUNCATE` ou
   `DELETE FROM`, sauf `--acknowledge-destructive`.
3. **Le rollback ne restaure pas la base.** Flyway ne redescend jamais. En cas
   d'échec après migration, utiliser `--restore-db` explicitement.
4. **Redis est optionnel côté code** depuis la correction C3 : PostgreSQL reste
   la source de vérité des nonces de magic-link.
5. **Les données vivent hors des releases** : `/var/lib/geofence/object-images`
   et `/var/lib/geofence/frontend`. Une release peut être supprimée sans perte.

---

## Contenu des emails transactionnels

Les emails de **vérification de compte** et de **réinitialisation de mot de passe**
ne contiennent plus aucun code : uniquement un bouton d'action, plus un lien de
repli en texte brut pour les clients mail qui bloquent le HTML.

Le jeton est donc transporté exclusivement dans l'URL du bouton
(`/verify-email?token=…` et `/reset-password?token=…`). Conséquence directe : la
variable `GEOFENCE_FRONTEND_URL` doit contenir une URL **absolue et publique**.
Si elle reste sur `http://localhost:3000`, le bouton ouvrira la machine du
destinataire et non l'application.

```bash
# Sur EC2, dans /etc/geofence/api.env
GEOFENCE_FRONTEND_URL=https://geofence.example.com
```

Changer cette valeur ne nécessite **pas** de reconstruire le frontend : elle est
lue par l'API au démarrage (`geofence.frontend-url`), contrairement à
`NEXT_PUBLIC_API_URL`.

---

## Mot de passe d'application SMTP

Le mot de passe SMTP (Gmail) ne se génère pas par une commande : il se crée dans
le compte fournisseur, et exige la validation en deux étapes.

1. **Révoquer l'ancien** mot de passe exposé dans l'historique Git :
   <https://myaccount.google.com/apppasswords>. Tant qu'il existe, il reste valide.
2. Activer la validation en deux étapes : <https://myaccount.google.com/security>.
3. Créer un nouveau mot de passe nommé, par exemple, `geofence-prod-ec2`.
4. Google affiche 16 caractères groupés par 4 : **retirer les espaces**.
5. Renseigner `GEOFENCE_MAIL_USERNAME` et `GEOFENCE_MAIL_PASSWORD` dans
   `/etc/geofence/api.env` uniquement.

L'adresse d'expédition suit `GEOFENCE_MAIL_USERNAME`. Gmail rejette ou réécrit un
`From` différent du compte authentifié ; `GEOFENCE_MAIL_FROM` ne doit être
renseigné que si le fournisseur SMTP l'autorise explicitement.

Test local, sans déployer :

```bash
cd geofence-backend
GEOFENCE_MAIL_USERNAME="votre.adresse@gmail.com" \
GEOFENCE_MAIL_PASSWORD="abcdefghijklmnop" \
GEOFENCE_JWT_SECRET="$(openssl rand -base64 48)" \
GEOFENCE_ADMIN_LINK_SECRET="$(openssl rand -hex 32)" \
GEOFENCE_CACHE_TYPE=none \
./mvnw spring-boot:run
```

Après un envoi réel, les logs indiquent `EMAIL notification sent via SMTP` en cas
de succès, ou `Failed to send email` avec l'exception Gmail. L'erreur
`535-5.7.8 Username and Password not accepted` signifie généralement : espaces
non retirés, ancien mot de passe non révoqué, ou validation en deux étapes
inactive.
