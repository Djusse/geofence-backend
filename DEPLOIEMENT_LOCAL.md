# Déploiement local — Yowfencer API

Ce document décrit comment lancer l'application Yowfencer en local, de la façon la
plus simple (tout en conteneurs) jusqu'à l'exécution manuelle pour le développement.

---

## 1. Prérequis

| Outil | Version conseillée | Usage |
|-------|--------------------|-------|
| Docker + Docker Compose v2 | récente | Déploiement conteneurisé (recommandé) |
| JDK | 26 (Temurin) | Build / exécution manuelle |
| Maven Wrapper (`./mvnw`) | fourni dans le dépôt | Build (aucune install Maven requise) |
| `curl`, `jq`, `base64`, `dd` | — | Tests fonctionnels HTTP |

> L'application utilise **PostgreSQL 17 + PostGIS 3.5** et **Flyway** pour les
> migrations de schéma. En conteneur, la base est fournie automatiquement.

Ports utilisés :

- `8080` : API HTTP (Swagger UI, OpenAPI)
- `5432` : PostgreSQL/PostGIS
- `6379` : Redis (cache des dernières valeurs de paramètres)

---

## 2. Démarrage rapide (tout conteneurisé) — recommandé

Un script unique construit et démarre **la base de données ET l'API** :

```bash
./start.sh
```

À la fin, le script affiche les URLs utiles et attend que l'API soit prête :

- API : <http://localhost:8080>
- Swagger UI : <http://localhost:8080/swagger-ui.html>
- OpenAPI JSON : <http://localhost:8080/v3/api-docs>
- Base : `postgresql://localhost:5432/geofence` (utilisateur `geofence`)

### Sous-commandes de `start.sh`

| Commande | Effet |
|----------|-------|
| `./start.sh` | Build (avec cache) puis démarrage de la stack |
| `./start.sh --rebuild` | Reconstruit l'image API sans cache |
| `./start.sh --logs` | Démarre puis suit les logs de l'API |
| `./start.sh down` | Arrête et supprime les conteneurs |
| `./start.sh reset` | Arrête et **supprime le volume de base** (BD vierge) |

Ce que fait `start.sh` en interne : `docker compose up -d --build`, puis attente
de `GET /v3/api-docs` (200), avec affichage des logs en cas d'échec.

---

## 3. Démarrage manuel via Docker Compose

```bash
# Construire et lancer la base + l'API
docker compose up -d --build

# Suivre les logs de l'API
docker compose logs -f api

# Tout arrêter
docker compose down

# Tout arrêter et effacer les données
docker compose down -v
```

### Services définis (`docker-compose.yml`)

| Service | Image | Rôle |
|---------|-------|------|
| `postgres` | `postgis/postgis:17-3.5` | Base de données + extension spatiale |
| `redis` | `redis:7-alpine` | Cache des derniers paramètres / mesures stockées |
| `api` | build local (`Dockerfile`) | L'API Spring Boot |

### Volumes persistants

| Volume | Monté dans | Contenu |
|--------|------------|---------|
| `geofence_pgdata` | `/var/lib/postgresql/data` | Données PostgreSQL |
| `geofence_images` | `/app/data/object-images` | Fichiers images des objets |

---

## 4. Exécution manuelle (développement, sans conteneuriser l'API)

Pratique pour itérer rapidement : la base tourne en conteneur, l'API en local.

```bash
# 1. Démarrer la base et Redis
docker compose up -d postgres redis

# 2a. Lancer l'API via le plugin Spring Boot
./mvnw spring-boot:run

# 2b. ... ou construire puis exécuter le jar
./mvnw package -Dmaven.test.skip=true
java -jar target/geofence-0.0.1-SNAPSHOT.jar
```

L'API démarre sur le port `8080` et applique automatiquement les migrations
Flyway (`V1` → `V4`) au démarrage.

---

## 5. Configuration (variables d'environnement)

### Où mettre le mot de passe d'application SMTP en local

**Fichier** : `geofence-backend/.env` (à créer, jamais commité — il est listé dans
[`.gitignore`](.gitignore)).

Spring Boot **ne lit pas** `.env` nativement. Deux façons de le charger :

```bash
# Méthode recommandée : le script exporte les variables puis lance Spring Boot
cp .env.example .env
chmod 600 .env
nano .env          # renseigner GEOFENCE_MAIL_USERNAME et GEOFENCE_MAIL_PASSWORD
./dev-run.sh
```

```bash
# Méthode manuelle, pour un test ponctuel
set -a; source .env; set +a
./mvnw spring-boot:run
```

Sans le `source`, un `./mvnw spring-boot:run` lancé directement échoue au
démarrage avec `Could not resolve placeholder 'GEOFENCE_JWT_SECRET'` : c'est le
comportement attendu depuis le durcissement des secrets.

> Docker Compose lit `.env` automatiquement via `env_file:` — c'est pour cela que
> le fichier porte ce nom. Vous pouvez donc aussi tester avec `./start.sh`.

### Valeurs par défaut

Les valeurs de connexion ont un défaut adapté au local ; surchargez-les au besoin.
Les **secrets** (JWT, magic-link, email) n'ont volontairement aucune valeur par
défaut.

| Variable | Défaut | Description |
|----------|--------|-------------|
| `GEOFENCE_DB_URL` | `jdbc:postgresql://localhost:5432/geofence` | URL JDBC de la base |
| `GEOFENCE_DB_USERNAME` | `geofence` | Utilisateur BD |
| `GEOFENCE_DB_PASSWORD` | `geofence` | Mot de passe BD |
| `GEOFENCE_IMAGE_STORAGE_ROOT` | `./data/object-images` | Dossier de stockage des images |
| `GEOFENCE_PUBLIC_BASE_URL` | *(vide)* | Préfixe d'URL pour construire les liens d'images. Vide ⇒ URLs relatives |
| `GEOFENCE_REDIS_HOST` | `localhost` | Hôte Redis |
| `GEOFENCE_REDIS_PORT` | `6379` | Port Redis |
| `GEOFENCE_REDIS_PASSWORD` | *(vide)* | Mot de passe Redis (optionnel) |
| `GEOFENCE_FRONTEND_URL` | `http://localhost:3000` | Base des liens envoyés par email (vérification de compte, réinitialisation) |
| `GEOFENCE_MAIL_HOST` | `smtp.gmail.com` | Serveur SMTP |
| `GEOFENCE_MAIL_PORT` | `465` | Port SMTP (SSL) |
| `GEOFENCE_MAIL_USERNAME` | *(aucun)* | Compte d'envoi |
| `GEOFENCE_MAIL_PASSWORD` | *(aucun)* | Mot de passe d'application (16 car., sans espaces) |
| `GEOFENCE_MAIL_FROM` | *(vide)* | Adresse d'expédition ; vide ⇒ `GEOFENCE_MAIL_USERNAME` |

> `GEOFENCE_FRONTEND_URL` doit être une URL **absolue joignable par le destinataire**
> de l'email. En production, la renseigner avec le domaine public, sinon les
> boutons « Activer mon compte » et « Réinitialiser le mot de passe » pointeront
> vers `localhost:3000`, donc vers la machine du destinataire.

Paramètres applicatifs notables (`src/main/resources/application.yaml`) :

- `geofence.images.max-images-per-object` : `10` (plafond d'images par objet)
- `geofence.images.max-file-size-bytes` : `10485760` (10 Mo max par image)
- `geofence.images.allowed-content-types` : `[]` (vide ⇒ tout `image/*` accepté)
- `geofence.super-admin.max-active` : `1`
- `geofence.cache.type` : `redis` (mettre `none` pour désactiver le cache et ne lire que la BD)
- `geofence.cache.key-prefix` : `geofence` (préfixe des clés Redis)

> En conteneur, l'API reçoit `GEOFENCE_DB_URL=jdbc:postgresql://postgres:5432/geofence`
> (nom du service Compose) et `GEOFENCE_PUBLIC_BASE_URL=http://localhost:8080`.

---

## 6. Vérifier que tout fonctionne

```bash
# Santé de l'API
curl http://localhost:8080/api/health

# Suite de tests fonctionnels de bout en bout (serveur requis sur :8080)
bash tests/endpoints/run_all.sh
```

La suite couvre : utilisateurs, plateformes, objets/dispositifs/paramètres,
règles de paramètres, génération d'alertes et images d'objets.

> Pour repartir d'une base propre avant une exécution complète des tests :
> ```bash
> docker exec geofence-postgis psql -U geofence -d geofence \
>   -c "TRUNCATE TABLE object_images, parameter_measurements, alerts, alert_states, \
>       possible_values, simple_threshold_rules, dynamic_threshold_rules, time_slots, \
>       trend_rules, circle_zone_rules, polygon_zone_rules, predefined_routes, \
>       numeric_parameters, string_parameters, geospatial_parameters, object_parameters, \
>       devices, platform_objects, platforms, subscriptions, users RESTART IDENTITY CASCADE;"
> ```

---

## 7. Base de données & migrations

- Le schéma est entièrement géré par **Flyway** ; Hibernate ne modifie jamais la
  base (`ddl-auto: none`).
- Scripts de migration : `src/main/resources/db/migration/`
  - `V1__baseline.sql` — utilisateurs, abonnements, plateformes, objets, dispositifs, paramètres
  - `V2__parameter_rules.sql` — règles (chaîne, numérique, géospatial / PostGIS)
  - `V3__alerts_and_measurements.sql` — historique de mesures, alertes, état de debounce
  - `V4__object_images.sql` — images des objets

Inspecter la base :

```bash
docker exec -it geofence-postgis psql -U geofence -d geofence
```

---

## 8. Dépannage

| Symptôme | Cause probable | Solution |
|----------|----------------|----------|
| `Port 8080 was already in use` | Une instance tourne déjà | Arrêter l'ancienne (`./start.sh down`) ou le process Java occupant le port |
| L'API ne répond pas après `start.sh` | Build/démarrage en cours | `docker compose logs -f api` |
| Erreur de connexion BD au démarrage | Base pas encore prête | Le `healthcheck` Compose gère l'attente ; sinon relancer |
| Images non servies (404 sur l'URL) | Mauvais `storage-root` / volume | Vérifier `GEOFENCE_IMAGE_STORAGE_ROOT` et le volume `geofence_images` |
| Tests fonctionnels en échec sur 2e exécution | Données résiduelles | Truncate de la base (cf. §6) |

---

## 9. Tests automatisés (JUnit)

```bash
# Tests unitaires + tranches WebFlux (base H2 en mémoire, Flyway désactivé en test)
./mvnw test
```

Le profil de test utilise une base H2 (`create-drop`) et un dossier d'images
temporaire ; aucun conteneur n'est requis pour `./mvnw test`.
