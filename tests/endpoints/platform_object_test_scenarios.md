# Spécifications Fonctionnelles et Scénarios de Test — Objets, Dispositifs et Paramètres de Plateforme

Ce document définit de manière exhaustive et rigoureuse tous les scénarios de test fonctionnel pour le module **objets de plateforme**, **dispositifs** et **paramètres** de l'API **Geofence**. Il sert de référence pour le script automatisé `tests/endpoints/test_platform_object_management.sh`.

---

## Modèle de Données et Règles de Gestion

### PlatformObject (objet)
| Champ | Description |
|-------|-------------|
| `id` | UUID interne généré par l'API (identifiant REST) |
| `platform_id` | UUID de la plateforme propriétaire |
| `name` | Nom lisible de l'objet (obligatoire, non vide) |
| `external_identifier` | UUID fourni par la plateforme cliente (≠ `id`) ; unique par plateforme |
| `active` | `true` à la création |
| `created_at` / `updated_at` | Horodatages système |

### Device (dispositif)
| Champ | Description |
|-------|-------------|
| `id` | UUID interne API |
| `object_id` | UUID de l'objet parent |
| `name` | Nom du dispositif (obligatoire) |
| `active` | `true` à la création |
| `created_at` / `updated_at` | Horodatages système |

### ObjectParameter (paramètre)
| Champ | Description |
|-------|-------------|
| `id` | UUID interne API |
| `object_id` | UUID de l'objet parent |
| `name` | Nom du paramètre (obligatoire) |
| `last_value` | Dernière valeur au format JSON (chaîne, obligatoire à la création) |
| `parameter_type` | `NUMERIC`, `STRING` ou `GEOSPATIAL` |
| `created_at` / `updated_at` | Horodatages système |

### Règles métier
* **Plateforme active** : impossible d'enregistrer un objet sur une plateforme `active: false`.
* **Objet actif** : impossible d'enregistrer un dispositif ou un paramètre sur un objet `active: false`.
* **Quota objets** : `max_objects_per_platform` de l'abonnement développeur actif (défaut à l'inscription : **5**).
* **Unicité** : un `external_identifier` ne peut exister qu'une seule fois par plateforme.
* **Isolation** : toute opération sur un objet/dispositif/paramètre vérifie l'appartenance à la plateforme et à l'objet indiqués dans l'URL.
* **Paramètres multiples** : un objet peut avoir plusieurs paramètres du même type.
* **Tables séparées** : chaque type de paramètre est persisté dans sa propre table (`numeric_parameters`, `string_parameters`, `geospatial_parameters`).

---

## Scénarios de Test

### 0. Prérequis (préparation des données de test)

#### Scénario 0.1 : Création d'un compte DEVELOPER
* **Requête** : `POST /api/users/register` avec `"role": "DEVELOPER"`.
* **Attendu** : `200 OK`, abonnement par défaut (`max_objects_per_platform: 5`).

#### Scénario 0.2 : Création d'une plateforme active
* **Requête** : `POST /api/platforms` avec `developer_id`, `name`, `description`.
* **Attendu** : `200 OK`, `active: true`, conserver `<UUID_PLATEFORME>`.

#### Scénario 0.3 : (Optionnel) Upgrade abonnement pour tests de quota élevé
* **Requête** : `POST /api/users/{developer_id}/subscription` avec `max_objects_per_platform: 10`.
* **Attendu** : `200 OK`.

---

### 1. Enregistrement d'objets (`POST /api/platforms/{platform_id}/objects`)

#### Scénario 1.1 : Enregistrement réussi du premier objet
* **Description** : Création avec nom et `external_identifier` valides.
* **Requête** :
  ```bash
  curl -X POST http://localhost:8080/api/platforms/<UUID_PLATEFORME>/objects \
    -H "Content-Type: application/json" \
    -d '{
      "name": "Fleet Truck 01",
      "external_identifier": "<UUID_EXTERNE_1>"
    }'
  ```
* **Attendu** :
  * Code : `200 OK`
  * Body :
    ```json
    {
      "id": "<UUID_API_OBJET>",
      "platform_id": "<UUID_PLATEFORME>",
      "name": "Fleet Truck 01",
      "external_identifier": "<UUID_EXTERNE_1>",
      "active": true,
      "created_at": "<ISO>",
      "updated_at": "<ISO>"
    }
    ```
  * Assertions : `id` ≠ `external_identifier` ; les deux UUID sont non nuls.

#### Scénario 1.2 : Enregistrement réussi d'un second objet (même plateforme)
* **Description** : Vérifier qu'une plateforme peut avoir plusieurs objets sous le quota.
* **Attendu** : `200 OK`, `external_identifier` différent du premier.

#### Scénario 1.3 : Échec — Plateforme inexistante
* **Requête** : `POST /api/platforms/00000000-0000-0000-0000-000000000000/objects`
* **Attendu** :
  * Code : `404 Not Found`
  * `error_code`: `PLATFORM_NOT_FOUND`

#### Scénario 1.4 : Échec — Plateforme inactive
* **Description** : Désactiver la plateforme (`PUT .../deactivate`), puis tenter l'enregistrement.
* **Attendu** :
  * Code : `409 Conflict`
  * `error_code`: `INACTIVE_RESOURCE`
  * Message mentionnant plateforme inactive.
* **Post-condition** : Réactiver la plateforme pour la suite des tests.

#### Scénario 1.5 : Échec — Identifiant externe déjà utilisé sur la plateforme
* **Description** : Réutiliser le même `external_identifier` qu'en 1.1.
* **Attendu** :
  * Code : `409 Conflict`
  * `error_code`: `OBJECT_ALREADY_EXISTS`

#### Scénario 1.6 : Échec — Quota d'objets atteint (`max_objects_per_platform`)
* **Description** : Créer des objets jusqu'à atteindre la limite (5 par défaut), puis tenter un objet supplémentaire.
* **Attendu** :
  * Code : `409 Conflict`
  * `error_code`: `OBJECT_LIMIT_EXCEEDED`

#### Scénario 1.7 : Échec — Nom manquant ou vide
* **Requêtes** :
  * Body sans champ `name` → `400`
  * `"name": ""` → `400`
* **Attendu** : `400 Bad Request`, `error_code`: `BAD_REQUEST`

#### Scénario 1.8 : Échec — `external_identifier` manquant
* **Requête** : Body sans `external_identifier`.
* **Attendu** : `400 Bad Request` (validation Jakarta).

#### Scénario 1.9 : Échec — Abonnement développeur absent ou expiré
* **Description** : Souscription avec `duration_days: -1`, puis tentative d'enregistrement d'objet.
* **Attendu** : `404 Not Found`, `error_code`: `ACTIVE_SUBSCRIPTION_NOT_FOUND`
* **Automatisé** : `test_platform_object_management.sh` (test 1.9)

---

### 2. Consultation d'objets

#### Scénario 2.1 : Liste des objets d'une plateforme (`GET /api/platforms/{platform_id}/objects`)
* **Attendu** : `200 OK`, tableau JSON ; longueur ≥ 1 après créations.

#### Scénario 2.2 : Liste vide sur plateforme sans objet
* **Description** : Nouvelle plateforme sans objet enregistré.
* **Attendu** : `200 OK`, `[]`.
* **Automatisé** : `test_platform_object_management.sh` (test 2.0)

#### Scénario 2.3 : Échec liste — Plateforme inexistante
* **Attendu** : `404`, `PLATFORM_NOT_FOUND`

#### Scénario 2.4 : Récupération par ID API (`GET .../objects/{object_id}`)
* **Attendu** : `200 OK`, champs cohérents avec la création.

#### Scénario 2.5 : Échec GET par ID — Objet inexistant
* **Attendu** : `404 Not Found` (corps vide ou sans ressource).

#### Scénario 2.6 : Échec GET par ID — Objet d'une autre plateforme
* **Description** : Utiliser `object_id` valide mais `platform_id` d'une autre plateforme dans l'URL.
* **Attendu** : `404 Not Found`

#### Scénario 2.7 : Récupération par identifiant externe (`GET .../objects/by-identifier/{external_identifier}`)
* **Attendu** : `200 OK`, `external_identifier` correspondant.

#### Scénario 2.8 : Échec GET by-identifier — Identifiant inconnu
* **Attendu** : `404 Not Found`

#### Scénario 2.9 : Résumé / dashboard objets (`GET .../objects/summary`)
* **Attendu** :
  ```json
  {
    "total_objects": <n>,
    "active_objects": <a>,
    "inactive_objects": <i>,
    "max_objects_allowed": 5,
    "remaining_slots": <max - total>
  }
  ```
* **Assertions** : `total_objects = active_objects + inactive_objects` ; `remaining_slots = max_objects_allowed - total_objects` (≥ 0).

#### Scénario 2.10 : Échec summary — Plateforme inexistante
* **Attendu** : `404`, `PLATFORM_NOT_FOUND`

---

### 3. Mise à jour et cycle de vie des objets

#### Scénario 3.1 : Mise à jour du nom (`PUT .../objects/{object_id}`)
* **Requête** : `{ "name": "Fleet Truck 01 Renamed" }`
* **Attendu** : `200 OK`, `name` mis à jour, `updated_at` ≥ précédent.

#### Scénario 3.2 : Échec mise à jour — Nom vide
* **Attendu** : `400 Bad Request`

#### Scénario 3.3 : Échec mise à jour — Objet inexistant
* **Attendu** : `404`, `OBJECT_NOT_FOUND`

#### Scénario 3.4 : Échec mise à jour — Mauvaise plateforme dans l'URL
* **Attendu** : `404`, `OBJECT_NOT_FOUND`

#### Scénario 3.5 : Désactivation d'un objet (`PUT .../objects/{object_id}/deactivate`)
* **Attendu** : `200 OK`, `active: false`

#### Scénario 3.6 : Réactivation d'un objet (`PUT .../objects/{object_id}/activate`)
* **Attendu** : `200 OK`, `active: true`

#### Scénario 3.7 : Échec activate/deactivate — Objet inexistant
* **Attendu** : `404`, `OBJECT_NOT_FOUND`

#### Scénario 3.8 : Suppression d'un objet (`DELETE .../objects/{object_id}`)
* **Attendu** : `204 No Content`

#### Scénario 3.9 : Échec DELETE — Objet déjà supprimé
* **Attendu** : `404`, `OBJECT_NOT_FOUND`

#### Scénario 3.10 : GET après suppression
* **Attendu** : `404 Not Found`

#### Scénario 3.11 : Impact summary après désactivation d'un objet
* **Description** : Désactiver un objet, vérifier `active_objects` / `inactive_objects` dans le summary.
* **Attendu** : Compteurs mis à jour.

---

### 4. Dispositifs (`/api/platforms/{platform_id}/objects/{object_id}/devices`)

#### Scénario 4.1 : Enregistrement réussi d'un dispositif
* **Requête** :
  ```bash
  curl -X POST .../devices \
    -H "Content-Type: application/json" \
    -d '{ "name": "GPS Tracker A1" }'
  ```
* **Attendu** : `200 OK`, `active: true`, `object_id` = objet parent.

#### Scénario 4.2 : Enregistrement de plusieurs dispositifs sur le même objet
* **Attendu** : Chaque création `200 OK`, `id` distincts.

#### Scénario 4.3 : Échec — Objet inexistant
* **Attendu** : `404`, `OBJECT_NOT_FOUND`

#### Scénario 4.4 : Échec — Objet d'une autre plateforme (mauvais `platform_id` dans l'URL)
* **Attendu** : `404`, `OBJECT_NOT_FOUND`

#### Scénario 4.5 : Échec — Objet inactif
* **Description** : Désactiver l'objet, tenter `POST .../devices`.
* **Attendu** : `409 Conflict`, `INACTIVE_RESOURCE`
* **Post-condition** : Réactiver l'objet.

#### Scénario 4.6 : Échec — Nom de dispositif vide
* **Attendu** : `400 Bad Request`

#### Scénario 4.7 : Liste des dispositifs (`GET .../devices`)
* **Attendu** : `200 OK`, tableau, longueur = nombre de dispositifs créés.

#### Scénario 4.8 : Récupération d'un dispositif par ID (`GET .../devices/{device_id}`)
* **Attendu** : `200 OK`

#### Scénario 4.9 : Échec GET dispositif — ID inexistant
* **Attendu** : `404`, `DEVICE_NOT_FOUND`

#### Scénario 4.10 : Échec GET dispositif — Dispositif d'un autre objet
* **Attendu** : `404` (corps vide ou not found)

#### Scénario 4.11 : Mise à jour du nom (`PUT .../devices/{device_id}`)
* **Attendu** : `200 OK`, nom mis à jour.

#### Scénario 4.12 : Échec PUT dispositif — Nom vide / inexistant
* **Attendu** : `400` ou `404` selon le cas.

#### Scénario 4.13 : Désactivation du dispositif (`PUT .../devices/{device_id}/deactivate`)
* **Attendu** : `200 OK`, `active: false`

#### Scénario 4.14 : Réactivation du dispositif (`PUT .../devices/{device_id}/activate`)
* **Attendu** : `200 OK`, `active: true`

#### Scénario 4.15 : Échec activate/deactivate — Dispositif inexistant
* **Attendu** : `404`, `DEVICE_NOT_FOUND`

#### Scénario 4.16 : Échec — Enregistrement dispositif sur objet supprimé
* **Description** : Supprimer l'objet puis `POST .../devices`.
* **Attendu** : `404`, `OBJECT_NOT_FOUND`

---

### 5. Paramètres (`/api/platforms/{platform_id}/objects/{object_id}/parameters`)

#### Scénario 5.1 : Création paramètre numérique (`POST .../parameters/numeric`)
* **Requête** :
  ```bash
  curl -X POST .../parameters/numeric \
    -d '{
      "name": "temperature",
      "last_value": "{\"value\": 22.5, \"unit\": \"C\"}"
    }'
  ```
* **Attendu** : `200 OK`, `parameter_type`: `NUMERIC`

#### Scénario 5.2 : Création paramètre chaîne (`POST .../parameters/string`)
* **Attendu** : `200 OK`, `parameter_type`: `STRING`

#### Scénario 5.3 : Création paramètre géospatial (`POST .../parameters/geospatial`)
* **Requête** : `last_value` avec GeoJSON Point.
* **Attendu** : `200 OK`, `parameter_type`: `GEOSPATIAL`

#### Scénario 5.4 : Plusieurs paramètres numériques sur le même objet
* **Description** : Créer `temperature` et `humidity` (deux POST numeric).
* **Attendu** : Les deux `200 OK`, `id` différents, même `object_id`.

#### Scénario 5.5 : Échec création — Objet inexistant
* **Attendu** : `404`, `OBJECT_NOT_FOUND`

#### Scénario 5.6 : Échec création — Objet inactif
* **Attendu** : `409`, `INACTIVE_RESOURCE`

#### Scénario 5.7 : Échec création — Nom vide
* **Attendu** : `400 Bad Request`

#### Scénario 5.8 : Échec création — `last_value` vide ou manquant
* **Attendu** : `400 Bad Request`

#### Scénario 5.9 : Liste de tous les paramètres (`GET .../parameters`)
* **Attendu** : `200 OK`, tableau contenant les 3 types.

#### Scénario 5.10 : Liste filtrée par type (`GET .../parameters?type=NUMERIC`)
* **Attendu** : `200 OK`, tous les éléments ont `parameter_type: NUMERIC`.

#### Scénario 5.11 : Liste filtrée `type=STRING` et `type=GEOSPATIAL`
* **Attendu** : Filtres corrects pour chaque type.

#### Scénario 5.12 : Récupération par ID (`GET .../parameters/{parameter_id}`)
* **Attendu** : `200 OK`

#### Scénario 5.13 : Échec GET — Paramètre inexistant
* **Attendu** : `404` (not found)

#### Scénario 5.14 : Échec GET — Paramètre d'un autre objet
* **Attendu** : `404`

#### Scénario 5.15 : Mise à jour du nom (`PUT .../parameters/{id}/name`)
* **Attendu** : `200 OK`, `name` mis à jour.

#### Scénario 5.16 : Échec mise à jour nom — Nom vide
* **Attendu** : `400 Bad Request`

#### Scénario 5.17 : Mise à jour de la valeur (`PUT .../parameters/{id}/value`)
* **Requête** : `{ "last_value": "{\"value\": 25.0}" }`
* **Attendu** : `200 OK`, `last_value` mis à jour.

#### Scénario 5.18 : Échec mise à jour valeur — `last_value` vide
* **Attendu** : `400 Bad Request`

#### Scénario 5.19 : Échec mise à jour — Paramètre inexistant
* **Attendu** : `404`, `PARAMETER_NOT_FOUND`

#### Scénario 5.20 : Échec — Création paramètre sur objet supprimé
* **Attendu** : `404`, `OBJECT_NOT_FOUND`

---

### 6. Scénarios transversaux et ordre des routes

#### Scénario 6.1 : Route `summary` avant `{objectId}`
* **Description** : `GET .../objects/summary` ne doit pas être interprété comme un `objectId`.
* **Attendu** : `200 OK` avec objet summary, pas 404.

#### Scénario 6.2 : Route `by-identifier` avant `{objectId}`
* **Description** : `GET .../objects/by-identifier/{uuid}` fonctionne correctement.
* **Attendu** : `200 OK`

#### Scénario 6.3 : Cohérence quota après suppressions
* **Description** : Supprimer un objet, vérifier que `remaining_slots` augmente dans le summary.
* **Attendu** : `remaining_slots` recalculé.

#### Scénario 6.4 : Chaîne complète métier (happy path)
1. Créer plateforme → objet → dispositif → 3 types de paramètres
2. Lire objet par `external_identifier`
3. Mettre à jour valeur paramètre
4. Lister dispositifs et paramètres
5. Désactiver objet → vérifier échec POST dispositif/paramètre
6. Réactiver → succès

---

## Matrice de couverture des codes HTTP

| Code | Cas typiques |
|------|----------------|
| `200` | Création, lecture, mise à jour réussies |
| `204` | Suppression objet réussie |
| `400` | Validation (nom vide, champs manquants, URL mal formée) |
| `404` | Plateforme, objet, dispositif ou paramètre introuvable / mauvais scope |
| `409` | Quota objets, identifiant externe dupliqué, ressource inactive |

---

## Référence script automatisé

Tous les scénarios ci-dessus sont implémentés (ou documentés pour tests manuels) dans :

```bash
bash tests/endpoints/run_all.sh [BASE_URL]
# ou individuellement :
bash tests/endpoints/test_platform_object_management.sh [BASE_URL]
```

Prérequis : `curl`, `jq`, serveur démarré sur `http://localhost:8080` (par défaut).
