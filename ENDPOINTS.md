# Référence des endpoints — Yowfencer API (façade historique `/api`)

> ⚠️ **Ce document décrit la façade historique `/api`, pas le contrat public.**
>
> | Surface | Préfixe | Statut | Documentation de référence |
> |---|---|---|---|
> | Façade publique `/v1` | `/v1/**` | **Contrat d'intégration B2B** — stable, destiné aux plateformes tierces | Page `/documentation-api` (export OpenAPI 3.1 + Markdown) |
> | Façade historique | `/api/**` | Interne / compatibilité — **ne pas utiliser** pour une nouvelle intégration | Ce fichier |
>
> Les deux surfaces ne partagent **ni les mêmes chemins, ni les mêmes corps, ni la même
> enveloppe d'erreur**. Points de divergence à connaître avant de migrer :
>
> - **Authentification** — `/v1` accepte un JWT utilisateur (`Authorization: Bearer <jwt>`),
>   une **clé plateforme** (`X-Platform-Api-Key: gf_org_…` ou `Authorization: Bearer gf_org_…`)
>   et une **clé dispositif** (`X-Api-Key: dev_…` ou `?apiKey=dev_…`). La façade `/api` ne
>   connaît que le JWT utilisateur.
> - **Nommage des champs** — `/v1` est en **camelCase** (`parametreId`, `plageDate`,
>   `derniereValeur`, `estLue`, `timestamp`) ; `/api` est en **snake_case** (`parameter_id`,
>   `external_identifier`, …). Un corps `/v1` envoyé à `/api` échoue en `400` sans explication
>   exploitable, et inversement.
> - **Enveloppe d'erreur** — `/v1` renvoie `{ "message", "code", "statut", "details" }` ;
>   `/api` renvoie `ErrorResponse { "error_code", "message", "timestamp", "path" }`.
> - **Pagination** — `/v1` utilise `page` (**1-based**, défaut `1`) + `limite` et renvoie
>   `{ elements, total, page, limite, totalPages, aSuivant, aPrecedent }` ; `/api` utilise
>   `page` (**0-based**, défaut `0`) + `size` (défaut `20`). Réutiliser un `page` 0-based sur
>   `/v1` renvoie donc silencieusement la 1re page au lieu de la 1re page *suivante*.
> - **Instanciation B2B** (`POST /v1/instances`), **templates** (`/v1/plateforme/templates`),
>   **clés API** (`/v1/plateforme/cles-api`), **export** (`/v1/export/mesures`) et
>   **rapports** (`/v1/rapports/**`) **n'existent que sur `/v1`**.
>
> Les sections qui suivent sont conservées pour la maintenance interne de la façade `/api`.

Base : `http://localhost:8080`. Tous les corps JSON de la façade `/api` utilisent le **snake_case**.
Documentation interactive : `/swagger-ui.html` — schéma OpenAPI : `/v3/api-docs`.

Conventions (façade `/api` uniquement) :
- Les identifiants de chemin sont des UUID.
- Les erreurs renvoient un corps `ErrorResponse` : `{ "error_code", "message", "timestamp", "path" }`.
- Codes d'erreur fréquents : `400 BAD_REQUEST` (validation), `404 *_NOT_FOUND`,
  `409 INACTIVE_RESOURCE` / `*_LIMIT_EXCEEDED` / `*_ALREADY_EXISTS`.

---

## Sommaire

1. [Santé](#1-santé)
2. [Utilisateurs](#2-utilisateurs)
3. [Abonnements](#3-abonnements)
4. [Plateformes & Webhooks](#4-plateformes--webhooks)
5. [Objets](#5-objets)
6. [Images des objets](#6-images-des-objets)
7. [Dispositifs](#7-dispositifs)
8. [Paramètres](#8-paramètres)
9. [Règles — paramètre CHAÎNE](#9-règles--paramètre-chaîne)
10. [Règles — paramètre NUMÉRIQUE](#10-règles--paramètre-numérique)
11. [Règles — paramètre GÉOSPATIAL](#11-règles--paramètre-géospatial)
12. [Ingestion de mesures](#12-ingestion-de-mesures)
13. [Alertes](#13-alertes)

---

## 1. Santé

### `GET /api/health`
- **Rôle** : état de santé de l'application.
- **Entrée** : aucune.
- **Sortie** : `200` `{ "status": "UP" }` (le code HTTP reflète l'état de santé).

---

## 2. Utilisateurs

Préfixe : `/api/users`

### `POST /api/users/register`
- **Rôle** : créer un compte (super-admin, développeur ou particulier).
- **Entrée** : `{ "first_name", "last_name", "email", "username", "password", "role" }`
  où `role` ∈ `SUPER_ADMIN | DEVELOPER | INDIVIDUAL`.
- **Sortie** : `200` `UserResponse` `{ id, first_name, last_name, email, username, role, active, suspended, created_at, updated_at }`.

### `POST /api/users/login`
- **Rôle** : authentifier un utilisateur par email + mot de passe.
- **Entrée** : `{ "email", "password" }`.
- **Sortie** : `200` `UserResponse`. Erreur `401 AUTHENTICATION_ERROR` si invalide/inactif/suspendu.

### `POST /api/users/reset-password`
- **Rôle** : réinitialiser le mot de passe d'un utilisateur.
- **Entrée** : `{ "username", "new_password" }`.
- **Sortie** : `204` sans corps.

### `DELETE /api/users/{user_id}`
- **Rôle** : supprimer un compte.
- **Entrée** : `user_id` en chemin.
- **Sortie** : `204` sans corps.

---

## 3. Abonnements

Préfixe : `/api/users`

### `GET /api/users/{user_id}/subscription`
- **Rôle** : récupérer l'abonnement actif d'un utilisateur.
- **Entrée** : `user_id` en chemin.
- **Sortie** : `200` `SubscriptionResponse` `{ id, user_id, type, name, price_per_month, active, expiration_date, created_at, updated_at, max_objects, max_platforms, max_objects_per_platform }`. `404 ACTIVE_SUBSCRIPTION_NOT_FOUND` sinon.

### `POST /api/users/{user_id}/subscription`
- **Rôle** : souscrire un abonnement (les champs requis dépendent du rôle).
- **Entrée** : `{ "name", "price_per_month", "duration_days", "max_objects" (particulier), "max_platforms" (développeur), "max_objects_per_platform" (développeur) }`. Valeurs par défaut appliquées si omises (`duration_days=30`, etc.).
- **Sortie** : `200` `SubscriptionResponse`.

---

## 4. Plateformes & Webhooks

Préfixe : `/api`

### `POST /api/platforms`
- **Rôle** : créer une plateforme pour un développeur.
- **Entrée** : `{ "developer_id", "name", "description" }`.
- **Sortie** : `200` `PlatformResponse` `{ id, developer_id, name, description, active, created_at, updated_at, webhook }`.

### `PUT /api/platforms/{id}`
- **Rôle** : mettre à jour la description.
- **Entrée** : `{ "description" }`.
- **Sortie** : `200` `PlatformResponse`.

### `PUT /api/platforms/{id}/activate` · `PUT /api/platforms/{id}/deactivate`
- **Rôle** : activer / désactiver une plateforme.
- **Entrée** : `id` en chemin.
- **Sortie** : `200` `PlatformResponse`.

### `GET /api/platforms/{id}`
- **Rôle** : récupérer une plateforme par identifiant.
- **Sortie** : `200` `PlatformResponse` ou `404`.

### `GET /api/platforms`
- **Rôle** : lister les plateformes (toutes, ou filtrées par développeur).
- **Entrée** : query optionnel `developer_id`.
- **Sortie** : `200` `PlatformResponse[]`.

### `POST /api/platforms/{id}/webhook`
- **Rôle** : configurer le webhook de notification.
- **Entrée** : `{ "url", "secret" (optionnel) }`.
- **Sortie** : `200` `PlatformResponse` (champ `webhook` rempli).

### `PUT /api/platforms/{id}/webhook/toggle`
- **Rôle** : activer/désactiver le webhook.
- **Entrée** : query `active` (booléen).
- **Sortie** : `200` `PlatformResponse`.

### `POST /api/platforms/{id}/webhook/secret`
- **Rôle** : régénérer le secret HMAC du webhook.
- **Sortie** : `200` `PlatformResponse`.

### `POST /api/platforms/{id}/webhook/ping`
- **Rôle** : tester l'accessibilité du webhook.
- **Sortie** : `200` `WebhookPingResult` (résultat du test).

### `GET /api/developers/{developerId}/platforms/summary`
- **Rôle** : compteurs de plateformes pour un développeur.
- **Sortie** : `200` `{ total_platforms, active_platforms, inactive_platforms, max_platforms_allowed, remaining_slots }`.

---

## 5. Objets

Préfixe : `/api/platforms/{platformId}/objects`

### `POST .../objects`
- **Rôle** : enregistrer un objet (la plateforme doit être active).
- **Entrée** : `{ "name", "external_identifier" (UUID) }`.
- **Sortie** : `200` `PlatformObjectResponse` `{ id, platform_id, name, external_identifier, active, created_at, updated_at }`. Erreurs : `409 OBJECT_ALREADY_EXISTS`, `409 OBJECT_LIMIT_EXCEEDED`, `409 INACTIVE_RESOURCE`.

### `GET .../objects`
- **Rôle** : lister les objets de la plateforme.
- **Sortie** : `200` `PlatformObjectResponse[]`.

### `GET .../objects/summary`
- **Rôle** : compteurs d'objets.
- **Sortie** : `200` `{ total_objects, active_objects, inactive_objects, max_objects_allowed, remaining_slots }`.

### `GET .../objects/by-identifier/{externalIdentifier}`
- **Rôle** : retrouver un objet par son identifiant externe.
- **Sortie** : `200` `PlatformObjectResponse` ou `404`.

### `GET .../objects/{objectId}`
- **Rôle** : récupérer un objet par identifiant interne.
- **Sortie** : `200` `PlatformObjectResponse` ou `404`.

### `PUT .../objects/{objectId}`
- **Rôle** : renommer un objet.
- **Entrée** : `{ "name" }`.
- **Sortie** : `200` `PlatformObjectResponse`.

### `PUT .../objects/{objectId}/activate` · `PUT .../objects/{objectId}/deactivate`
- **Rôle** : activer / désactiver l'objet.
- **Sortie** : `200` `PlatformObjectResponse`.

### `DELETE .../objects/{objectId}`
- **Rôle** : supprimer l'objet (purge en cascade ses images, paramètres, etc.).
- **Sortie** : `204` sans corps.

---

## 6. Images des objets

Préfixe : `/api/platforms/{platformId}/objects/{objectId}/images`
Contraintes : 0 à **10** images par objet, **10 Mo** max, tout type `image/*`.

### `POST .../images`
- **Rôle** : téléverser une image (objet actif requis).
- **Entrée** : `multipart/form-data`, champ **`file`** (le fichier image).
- **Sortie** : `201` `ObjectImageResponse` `{ id, object_id, file_name, url, content_type, size_bytes, position, created_at }`.
- **Erreurs** : `415 UNSUPPORTED_IMAGE_TYPE`, `413 IMAGE_TOO_LARGE`, `409 IMAGE_LIMIT_EXCEEDED`, `409 INACTIVE_RESOURCE`, `404 OBJECT_NOT_FOUND`.

### `GET .../images`
- **Rôle** : lister les images d'un objet (triées par `position`).
- **Sortie** : `200` `ObjectImageResponse[]`.

### `GET .../images/{imageId}`
- **Rôle** : métadonnées d'une image.
- **Sortie** : `200` `ObjectImageResponse` ou `404 IMAGE_NOT_FOUND`.

### `DELETE .../images/{imageId}`
- **Rôle** : supprimer une image (métadonnées + fichier).
- **Sortie** : `204` sans corps.

### `GET {url}` (handler statique)
- **Rôle** : servir le binaire de l'image directement depuis le disque (préfixe `/media/object-images/...`). L'`url` est fournie par les réponses ci-dessus.
- **Sortie** : `200` avec le contenu binaire de l'image.

---

## 7. Dispositifs

Préfixe : `/api/platforms/{platformId}/objects/{objectId}/devices`

### `POST .../devices`
- **Rôle** : enregistrer un dispositif sur un objet (objet actif requis).
- **Entrée** : `{ "name" }`.
- **Sortie** : `200` `DeviceResponse` `{ id, object_id, name, active, created_at, updated_at }`.

### `GET .../devices`
- **Rôle** : lister les dispositifs d'un objet.
- **Sortie** : `200` `DeviceResponse[]`.

### `GET .../devices/{deviceId}`
- **Rôle** : récupérer un dispositif.
- **Sortie** : `200` `DeviceResponse` ou `404`.

### `PUT .../devices/{deviceId}`
- **Rôle** : renommer un dispositif.
- **Entrée** : `{ "name" }`.
- **Sortie** : `200` `DeviceResponse`.

### `PUT .../devices/{deviceId}/activate` · `PUT .../devices/{deviceId}/deactivate`
- **Rôle** : activer / désactiver le dispositif.
- **Sortie** : `200` `DeviceResponse`.

---

## 8. Paramètres

Préfixe : `/api/platforms/{platformId}/objects/{objectId}/parameters`
`last_value` est une chaîne (souvent un JSON sérialisé du dernier relevé).

### `POST .../parameters/numeric` · `.../string` · `.../geospatial`
- **Rôle** : créer un paramètre typé (objet actif requis).
- **Entrée** :
  - **numeric** : `{ "name", "last_value", "storage_precision" }` — `storage_precision` obligatoire mais sans effet : toutes les mesures reçues sont enregistrées dans l'historique.
  - **string** / **geospatial** : `{ "name", "last_value" }`.
- **Sortie** : `200` `ParameterResponse` `{ id, object_id, name, last_value, parameter_type, storage_precision?, created_at, updated_at }` où `parameter_type` ∈ `NUMERIC | STRING | GEOSPATIAL` (`storage_precision` présent uniquement pour `NUMERIC`).

### `GET .../parameters`
- **Rôle** : lister les paramètres d'un objet, filtrable par type.
- **Entrée** : query optionnel `type` ∈ `NUMERIC | STRING | GEOSPATIAL`.
- **Sortie** : `200` `ParameterResponse[]`.

### `GET .../parameters/{parameterId}`
- **Rôle** : récupérer un paramètre.
- **Sortie** : `200` `ParameterResponse` ou `404`.

### `PUT .../parameters/{parameterId}/name`
- **Rôle** : renommer un paramètre.
- **Entrée** : `{ "name" }`.
- **Sortie** : `200` `ParameterResponse`.

### `PUT .../parameters/{parameterId}/value`
- **Rôle** : mettre à jour la dernière valeur.
- **Entrée** : `{ "last_value" }`.
- **Sortie** : `200` `ParameterResponse`.

---

## 9. Règles — paramètre CHAÎNE

Préfixe : `/api/platforms/{platformId}/objects/{objectId}/parameters/{parameterId}/possible-values`
Un paramètre CHAÎNE définit une liste de valeurs possibles ; certaines déclenchent une alerte.

### `GET .../possible-values`
- **Rôle** : lister les valeurs possibles.
- **Sortie** : `200` `PossibleValueResponse[]` `{ id, parameter_id, value, triggers_alert, created_at }`.

### `POST .../possible-values`
- **Rôle** : ajouter une valeur possible.
- **Entrée** : `{ "value", "triggers_alert" (optionnel, défaut false) }`.
- **Sortie** : `200` `PossibleValueResponse`. `409 POSSIBLE_VALUE_ALREADY_EXISTS` si doublon.

### `PUT .../possible-values`
- **Rôle** : remplacer l'ensemble des valeurs possibles.
- **Entrée** : `{ "values": [ { "value", "triggers_alert" }, ... ] }`.
- **Sortie** : `200` `PossibleValueResponse[]`.

### `PUT .../possible-values/{valueId}`
- **Rôle** : modifier une valeur possible.
- **Entrée** : `{ "value", "triggers_alert" }` (champs optionnels).
- **Sortie** : `200` `PossibleValueResponse`.

### `DELETE .../possible-values/{valueId}`
- **Rôle** : supprimer une valeur possible.
- **Sortie** : `204` sans corps.

---

## 10. Règles — paramètre NUMÉRIQUE

Préfixe : `/api/platforms/{platformId}/objects/{objectId}/parameters/{parameterId}/numeric-rules`
Un paramètre numérique porte **un seul** type de règle à la fois (simple, dynamique ou tendance).

### `GET .../numeric-rules`
- **Rôle** : récupérer la configuration de règle courante.
- **Sortie** : `200` `NumericRuleResponse` `{ rule_type, simple_threshold, dynamic_threshold, trend }` (les champs non concernés sont `null`).

### `PUT .../numeric-rules/simple`
- **Rôle** : définir un seuil simple `[min, max]`.
- **Entrée** : `{ "min_threshold", "max_threshold", "alert_if_below", "alert_if_above" }`.
- **Sortie** : `200` `NumericRuleResponse` (`rule_type="SIMPLE"`).

### `PUT .../numeric-rules/dynamic`
- **Rôle** : définir des seuils par plages horaires.
- **Entrée** : `{ "time_slots": [ { "start_time" (HH:mm), "end_time" (HH:mm), "min_threshold", "max_threshold", "alert_if_below", "alert_if_above" }, ... ] }`.
- **Sortie** : `200` `NumericRuleResponse` (`rule_type="DYNAMIC"`).

### `PUT .../numeric-rules/trend`
- **Rôle** : définir une règle de tendance (variation anormale).
- **Entrée** : `{ "trend_type" (DROP | RISE | VARIATION), "percentage", "duration_minutes" }`.
- **Sortie** : `200` `NumericRuleResponse` (`rule_type="TREND"`).

### `DELETE .../numeric-rules`
- **Rôle** : supprimer toutes les règles numériques du paramètre.
- **Sortie** : `204` sans corps.

---

## 11. Règles — paramètre GÉOSPATIAL

Préfixe : `/api/platforms/{platformId}/objects/{objectId}/parameters/{parameterId}/geospatial-rules`
Géométries au format **GeoJSON**. `zone_rule_type` ∈ `NO_EXIT | NO_ENTRY`.

### `GET .../geospatial-rules`
- **Rôle** : récupérer la configuration géospatiale courante.
- **Sortie** : `200` `GeospatialRuleResponse` `{ circle_zone, polygon_zone, route }` (les champs non configurés sont `null`).

### `PUT .../geospatial-rules/circle`
- **Rôle** : définir une zone circulaire.
- **Entrée** : `{ "center" (GeoJSON Point), "radius_meters", "zone_rule_type" }`.
- **Sortie** : `200` `GeospatialRuleResponse` (champ `circle_zone`).

### `PUT .../geospatial-rules/polygon`
- **Rôle** : définir une zone polygonale.
- **Entrée** : `{ "area" (GeoJSON Polygon), "zone_rule_type" }`.
- **Sortie** : `200` `GeospatialRuleResponse` (champ `polygon_zone`).

### `PUT .../geospatial-rules/route`
- **Rôle** : définir un itinéraire prédéfini avec tolérance.
- **Entrée** : `{ "name", "path" (GeoJSON LineString), "tolerance_meters", "active" (optionnel) }`.
- **Sortie** : `200` `GeospatialRuleResponse` (champ `route`).

### `DELETE .../geospatial-rules/circle` · `.../polygon` · `.../route`
- **Rôle** : supprimer la règle correspondante.
- **Sortie** : `204` sans corps.

---

## 12. Ingestion de mesures

### `POST /api/objects/{objectId}/measures`
- **Rôle** : recevoir les relevés d'un dispositif. Chaque valeur est historisée, met
  à jour la `last_value` du paramètre, est évaluée contre les règles, et peut lever des alertes.
- **Entrée** :
  - Corps JSON : un dictionnaire `nom_du_paramètre → valeur`. La valeur peut être un
    nombre, une chaîne, ou un point géospatial (`{ "lat", "lng" }` ou GeoJSON Point), selon le type du paramètre.
  - Query optionnel `recordedAt` (ISO-8601) ; par défaut l'instant courant.
  - Exemple : `{ "temperature": 23.5, "engine_state": "EN_PANNE", "position": { "lat": 3.86, "lng": 11.52 } }`
- **Sortie** : `202 Accepted` `IngestMeasurementResponse` `{ object_id, accepted, stored, aggregated, skipped_storage: [ { name, reason } ], ignored: [ { name, reason } ], alerts_raised, recorded_at }`. Les paramètres acceptés mettent toujours à jour `last_value` et déclenchent l’évaluation des règles ; seuls ceux listés dans `stored` / `aggregated` modifient l’historique (`aggregated` = même valeur STRING que la dernière ligne, `occurrence_count` incrémenté).

---

## 13. Alertes

Les alertes générées sont consultables avec filtres et gestion lu/non-lu.
`status` ∈ `UNREAD | READ`, `severity` ∈ `INFO | WARNING | CRITICAL`,
`channel` ∈ `WEBHOOK | EMAIL | NONE`, `owner_type` ∈ `DEVELOPER | INDIVIDUAL`.

### `GET /api/alerts`
- **Rôle** : lister les alertes filtrées et paginées.
- **Entrée** (query, tous optionnels) : `platformId`, `ownerUserId`, `ownerType`, `objectId`, `parameterId`, `status`, `ruleType`, `severity`, `channel`, `from` (ISO), `to` (ISO), `page` (défaut 0), `size` (défaut 20).
- **Sortie** : `200` `AlertResponse[]` `{ id, objectId, externalIdentifier, parameterId, parameterName, parameterType, platformId, ownerUserId, ownerType, ruleType, severity, triggeringValue, message, status, notificationChannel, notificationStatus, deliveryAttempts, createdAt, readAt, notifiedAt }`.

### `GET /api/alerts/summary`
- **Rôle** : compteurs agrégés d'alertes.
- **Entrée** (query optionnels) : `platformId`, `ownerUserId`, `ownerType`, `objectId`, `parameterId`, `ruleType`, `severity`.
- **Sortie** : `200` `{ total, unread, read }`.

### `GET /api/alerts/{alertId}`
- **Rôle** : récupérer une alerte.
- **Sortie** : `200` `AlertResponse` ou `404 ALERT_NOT_FOUND`.

### `POST /api/alerts/{alertId}/read` · `POST /api/alerts/{alertId}/unread`
- **Rôle** : marquer une alerte comme lue / non lue.
- **Sortie** : `200` `AlertResponse`.

### `POST /api/alerts/read-all`
- **Rôle** : marquer toutes les alertes correspondant au filtre comme lues.
- **Entrée** (query optionnels) : `platformId`, `ownerUserId`, `ownerType`, `objectId`, `parameterId`.
- **Sortie** : `200` `{ "updated": <nombre> }`.

### `DELETE /api/alerts/{alertId}`
- **Rôle** : supprimer une alerte.
- **Sortie** : `204` sans corps.

### Routes de commodité (scopées)

| Endpoint | Rôle | Sortie |
|----------|------|--------|
| `GET /api/platforms/{platformId}/alerts` | Alertes d'une plateforme | `AlertResponse[]` |
| `GET /api/developers/{developerId}/alerts` | Alertes d'un développeur (propriétaire) | `AlertResponse[]` |
| `GET /api/individuals/{individualId}/alerts` | Alertes d'un particulier (propriétaire) | `AlertResponse[]` |

Chacune accepte les query `status`, `page`, `size`.

---

## 14. Rapports & Export (façade `/v1`)

Ces endpoints sont exposés sous le préfixe `/v1` et utilisent l'authentification JWT du frontend.

### `POST /v1/rapports/generer`
- **Rôle** : générer un rapport à la demande.
- **Entrée** : `{ "portee", "plageDate": { "debut", "fin" }, "titre"?, "parametreIds"[]?, "objetIds"[]?, "inclureStatistiques"?, "inclureSeries"?, "inclureAlertes"? }`
- **Portées autorisées par rôle** :
  - `INDIVIDUAL` → `"utilisateur"`, `"objet"`
  - `DEVELOPER` (AdminPlateforme) → `"plateforme"` **uniquement** — les portées `"utilisateur"` et `"objet"` sont refusées avec `400`
  - `SUPER_ADMIN` → `"plateforme"`, `"global"`
- **Sortie** : `200` `RapportGenereV1`.

### `GET /v1/rapports/planifies`
- **Rôle** : lister les rapports planifiés de l'utilisateur connecté.
- **Sortie** : `200` `RapportPlanifieV1[]`.

### `POST /v1/rapports/planifies`
- **Rôle** : créer un rapport planifié.
- **Entrée** : `{ "titre", "portee", "frequence" ∈ quotidien|hebdomadaire|mensuel, "format" ∈ csv|json, "emailDestinataire" }`
- **Portée** : soumise aux mêmes restrictions que `generer` selon le rôle.
- **Sortie** : `201` `RapportPlanifieV1`.

### `PATCH /v1/rapports/planifies/{reportId}`
- **Rôle** : modifier un rapport planifié (champs partiels acceptés).
- **Sortie** : `200` `RapportPlanifieV1`.

### `DELETE /v1/rapports/planifies/{reportId}`
- **Rôle** : supprimer un rapport planifié.
- **Sortie** : `204` sans corps.

### `POST /v1/export/mesures`
- **Rôle** : exporter des mesures brutes.
- **Entrée** : `{ "parametreIds"[], "plageDate": { "debut", "fin" }, "objetIds"[]?, "format"?, "limite"?, "echantillonnage"? }`
- **Accès** : `INDIVIDUAL` et `DEVELOPER`. Les `SUPER_ADMIN` n'ont pas accès à cet endpoint.
- **Sortie** : `200` `ResultatExportV1` `{ mesures[], total, tronque, limiteAppliquee }`.

### `GET /v1/plateforme/statistiques`
- **Rôle** : statistiques agrégées de la plateforme (objets, mesures du jour, alertes du jour, appareils actifs/inactifs, tendances 7j).
- **Accès** : `DEVELOPER` uniquement.
- **Sortie** : `200` `StatistiquesOrganisationV1`.
