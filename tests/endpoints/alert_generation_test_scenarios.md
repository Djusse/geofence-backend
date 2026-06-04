# Scénarios de test — Génération d'alertes

Référence des cas couverts par `test_alert_generation.sh`. Le script enchaîne
l'**ingestion** des mesures (agent d'ingestion) et l'**évaluation** des règles
(agent d'évaluation), puis la **consommation** des alertes produites.

Pré-requis : API démarrée sur PostgreSQL/PostGIS, `curl` et `jq` installés.

```bash
bash tests/endpoints/test_alert_generation.sh [BASE_URL]   # défaut http://localhost:8080
```

## Préparation (section 0)

Création d'un développeur (+ abonnement), d'une plateforme, d'un objet et de
trois paramètres, puis configuration des règles évaluées ensuite :

| Paramètre     | Type        | Règle configurée                                             |
|---------------|-------------|--------------------------------------------------------------|
| `gear_status` | STRING      | valeurs possibles `Marche` (sans alerte), `Panne` (alerte)   |
| `temperature` | NUMERIC     | seuil simple `[10, 30]`, alerte si < min ou > max            |
| `position`    | GEOSPATIAL  | zone circulaire centre `(2.35, 48.85)`, rayon 500 m, sortie interdite |

L'ingestion se fait sur `POST /api/objects/{objectId}/measures` avec un corps JSON
`{ "<nom_parametre>": <valeur> }`. Les valeurs géospatiales acceptent
`{"lat":..,"lng":..}` ou un GeoJSON `Point`.

## 1. Ingestion nominale

| # | Scénario | Attendu |
|---|----------|---------|
| 1.1 | Mesures conformes (temp=20, gear=Marche, position au centre) | `202`, `alertsRaised=0`, 3 paramètres acceptés |

## 2. Seuil simple numérique + anti-rebond

| # | Scénario | Attendu |
|---|----------|---------|
| 2.1 | `temperature=50` (> max) | `alertsRaised=1` |
| 2.2 | `temperature=55` (toujours en violation) | `alertsRaised=0` (anti-rebond) |
| 2.3 | `temperature=20` (retour à la normale) | `alertsRaised=0`, état remis à OK |
| 2.4 | `temperature=5` (< min après retour) | `alertsRaised=1` (nouvelle alerte) |

## 3. Chaîne de caractères

| # | Scénario | Attendu |
|---|----------|---------|
| 3.1 | `gear_status=Panne` (valeur à alerte) | `alertsRaised=1` |
| 3.2 | `gear_status=Inconnu` (hors liste) | `202`, accepté, `alertsRaised=0` (journalisé) |

## 4. Géospatial

| # | Scénario | Attendu |
|---|----------|---------|
| 4.1 | `position` hors du cercle (sortie interdite) | `alertsRaised=1` (CIRCLE_ZONE) |

## 5. Robustesse de l'ingestion

| # | Scénario | Attendu |
|---|----------|---------|
| 5.1 | Paramètre inconnu (`ghost`) | `202`, 1 ignoré, 0 accepté |
| 5.2 | Valeur numérique invalide (`"abc"`) | `202`, 1 ignoré (motif fourni) |
| 5.3 | Objet inexistant | `404`, `OBJECT_NOT_FOUND` |

## 6. Consommation des alertes

| # | Scénario | Attendu |
|---|----------|---------|
| 6.1 | Liste par objet | `200`, ≥ 4 alertes |
| 6.2 | Filtre `ruleType=SIMPLE_THRESHOLD` | ≥ 2 |
| 6.3 | Filtre `ruleType=CIRCLE_ZONE` | ≥ 1 |
| 6.4 | Compteurs (`/summary`) | `total` ≥ 4, `unread` ≥ 4 |
| 6.5 | Marquer lue | `status=READ` |
| 6.6 | Récupérer par id | `200`, id correspondant |
| 6.7 | Marquer non lue | `status=UNREAD` |
| 6.8 | Tout marquer lu (objet) | `updated` ≥ 1 puis `unread=0` |
| 6.9 | Alerte introuvable | `404`, `ALERT_NOT_FOUND` |
| 6.10 | Suppression | `204` puis `404` |

## 7. Routes portées

| # | Scénario | Attendu |
|---|----------|---------|
| 7.1 | `GET /api/platforms/{id}/alerts` | `200`, ≥ 1 |
| 7.2 | `GET /api/developers/{id}/alerts` | `200`, ≥ 1 |

## Notifications

Lors de la levée d'une alerte, une notification est tentée : **webhook** de la
plateforme si configuré et actif (signé HMAC-SHA256, en-tête
`X-Geofence-Signature`), sinon **e-mail** au développeur (journalisé par
l'adaptateur par défaut). Le statut (`notification_status`, `notification_channel`)
est persisté sur l'alerte et visible via l'API.
