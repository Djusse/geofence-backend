# Spécifications Fonctionnelles et Scénarios de Test — Gestion des Plateformes

Ce document définit de manière exhaustive et rigoureuse tous les scénarios de test fonctionnel pour le module de gestion des plateformes et webhooks de l'API **Geofence**. Il sert de référence pour écrire le script de test automatisé (`tests/endpoints/test_platform_management.sh`).

---

## Modèle de Données et Règles de Gestion
* **`active` (boolean)** : `true` à la création de la plateforme. Indique si la plateforme est active.
* **webhook `actif` (boolean)** : Indique si le webhook de la plateforme est actif.
* **Limite d'Abonnement** : Le nombre maximum de plateformes qu'un DEVELOPER peut créer est défini par son abonnement actif (`maxPlatforms`). Par défaut à l'inscription, cette limite est de **1**.
* **Accès par Rôle** : Seuls les comptes avec le rôle `DEVELOPER` peuvent créer et gérer des plateformes. Les comptes `INDIVIDUAL` et `SUPER_ADMIN` n'ont pas accès à ce module.

---

## Scénarios de Test

### 1. Gestion des Plateformes (`/api/platforms`)

#### Scénario 1.1 : Échec création plateforme — Rôle invalide (Individual)
* **Description** : Tentative de création d'une plateforme par un utilisateur avec le rôle `INDIVIDUAL`.
* **Requête** :
  ```bash
  curl -X POST http://localhost:8080/api/platforms \
    -H "Content-Type: application/json" \
    -d '{
      "developer_id": "<UUID_INDIVIDUAL>",
      "name": "My Personal Platform",
      "description": "Individual trying to bypass roles"
    }'
  ```
* **Comportement Attendu** :
  * Code Statut : `400 Bad Request` ou `409 Conflict` (Rôle invalide)
  * Body : Contient un message d'erreur indiquant que le rôle n'est pas autorisé.

#### Scénario 1.2 : Création réussie d'une première plateforme (Developer)
* **Description** : Création de la première plateforme avec des données valides pour un developpeur.
* **Requête** :
  ```bash
  curl -X POST http://localhost:8080/api/platforms \
    -H "Content-Type: application/json" \
    -d '{
      "developer_id": "<UUID_DEVELOPER>",
      "name": "Production Platform",
      "description": "Main platform for production geofences"
    }'
  ```
* **Comportement Attendu** :
  * Code Statut : `200 OK`
  * Body :
    ```json
    {
      "id": "<UUID_PLATEFORME>",
      "developer_id": "<UUID_DEVELOPER>",
      "name": "Production Platform",
      "description": "Main platform for production geofences",
      "active": true,
      "created_at": "<Timestamp ISO>",
      "updated_at": "<Timestamp ISO>",
      "webhook": null
    }
    ```

#### Scénario 1.3 : Échec création plateforme — Limite d'abonnement atteinte
* **Description** : Tentative de création d'une deuxième plateforme alors que la limite de l'abonnement par défaut (1 plateforme maximum) est atteinte.
* **Requête** :
  ```bash
  curl -X POST http://localhost:8080/api/platforms \
    -H "Content-Type: application/json" \
    -d '{
      "developer_id": "<UUID_DEVELOPER>",
      "name": "Staging Platform",
      "description": "Staging environment"
    }'
  ```
* **Comportement Attendu** :
  * Code Statut : `409 Conflict`
  * Body :
    ```json
    {
      "error_code": "PLATFORM_LIMIT_EXCEEDED",
      "message": "Platform limit reached for current subscription.",
      "timestamp": "<Timestamp>",
      "path": "/api/platforms"
    }
    ```

#### Scénario 1.4 : Échec création plateforme — Nom en double pour le même développeur
* **Description** : Tentative de création d'une plateforme avec un nom déjà existant pour ce développeur.
* **Requête** :
  ```bash
  curl -X POST http://localhost:8080/api/platforms \
    -H "Content-Type: application/json" \
    -d '{
      "developer_id": "<UUID_DEVELOPER>",
      "name": "Production Platform"
    }'
  ```
* **Comportement Attendu** :
  * Code Statut : `409 Conflict`
  * Body :
    ```json
    {
      "error_code": "PLATFORM_ALREADY_EXISTS",
      "message": "Platform name already exists for this developer."
    }
    ```

#### Scénario 1.5b : Création avec description vide ou absente
* **Description** : Après upgrade, création d'une plateforme sans champ `description`.
* **Attendu** : `200 OK`, `description` null ou chaîne vide.

#### Scénario 1.5 : Mise à niveau de l'abonnement et création réussie d'une deuxième plateforme
* **Description** : Après avoir augmenté la limite via l'achat d'un abonnement développeur supérieur, la création d'une seconde plateforme doit réussir.
* **Requête de mise à niveau** :
  ```bash
  curl -X POST http://localhost:8080/api/users/<UUID_DEVELOPER>/subscription \
    -H "Content-Type: application/json" \
    -d '{
      "name": "Developer Pro",
      "price_per_month": 15.00,
      "duration_days": 30,
      "max_platforms": 3,
      "max_objects_per_platform": 10
    }'
  ```
* **Requête de création de plateforme** :
  ```bash
  curl -X POST http://localhost:8080/api/platforms \
    -H "Content-Type: application/json" \
    -d '{
      "developer_id": "<UUID_DEVELOPER>",
      "name": "Staging Platform"
    }'
  ```
* **Comportement Attendu** :
  * Code Statut : `200 OK`
  * Body : Contient les détails de la plateforme créée avec succès.

---

### 2. Gestion des Webhooks (`/api/platforms/{platform_id}/webhook`)

#### Scénario 2.1 : Configuration d'un Webhook pour une plateforme
* **Description** : Renseignement d'un webhook d'écoute après création de la plateforme.
* **Requête** :
  ```bash
  curl -X POST http://localhost:8080/api/platforms/<UUID_PLATEFORME>/webhook \
    -H "Content-Type: application/json" \
    -d '{
      "url": "https://api.my-service.com/webhook",
      "secret": "my-secure-webhook-secret"
    }'
  ```
* **Comportement Attendu** :
  * Code Statut : `200 OK`
  * Body : La plateforme mise à jour contenant le webhook configuré :
    ```json
    {
      "id": "<UUID_PLATEFORME>",
      "webhook": {
        "url": "https://api.my-service.com/webhook",
        "secret": "my-secure-webhook-secret",
        "active": true,
        "created_at": "<Timestamp>"
      }
    }
    ```

#### Scénario 2.2 : Échec configuration Webhook — URL invalide
* **Description** : Tentative de configuration d'un webhook avec un format d'URL incorrect.
* **Requête** :
  ```bash
  curl -X POST http://localhost:8080/api/platforms/<UUID_PLATEFORME>/webhook \
    -H "Content-Type: application/json" \
    -d '{
      "url": "not-a-valid-url"
    }'
  ```
* **Comportement Attendu** :
  * Code Statut : `400 Bad Request`

#### Scénario 2.3 : Ping de test d'un Webhook
* **Description** : Permet au développeur de tester que son webhook est joignable.
* **Requête** :
  ```bash
  curl -X POST http://localhost:8080/api/platforms/<UUID_PLATEFORME>/webhook/ping
  ```
* **Comportement Attendu** :
  * Code Statut : `200 OK`
  * Body :
    ```json
    {
      "status": "SUCCESS",
      "http_status": 200,
      "message": "Webhook pinged successfully."
    }
    ```

#### Scénario 2.4 : Régénération du secret de Webhook
* **Description** : Génération d'un nouveau secret de signature par l'API.
* **Requête** :
  ```bash
  curl -X POST http://localhost:8080/api/platforms/<UUID_PLATEFORME>/webhook/secret
  ```
* **Comportement Attendu** :
  * Code Statut : `200 OK`
  * Body : Contient les détails du webhook mis à jour avec le nouveau secret généré aléatoirement.

---

### 3. Statistiques & Requêtes transversales

#### Scénario 3.1 : Récupération du résumé Dashboard des plateformes
* **Description** : Récupération des compteurs de plateformes pour le développeur.
* **Requête** :
  ```bash
  curl -X GET http://localhost:8080/api/developers/<UUID_DEVELOPER>/platforms/summary
  ```
* **Comportement Attendu** :
  * Code Statut : `200 OK`
  * Body :
    ```json
    {
      "total_platforms": 3,
      "active_platforms": 3,
      "inactive_platforms": 0,
      "max_platforms_allowed": 5,
      "remaining_slots": 2
    }
    ```
