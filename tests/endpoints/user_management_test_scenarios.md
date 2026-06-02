# Spécifications Fonctionnelles et Scénarios de Test — Gestion des Utilisateurs

Ce document définit de manière exhaustive et rigoureuse tous les scénarios de test fonctionnel pour le module de gestion des utilisateurs de l'API **Geofence**. Il sert de référence pour écrire les scripts de test de bout en bout (`.sh` utilisant `curl`).

---

## Modèle de Données et Règles de Gestion
* **`active` (boolean)** : `true` à la création. Devient `false` lors de la suppression logique (Soft Delete).
* **`suspended` (boolean)** : `false` à la création. Indique si le compte est bloqué administrativement.
* **`created_at` / `updated_at` (Instant)** : Horodatages système. Mis à jour automatiquement.
* **Limite des Super-Admins** : La limite globale de comptes `SUPER_ADMIN` actifs et non-supprimés est contrôlée par configuration (par défaut, maximum 1).

---

## Scénarios de Test

### 1. Inscription d'utilisateur (`POST /api/users/register`)

#### Scénario 1.1 : Inscription réussie d'un Développeur ou Particulier
* **Description** : Création d'un compte avec des données valides.
* **Requête** :
  ```bash
  curl -X POST http://localhost:8080/api/users/register \
    -H "Content-Type: application/json" \
    -d '{
      "first_name": "Jean",
      "last_name": "Dupont",
      "email": "jean.dupont@example.com",
      "username": "jdupont",
      "password": "Password123!",
      "role": "DEVELOPER"
    }'
  ```
* **Comportement Attendu** :
  * Code Statut : `200 OK`
  * Body :
    ```json
    {
      "id": "<UUID>",
      "first_name": "Jean",
      "last_name": "Dupont",
      "email": "jean.dupont@example.com",
      "username": "jdupont",
      "role": "DEVELOPER",
      "active": true,
      "suspended": false,
      "created_at": "<Timestamp ISO>",
      "updated_at": "<Timestamp ISO>"
    }
    ```
  * Assertions : `created_at` et `updated_at` doivent être identiques et non nuls.

#### Scénario 1.2 : Inscription réussie du premier Super Administrateur (limite à 1)
* **Description** : Création du premier compte `SUPER_ADMIN`.
* **Requête** :
  ```bash
  curl -X POST http://localhost:8080/api/users/register \
    -H "Content-Type: application/json" \
    -d '{
      "first_name": "Super",
      "last_name": "Admin",
      "email": "admin@geofence.com",
      "username": "admin",
      "password": "AdminPassword123!",
      "role": "SUPER_ADMIN"
    }'
  ```
* **Comportement Attendu** :
  * Code Statut : `200 OK`
  * Body : Contient les informations de l'administrateur créé avec le rôle `SUPER_ADMIN`.

#### Scénario 1.3 : Échec de l'inscription du Super Administrateur (Limite dépassée)
* **Description** : Tentative de création d'un deuxième `SUPER_ADMIN` alors que le premier est déjà actif.
* **Requête** :
  ```bash
  curl -X POST http://localhost:8080/api/users/register \
    -H "Content-Type: application/json" \
    -d '{
      "first_name": "Second",
      "last_name": "Admin",
      "email": "admin2@geofence.com",
      "username": "admin2",
      "password": "AdminPassword123!",
      "role": "SUPER_ADMIN"
    }'
  ```
* **Comportement Attendu** :
  * Code Statut : `409 Conflict`
  * Body :
    ```json
    {
      "error_code": "SUPER_ADMIN_LIMIT_EXCEEDED",
      "message": "Super admin limit reached.",
      "timestamp": "<Timestamp>",
      "path": "/api/users/register"
    }
    ```

#### Scénario 1.4 : Échec de l'inscription — Email déjà utilisé
* **Description** : Tentative d'inscription avec un email déjà existant en base de données.
* **Requête** :
  ```bash
  curl -X POST http://localhost:8080/api/users/register \
    -H "Content-Type: application/json" \
    -d '{
      "first_name": "Jean",
      "last_name": "Dupont",
      "email": "jean.dupont@example.com",
      "username": "autreusername",
      "password": "Password123!",
      "role": "DEVELOPER"
    }'
  ```
* **Comportement Attendu** :
  * Code Statut : `409 Conflict`
  * Body :
    ```json
    {
      "error_code": "USER_ALREADY_EXISTS",
      "message": "Email is already taken.",
      "timestamp": "<Timestamp>",
      "path": "/api/users/register"
    }
    ```

#### Scénario 1.5 : Échec de l'inscription — Username déjà utilisé
* **Description** : Tentative d'inscription avec un nom d'utilisateur déjà existant en base de données.
* **Requête** :
  ```bash
  curl -X POST http://localhost:8080/api/users/register \
    -H "Content-Type: application/json" \
    -d '{
      "first_name": "Jean",
      "last_name": "Dupont",
      "email": "autre.email@example.com",
      "username": "jdupont",
      "password": "Password123!",
      "role": "DEVELOPER"
    }'
  ```
* **Comportement Attendu** :
  * Code Statut : `409 Conflict`
  * Body :
    ```json
    {
      "error_code": "USER_ALREADY_EXISTS",
      "message": "Username is already taken.",
      "timestamp": "<Timestamp>",
      "path": "/api/users/register"
    }
    ```

#### Scénario 1.6 : Échec de l'inscription — Champs invalides / Validation
* **Description** : Corps de requête incomplet ou formats invalides.
* **Requête** :
  ```bash
  curl -X POST http://localhost:8080/api/users/register \
    -H "Content-Type: application/json" \
    -d '{
      "email": "email_invalide",
      "password": ""
    }'
  ```
* **Comportement Attendu** :
  * Code Statut : `400 Bad Request`
  * Body : Contient le code d'erreur `BAD_REQUEST` avec la liste des contraintes violées.

---

### 2. Connexion d'un utilisateur (`POST /api/users/login`)

#### Scénario 2.1 : Authentification réussie
* **Description** : Connexion avec email et mot de passe corrects.
* **Requête** :
  ```bash
  curl -X POST http://localhost:8080/api/users/login \
    -H "Content-Type: application/json" \
    -d '{
      "email": "jean.dupont@example.com",
      "password": "Password123!"
    }'
  ```
* **Comportement Attendu** :
  * Code Statut : `200 OK`
  * Body :
    ```json
    {
      "id": "<UUID>",
      "first_name": "Jean",
      "last_name": "Dupont",
      "email": "jean.dupont@example.com",
      "username": "jdupont",
      "role": "DEVELOPER",
      "active": true,
      "suspended": false,
      "created_at": "<Timestamp ISO>",
      "updated_at": "<Timestamp ISO>"
    }
    ```
  * Assertions : `updated_at` doit être mis à jour (différent de `created_at`).

#### Scénario 2.2 : Échec de la connexion — Mot de passe invalide
* **Description** : Tentative de connexion avec un mauvais mot de passe pour un email existant.
* **Requête** :
  ```bash
  curl -X POST http://localhost:8080/api/users/login \
    -H "Content-Type: application/json" \
    -d '{
      "email": "jean.dupont@example.com",
      "password": "WrongPassword"
    }'
  ```
* **Comportement Attendu** :
  * Code Statut : `401 Unauthorized`
  * Body :
    ```json
    {
      "error_code": "AUTHENTICATION_ERROR",
      "message": "Invalid email or password.",
      "timestamp": "<Timestamp>",
      "path": "/api/users/login"
    }
    ```

#### Scénario 2.3 : Échec de la connexion — Utilisateur inexistant
* **Description** : Connexion avec un email qui n'existe pas dans le système.
* **Requête** :
  ```bash
  curl -X POST http://localhost:8080/api/users/login \
    -H "Content-Type: application/json" \
    -d '{
      "email": "inconnu@example.com",
      "password": "AnyPassword"
    }'
  ```
* **Comportement Attendu** :
  * Code Statut : `401 Unauthorized`
  * Body : Identique au scénario 2.2 (pour des raisons de sécurité, nous ne révélons pas si l'email existe).

#### Scénario 2.4 : Échec de la connexion — Compte suspendu
* **Description** : Tentative de connexion sur un compte marqué comme suspendu (`suspended = true`).
* **Requête** :
  ```bash
  curl -X POST http://localhost:8080/api/users/login \
    -H "Content-Type: application/json" \
    -d '{
      "email": "suspendu.user@example.com",
      "password": "Password123!"
    }'
  ```
* **Comportement Attendu** :
  * Code Statut : `401 Unauthorized`
  * Body :
    ```json
    {
      "error_code": "AUTHENTICATION_ERROR",
      "message": "Account is suspended.",
      "timestamp": "<Timestamp>",
      "path": "/api/users/login"
    }
    ```

#### Scénario 2.5 : Échec de la connexion — Compte inactif (Supprimé)
* **Description** : Connexion sur un compte supprimé logiquement (`active = false`).
* **Requête** :
  ```bash
  curl -X POST http://localhost:8080/api/users/login \
    -H "Content-Type: application/json" \
    -d '{
      "email": "supprime.user@example.com",
      "password": "Password123!"
    }'
  ```
* **Comportement Attendu** :
  * Code Statut : `401 Unauthorized`
  * Body :
    ```json
    {
      "error_code": "AUTHENTICATION_ERROR",
      "message": "Account is inactive.",
      "timestamp": "<Timestamp>",
      "path": "/api/users/login"
    }
    ```

---

### 3. Réinitialisation de mot de passe (`POST /api/users/reset-password`)

#### Scénario 3.1 : Réinitialisation réussie
* **Description** : Changement du mot de passe en fournissant un nom d'utilisateur existant et un nouveau mot de passe valide.
* **Requête** :
  ```bash
  curl -X POST http://localhost:8080/api/users/reset-password \
    -H "Content-Type: application/json" \
    -d '{
      "username": "jdupont",
      "new_password": "NewSecretPassword123!"
    }'
  ```
* **Comportement Attendu** :
  * Code Statut : `204 No Content`
  * Effet : Le mot de passe est mis à jour et `updated_at` est rafraîchi en base de données. L'ancienne connexion avec `"Password123!"` doit désormais renvoyer une erreur 401, tandis que la connexion avec `"NewSecretPassword123!"` doit réussir.

#### Scénario 3.2 : Échec de la réinitialisation — Utilisateur inconnu
* **Description** : Tentative de modification pour un username inexistant.
* **Requête** :
  ```bash
  curl -X POST http://localhost:8080/api/users/reset-password \
    -H "Content-Type: application/json" \
    -d '{
      "username": "usernamemystere",
      "new_password": "NewSecretPassword123!"
    }'
  ```
* **Comportement Attendu** :
  * Code Statut : `404 Not Found`
  * Body :
    ```json
    {
      "error_code": "USER_NOT_FOUND",
      "message": "User not found.",
      "timestamp": "<Timestamp>",
      "path": "/api/users/reset-password"
    }
    ```

---

### 4. Suppression logique d'utilisateur (`DELETE /api/users/{user_id}`)

#### Scénario 4.1 : Suppression réussie
* **Description** : Suppression logique d'un compte utilisateur en fournissant son UUID.
* **Requête** :
  ```bash
  curl -X DELETE http://localhost:8080/api/users/41a7d65b-bf78-43e8-8b9a-4c28fe9a12c8
  ```
* **Comportement Attendu** :
  * Code Statut : `204 No Content`
  * Effet : En base de données, la ligne correspondante passe à `active = false`. Les tentatives d'authentification ultérieures sur ce compte échouent avec une erreur d'inactivité.

#### Scénario 4.2 : Échec de la suppression — Utilisateur inexistant
* **Description** : Tentative de suppression avec un UUID inexistant.
* **Requête** :
  ```bash
  curl -X DELETE http://localhost:8080/api/users/00000000-0000-0000-0000-000000000000
  ```
* **Comportement Attendu** :
  * Code Statut : `404 Not Found`
  * Body :
    ```json
    {
      "error_code": "USER_NOT_FOUND",
      "message": "User not found.",
      "timestamp": "<Timestamp>",
      "path": "/api/users/00000000-0000-0000-0000-000000000000"
    }
    ```
