# Scénarios de tests — Règles de paramètres

Script associé : `test_parameter_rules.sh` (intégré à `run_all.sh`).

Pré-requis : API démarrée sur PostgreSQL/PostGIS (voir `docker-compose.yml`), `curl` et `jq`.

Le script crée son propre contexte (développeur + abonnement + plateforme + objet)
puis un paramètre de chaque type (`STRING`, `NUMERIC`, `GEOSPATIAL`).

## Endpoints couverts

Base : `/api/platforms/{platformId}/objects/{objectId}/parameters/{parameterId}`

### STRING — valeurs possibles (`/possible-values`)
| Méthode | Chemin | Description |
|--------|--------|-------------|
| GET | `/possible-values` | Liste des valeurs possibles |
| POST | `/possible-values` | Ajoute une valeur (`value`, `triggers_alert`) |
| PUT | `/possible-values` | Remplace toute la liste (`values: [...]`) |
| PUT | `/possible-values/{valueId}` | Met à jour une valeur (partiel) |
| DELETE | `/possible-values/{valueId}` | Supprime une valeur |

### NUMERIC — règles exclusives (`/numeric-rules`)
| Méthode | Chemin | Description |
|--------|--------|-------------|
| GET | `/numeric-rules` | Configuration courante (`rule_type`: NONE/SIMPLE/DYNAMIC/TREND) |
| PUT | `/numeric-rules/simple` | Seuil simple (`min_threshold`, `max_threshold`, `alert_if_below`, `alert_if_above`) |
| PUT | `/numeric-rules/dynamic` | Seuils dynamiques (`time_slots: [...]`) |
| PUT | `/numeric-rules/trend` | Tendance (`trend_type`, `percentage`, `duration_minutes`) |
| DELETE | `/numeric-rules` | Supprime toutes les règles numériques |

### GEOSPATIAL — zones et itinéraires (`/geospatial-rules`)
| Méthode | Chemin | Description |
|--------|--------|-------------|
| GET | `/geospatial-rules` | Zones / itinéraire configurés |
| PUT | `/geospatial-rules/circle` | Zone circulaire (`center` GeoJSON Point, `radius_meters`, `zone_rule_type`) |
| PUT | `/geospatial-rules/polygon` | Zone polygonale (`area` GeoJSON Polygon, `zone_rule_type`) |
| PUT | `/geospatial-rules/route` | Itinéraire (`name`, `path` GeoJSON LineString, `tolerance_meters`, `active`) |
| DELETE | `/geospatial-rules/{circle\|polygon\|route}` | Supprime la règle correspondante |

`zone_rule_type` ∈ `INTERDITE_SORTIE`, `INTERDITE_ENTREE`.
`trend_type` ∈ `HAUSSE`, `BAISSE`, `VARIATION`.

## Scénarios

### 1. STRING — valeurs possibles
1.1 Liste vide au départ.
1.2 Ajout d'une valeur sans alerte.
1.3 Ajout d'une valeur avec alerte.
1.4 Échec doublon insensible à la casse → `409 POSSIBLE_VALUE_ALREADY_EXISTS`.
1.5 Échec valeur vide → `400`.
1.6 Échec caractères interdits → `400 INVALID_RULE_CONFIGURATION`.
1.7 Liste contient 2 valeurs.
1.8 Mise à jour (toggle alerte).
1.9 Échec mise à jour d'un id inconnu → `404 RULE_NOT_FOUND`.
1.10 Remplacement complet de la liste (3 valeurs).
1.11 Échec remplacement avec doublons → `409`.
1.12 Échec remplacement liste vide → `400`.
1.13 Suppression d'une valeur → `204`.
1.14 Échec mauvais type de paramètre → `400 PARAMETER_TYPE_MISMATCH`.
1.15 Échec paramètre inexistant → `404 PARAMETER_NOT_FOUND`.

### 2. NUMERIC — seuils simples
2.1 Aucune règle (`rule_type = NONE`).
2.2 Définition d'un seuil simple.
2.3 Échec `min >= max` → `400 INVALID_RULE_CONFIGURATION`.
2.4 Échec aucune alerte activée → `400`.
2.5 Remplacement du seuil simple (même type autorisé).
2.6 Échec conflit dynamique alors que simple existe → `409 RULE_TYPE_ALREADY_CONFIGURED`.
2.7 Suppression des règles → `204`.

### 3. NUMERIC — seuils dynamiques
3.1 Règle multi-plages valide.
3.2 Échec plages qui se chevauchent → `400`.
3.3 Plage chevauchant minuit (22:00 → 06:00) acceptée.
3.4 Échec aucune plage → `400`.

### 4. NUMERIC — tendances
4.1 Définition d'une tendance `HAUSSE`.
4.2 Échec pourcentage hors bornes (> 100) → `400`.
4.3 Échec durée invalide (0) → `400`.
4.4 Échec `trend_type` manquant → `400`.
4.5 Échec conflit simple alors que tendance existe → `409`.
4.6 Échec mauvais type (paramètre STRING) → `400 PARAMETER_TYPE_MISMATCH`.

### 5. GEOSPATIAL — zone circulaire
5.1 Aucune règle au départ.
5.2 Définition d'une zone circulaire.
5.3 Échec rayon non positif → `400`.
5.4 Échec géométrie incorrecte (LineString comme centre) → `400 INVALID_RULE_CONFIGURATION`.
5.5 Échec `zone_rule_type` manquant → `400`.

### 6. GEOSPATIAL — zone polygonale
6.1 Définition d'une zone polygonale.
6.2 Échec polygone invalide (trop peu de sommets) → `400`.
6.3 Coexistence zone circulaire + polygonale sur le même paramètre.

### 7. GEOSPATIAL — itinéraire prédéfini
7.1 Définition d'un itinéraire.
7.2 Échec itinéraire avec un seul point → `400`.
7.3 Échec nom manquant → `400`.
7.4 Échec tolérance non positive → `400`.
7.5 Suppression de l'itinéraire → `204`.
7.6 Suppression de la zone circulaire → `204`.
7.7 Échec mauvais type (paramètre NUMERIC) → `400 PARAMETER_TYPE_MISMATCH`.
