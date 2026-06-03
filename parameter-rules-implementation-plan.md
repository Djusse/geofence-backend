# Parameter Rules — Implementation Plan

> **Status:** Planning document (not implemented yet)  
> **Scope:** Alert/configuration rules attached to existing `ObjectParameter` instances (STRING, NUMERIC, GEOSPATIAL)  
> **Architecture:** Hexagonal (aligned with the current Geofence API codebase)

---

## 1. Context and objectives

### 1.1 Business goal

After a platform object has parameters (name, `last_value`, system timestamps), the developer must be able to **define alert rules** per parameter type:

| Parameter type | Rule concepts (from UML + product docs) |
|----------------|----------------------------------------|
| **STRING** | One or more **possible values** (`ValeurPossible`), each optionally triggering an alert |
| **NUMERIC** | Exactly **one** rule kind among: simple threshold, dynamic threshold (with time slots), or trend |
| **GEOSPATIAL** | Up to **three** optional rule facets: circle zone, polygon zone, predefined route (with route point states at runtime) |

Rule **evaluation** (comparing incoming measurements against rules and firing webhooks) is **out of scope** for this plan; only **configuration persistence and REST APIs** are covered.

### 1.2 What already exists in code (baseline)

The following is **already implemented** and must be reused, not redesigned:

```
ObjectParameter (abstract)
├── id, object_id, name, last_value (JSON string), parameter_type
├── created_at, updated_at
├── NumericParameter   → table numeric_parameters
├── StringParameter    → table string_parameters
└── GeospatialParameter → table geospatial_parameters

JPA: JOINED inheritance on object_parameters + per-type child tables
```

**REST base path (existing):**

```
/api/platforms/{platformId}/objects/{objectId}/parameters
  POST   /numeric | /string | /geospatial
  GET    /?type=NUMERIC|STRING|GEOSPATIAL
  GET    /{parameterId}
  PUT    /{parameterId}/name
  PUT    /{parameterId}/value
```

**Application layer:** `ParameterService` implements `ManageParameterUseCase` with platform/object scope checks (`requireActiveObjectOnPlatform`, `requireParameterOnObject`).

**Stack:** Spring Boot 4, WebFlux controllers, JPA, H2 (dev). **No PostGIS / Hibernate Spatial dependency yet.**

### 1.3 Attributes intentionally excluded from this phase

Per your instruction, **ignore UML attributes on parameter classes that are not in the current code**, for example:

- `ParametreNumerique.unite`, `typeRegle` on the parameter entity itself  
- `ParametreGeospatial.derniereMiseAjour`, `dernierePosition`

The **parameter** remains defined only by the existing fields. Rule-specific data lives in **dedicated rule entities** linked by `parameter_id` (FK).

> **Note (product doc):** `creation_objet_et_configuration.md` requires a **unit** for numeric parameters in the UI. That can be added later as an optional column on `numeric_parameters` or inside `last_value` metadata. It is **not** blocking rule configuration and is listed as a **future enhancement** (see §8).

### 1.4 Reference documents

| Source | Role |
|--------|------|
| UML diagrams (3 images) | Cardinalities and rule entity attributes |
| `creation_objet_et_configuration.md` | Validation rules, UX constraints, JSON payloads |
| `README.md` | English naming for trend/zone enums |
| `tests/endpoints/test_platform_object_management.sh` | Pattern for functional endpoint tests |

---

## 2. Domain model (target)

### 2.1 Cardinality summary (from UML)

```mermaid
erDiagram
    StringParameter ||--o{ PossibleValue : "defines 1..*"
    NumericParameter ||--o| SimpleThresholdRule : "0..1"
    NumericParameter ||--o| DynamicThresholdRule : "0..1"
    NumericParameter ||--o| TrendRule : "0..1"
    DynamicThresholdRule ||--|{ TimeSlot : "contains 1..*"
    GeospatialParameter ||--o| CircleZoneRule : "0..1"
    GeospatialParameter ||--o| PolygonZoneRule : "0..1"
    GeospatialParameter ||--o| PredefinedRoute : "0..1"
    PredefinedRoute ||--|{ RoutePointState : "contains 2..*"
```

**Interpretation:**

| Relationship | Meaning in API/domain |
|--------------|----------------------|
| STRING → PossibleValue **1..*** | At least one possible value when rules are configured; each value is unique per parameter (case-insensitive per product doc) |
| NUMERIC → each rule type **0..1** | **Mutually exclusive:** at most one of simple / dynamic / trend per numeric parameter |
| Dynamic → TimeSlot **1..*** | A dynamic rule is invalid without at least one time slot |
| GEOSPATIAL → each zone/route **0..1** | Circle, polygon, and route are **independent**; geospatial parameter may have 0 to 3 facets (product: at least one required to save) |
| Route → RoutePointState **2..*** | Minimum two points; states track runtime progress (see §2.5) |

### 2.2 STRING — `PossibleValue` (`ValeurPossible`)

| Field | Type | Notes |
|-------|------|-------|
| `id` | UUID | Generated server-side |
| `parameter_id` | UUID | FK → `string_parameters.id` |
| `value` | String | 1–100 chars; allowed charset per product doc |
| `triggers_alert` | boolean | Maps `declencheAlerte` |
| `created_at` | Instant | System |

**Domain rules:**

- Minimum **1** possible value to consider string rules “configured”.
- No duplicate `value` for the same parameter (case-insensitive).
- UI “display color” from product doc → **out of scope** for API v1 (frontend-only).

### 2.3 NUMERIC — three rule types (exclusive)

#### 2.3.1 `SimpleThresholdRule` (`RegleSeuilSimple`)

| Field | Type |
|-------|------|
| `id` | UUID |
| `parameter_id` | UUID (unique FK) |
| `min_threshold` | BigDecimal (nullable) |
| `max_threshold` | BigDecimal (nullable) |
| `alert_if_below` | boolean (`alerteSiInferieur`) |
| `alert_if_above` | boolean (`alerteSiSuperieur`) |

**Validation:** At least one of `alert_if_below` / `alert_if_above` must be true; if both bounds set, `min < max`.

#### 2.3.2 `DynamicThresholdRule` + `TimeSlot` (`RegleSeuilDynamique` / `PlageHoraire`)

**DynamicThresholdRule:** `id`, `parameter_id` (unique FK).

**TimeSlot:**

| Field | Type |
|-------|------|
| `id` | UUID |
| `dynamic_rule_id` | UUID |
| `start_time` | LocalTime (`heureDebut`) |
| `end_time` | LocalTime (`heureFin`) |
| `min_threshold` | BigDecimal (nullable) |
| `max_threshold` | BigDecimal (nullable) |
| `alert_if_below` | boolean |
| `alert_if_above` | boolean |

**Validation (from product doc):**

- At least **1** time slot per dynamic rule.
- Per slot: at least one alert toggle active.
- Slots must **not overlap** on the same rule.
- Midnight-spanning ranges allowed (e.g. 22:00 → 06:00) — implement explicit overlap logic.

#### 2.3.3 `TrendRule` (`RegleTendance`)

| Field | Type |
|-------|------|
| `id` | UUID |
| `parameter_id` | UUID (unique FK) |
| `trend_type` | enum `TrendType` |
| `percentage` | BigDecimal (`pourcentage`, 0.1–100) |
| `duration_minutes` | int (`dureeMinutes`, ≥ 1) |

**Enum `TrendType`:** align product French (`BAISSE`, `HAUSSE`, `VARIATION`) with README (`DROP`, `RISE`, `VARIATION`). **Recommendation:** store/API use French names from UML; document mapping in OpenAPI.

#### 2.3.4 Numeric rule exclusivity (domain invariant)

When configuring numeric rules, the service must enforce:

```
COUNT(active rule among {simple, dynamic, trend}) <= 1
```

Creating a new rule type should **replace** or **reject** if another type already exists (`409 RULE_TYPE_ALREADY_CONFIGURED`).

Optional: store `numeric_rule_kind` on `numeric_parameters` for fast reads (denormalization) — only if query performance requires it.

### 2.4 GEOSPATIAL — zone and route rules

#### 2.4.1 `CircleZoneRule` (`RegleZoneCercle`)

| Field | Type |
|-------|------|
| `id` | UUID |
| `parameter_id` | UUID (unique FK) |
| `radius_meters` | int (`rayonMetres`, product: 10–500_000) |
| `zone_rule_type` | enum `ZoneRuleType` |
| `center` | Geometry Point SRID 4326 |

#### 2.4.2 `PolygonZoneRule` (`RegleZonePolygone`)

| Field | Type |
|-------|------|
| `id` | UUID |
| `parameter_id` | UUID (unique FK) |
| `zone_rule_type` | enum `ZoneRuleType` |
| `geometry` | Geometry Polygon SRID 4326 |

#### 2.4.3 `PredefinedRoute` (`TrajetPredefini`)

| Field | Type |
|-------|------|
| `id` | UUID |
| `parameter_id` | UUID (unique FK) |
| `name` | String (2–100 chars) |
| `tolerance_meters` | int (≥ 10, default 100 in UI) |
| `active` | boolean |
| `created_at` | Instant |
| `geometry` | Geometry LineString SRID 4326 |

**Enum `ZoneRuleType`:** `INTERDITE_SORTIE` | `INTERDITE_ENTREE` (README: `NO_EXIT` | `NO_ENTRY` — pick one naming convention for JSON, document alias).

**Geospatial save invariant:** At least one of {circle, polygon, route} must be present when persisting “complete” geospatial rules (product §5.4).

### 2.5 `RoutePointState` (`EtatPointTrajet`) — configuration vs runtime

UML attributes: `ordre`, `atteint`, `atteintAt`, `ecartMetres` with cardinality **2..*** under `TrajetPredefini`.

| Phase | Responsibility |
|-------|----------------|
| **Configuration API (this plan)** | Persist route geometry; optionally **initialize** point states from LineString vertices (ordre 1..n, `atteint=false`) |
| **Measurement ingestion (later)** | Update `atteint`, `atteintAt`, `ecartMetres` when GPS values arrive |

**Recommendation:** Implement `RoutePointState` table in **Phase B** together with the alert engine, unless the first API must expose waypoint checklist immediately — then seed rows on route creation.

---

## 3. Persistence strategy

### 3.1 New tables (proposed names)

| Table | Parent FK | Unique constraint |
|-------|-----------|-------------------|
| `possible_values` | `string_parameter_id` | `(string_parameter_id, value_normalized)` |
| `simple_threshold_rules` | `numeric_parameter_id` | `numeric_parameter_id` UNIQUE |
| `dynamic_threshold_rules` | `numeric_parameter_id` | `numeric_parameter_id` UNIQUE |
| `time_slots` | `dynamic_threshold_rule_id` | — |
| `trend_rules` | `numeric_parameter_id` | `numeric_parameter_id` UNIQUE |
| `circle_zone_rules` | `geospatial_parameter_id` | `geospatial_parameter_id` UNIQUE |
| `polygon_zone_rules` | `geospatial_parameter_id` | `geospatial_parameter_id` UNIQUE |
| `predefined_routes` | `geospatial_parameter_id` | `geospatial_parameter_id` UNIQUE |
| `route_point_states` | `predefined_route_id` | `(predefined_route_id, ordre)` UNIQUE |

All tables include standard `created_at` / `updated_at` where useful.

### 3.2 Geometry storage options

| Option | Pros | Cons |
|--------|------|------|
| **A. Hibernate Spatial + PostGIS** | Native types, spatial queries | New dependencies; H2 needs GIS extension for local tests |
| **B. GeoJSON in CLOB/TEXT** | Works with current H2 setup; matches `last_value` JSON style | Manual validation; no DB-level spatial index |
| **C. Hybrid** | GeoJSON in API; PostGIS geometry in prod via adapter | Two code paths |

**Recommendation for incremental delivery:**

1. **Phase 1:** Accept **GeoJSON** in REST bodies; persist as validated JSON string (or WKT) in `geometry` columns (`VARCHAR/CLOB`). Use a domain `Geometry` value object + validator (JTS library optional).
2. **Phase 2:** Migrate to PostGIS when measurement ingestion and distance queries are implemented.

### 3.3 Cascade and deletion

- Deleting a parameter → **cascade delete** all rule rows (FK `ON DELETE CASCADE`).
- Deleting an object → existing cascade on parameters should extend to rules.
- Replacing numeric rule type → transaction: delete old rule subtree, insert new rule.

### 3.4 Flyway / schema

Project currently relies on JPA auto-DDL (H2). For this feature:

- Introduce **`db/migration`** (Flyway) **or** document `schema.sql` fragments for review.
- Avoid breaking existing `object_parameters` inheritance.

---

## 4. Hexagonal architecture (packages)

Follow existing naming: `domain`, `application`, `infrastructure`.

### 4.1 Domain layer (`domain/`)

**Models:**

- `PossibleValue`
- `SimpleThresholdRule`, `DynamicThresholdRule`, `TimeSlot`, `TrendRule`
- `CircleZoneRule`, `PolygonZoneRule`, `PredefinedRoute`, `RoutePointState` (Phase B)
- Enums: `TrendType`, `ZoneRuleType`, `NumericRuleKind` (optional)

**Exceptions (examples):**

- `RuleNotFoundException`
- `RuleTypeAlreadyConfiguredException`
- `InvalidRuleConfigurationException` (overlap, bounds, min points, etc.)
- `ParameterTypeMismatchException` (e.g. configuring string rules on numeric parameter)

**Input ports (use cases):**

| Port | Responsibility |
|------|----------------|
| `ManageStringParameterRulesUseCase` | CRUD possible values |
| `ManageNumericParameterRulesUseCase` | Set/replace simple, dynamic (+ slots), trend |
| `ManageGeospatialParameterRulesUseCase` | Set circle, polygon, route |
| `GetParameterRulesUseCase` | Aggregate read model for one parameter |

**Output ports:**

- `PossibleValuePersistencePort`
- `NumericRulePersistencePort` (or split per rule type)
- `GeospatialRulePersistencePort`
- Reuse `ParameterPersistencePort` for type/ownership checks

### 4.2 Application layer (`application/service/`)

| Service | Implements |
|---------|------------|
| `StringParameterRuleService` | String rules |
| `NumericParameterRuleService` | Numeric rules + exclusivity + slot overlap validation |
| `GeospatialParameterRuleService` | Geospatial rules + “at least one facet” validation |

**Shared package-private helpers** (same style as `ParameterService`):

- `requireParameterOnObject(platformId, objectId, parameterId)`
- `requireParameterType(parameterId, ParameterType expected)`

No business logic in controllers.

### 4.3 Infrastructure layer

**JPA entities** under `infrastructure/adapter/out/persistence/entity/`:

- Mirror domain tables; FK to `StringParameterEntity` / `NumericParameterEntity` / `GeospatialParameterEntity` IDs.

**Repositories + adapters** implementing output ports.

**Mappers** domain ↔ entity (same pattern as `ParameterPersistenceMapper`).

**Web:**

- Option **A (recommended):** Three focused controllers nested under parameters:
  - `StringParameterRuleController`
  - `NumericParameterRuleController`
  - `GeospatialParameterRuleController`
- Option **B:** Single `ParameterRuleController` with sub-paths by type.

**DTOs:** Request/response records with `@JsonProperty` snake_case, Jakarta validation annotations.

**Extend `GlobalExceptionHandler`** for new domain exceptions → `400` / `404` / `409` with stable `error_code` values.

### 4.4 Read model enrichment

Extend `ParameterResponse` **or** introduce `ParameterDetailResponse` including nested `rules` object:

```json
{
  "id": "...",
  "name": "Temperature",
  "parameter_type": "NUMERIC",
  "last_value": "{\"value\":22.5}",
  "rules": {
    "simple_threshold": { ... } | null,
    "dynamic_threshold": { "time_slots": [ ... ] } | null,
    "trend": { ... } | null
  }
}
```

Avoid N+1: use dedicated aggregate query or fetch joins per parameter type.

---

## 5. REST API design (proposed)

Base prefix (unchanged):

```
/api/platforms/{platformId}/objects/{objectId}/parameters/{parameterId}
```

### 5.1 STRING — possible values

| Method | Path | Description |
|--------|------|-------------|
| `GET` | `/possible-values` | List all |
| `POST` | `/possible-values` | Add one value |
| `PUT` | `/possible-values/{valueId}` | Update `triggers_alert` / `value` |
| `DELETE` | `/possible-values/{valueId}` | Remove (reject if last remaining value while rules mandatory) |
| `PUT` | `/possible-values` | **Bulk replace** entire list (matches UI save) |

### 5.2 NUMERIC — exclusive rules

| Method | Path | Description |
|--------|------|-------------|
| `GET` | `/numeric-rules` | Returns which kind is configured + payload |
| `PUT` | `/numeric-rules/simple` | Create or replace simple threshold |
| `PUT` | `/numeric-rules/dynamic` | Create/replace dynamic rule **with embedded slots array** |
| `PUT` | `/numeric-rules/trend` | Create or replace trend rule |
| `DELETE` | `/numeric-rules` | Clear any configured numeric rule |

Time slots are managed **inside** dynamic PUT (atomic). Optional later: `POST /numeric-rules/dynamic/time-slots` for incremental edits.

### 5.3 GEOSPATIAL — independent facets

| Method | Path | Description |
|--------|------|-------------|
| `GET` | `/geospatial-rules` | Circle, polygon, route (nullable sections) |
| `PUT` | `/geospatial-rules/circle` | Upsert circle zone |
| `PUT` | `/geospatial-rules/polygon` | Upsert polygon zone |
| `PUT` | `/geospatial-rules/route` | Upsert predefined route (+ seed point states Phase B) |
| `DELETE` | `/geospatial-rules/circle` | Remove facet only |
| `DELETE` | `/geospatial-rules/polygon` | Remove facet only |
| `DELETE` | `/geospatial-rules/route` | Remove facet only |

### 5.4 Cross-cutting HTTP rules

- Verify `parameterId` belongs to `objectId` and `platformId` (reuse existing checks).
- Verify parameter **type** matches endpoint family → `400 PARAMETER_TYPE_MISMATCH`.
- Object must be **active** for mutations (consistent with parameter creation).
- Return `404 PARAMETER_NOT_FOUND` / `404 RULE_NOT_FOUND` as today.

### 5.5 Relationship to parameter creation flow

**Two-step flow (matches UI):**

1. `POST .../parameters/numeric` (or string/geospatial) — creates bare parameter.
2. `PUT .../parameters/{id}/numeric-rules/simple` — attaches rule configuration.

**Alternative (later):** Accept optional `rules` block in `CreateParameterRequest` for atomic create — not required for v1.

---

## 6. Validation matrix

| Rule | Condition | HTTP |
|------|-----------|------|
| String values | ≥ 1 value | 400 |
| String values | Unique (case-insensitive) | 409 |
| Numeric | Only one rule kind | 409 |
| Simple threshold | ≥ 1 alert toggle | 400 |
| Simple threshold | min < max if both set | 400 |
| Dynamic | ≥ 1 time slot | 400 |
| Dynamic slots | No overlap | 400 |
| Trend | percentage ∈ (0, 100], duration ≥ 1 | 400 |
| Circle | radius in [10, 500_000] | 400 |
| Polygon | ≥ 3 points, valid ring, no self-intersection | 400 |
| Geospatial save | ≥ 1 facet (circle \| polygon \| route) when “finalizing” | 400 |
| Route | ≥ 2 coordinates, name 2–100 chars, tolerance > 0 | 400 |
| Wrong type endpoint | e.g. POST possible-values on NUMERIC param | 400 |

Implement validators in **domain factories** first; optional Bean Validation on DTOs for format.

---

## 7. Implementation phases

### Phase 0 — Preparation (0.5–1 day)

- [ ] Review and approve this plan
- [ ] Decide geometry strategy (§3.2 Option B vs A)
- [ ] Add JTS dependency if GeoJSON validation required (`org.locationtech.jts`)
- [ ] Define enum JSON names (`ZoneRuleType`, `TrendType`)

### Phase 1 — STRING rules (2–3 days)

- [ ] Domain model + `PossibleValuePersistencePort`
- [ ] JPA entity `PossibleValueEntity` + repository
- [ ] `StringParameterRuleService` + use case port
- [ ] `StringParameterRuleController` + DTOs
- [ ] Exception handler entries
- [ ] Unit tests: `StringParameterRuleServiceTest`
- [ ] WebFlux tests: controller slice tests
- [ ] Endpoint script: `tests/endpoints/test_string_parameter_rules.sh` + scenarios MD

### Phase 2 — NUMERIC rules (4–5 days)

- [ ] Tables + entities for simple, dynamic, slots, trend
- [ ] Exclusivity logic in `NumericParameterRuleService`
- [ ] Time slot overlap validator (including midnight wrap)
- [ ] Controller + DTOs (bulk dynamic payload)
- [ ] Tests (unit + controller + endpoint script)
- [ ] Extend `GET parameter` or add detail endpoint with rules summary

### Phase 3 — GEOSPATIAL rules (5–7 days)

- [ ] Geometry value object + GeoJSON parsing
- [ ] Circle + polygon + route persistence
- [ ] `GeospatialParameterRuleService` + controller
- [ ] Validation: polygon ring, min points, radius bounds
- [ ] Tests + endpoint script
- [ ] (Optional Phase 3b) `RoutePointState` seeding on route create

### Phase 4 — Integration and documentation (2 days)

- [ ] Update `README.md` Parameter Rules section with final paths
- [ ] OpenAPI annotations on new controllers
- [ ] Add scenarios to `tests/endpoints/run_all.sh`
- [ ] Migration scripts for non-H2 environments

### Phase 5 — Future (out of scope here)

- Rule **evaluation engine** on incoming measurements
- Webhook payload on alert
- `unite` column on numeric parameters
- PostGIS migration
- UI color on string values
- ETA / position history endpoints (mentioned in README)

---

## 8. Testing strategy

### 8.1 Unit tests (`src/test/java/.../application/service/`)

- Validation edge cases per rule type
- Numeric exclusivity transitions (simple → dynamic replaces simple)
- Time slot overlap cases (touching midnight)
- Geospatial invalid polygon

### 8.2 Controller tests (`@WebFluxTest`)

- Happy paths per verb
- Wrong parameter type → 400
- Not found paths

### 8.3 Functional endpoint tests (`tests/endpoints/`)

New files (proposed):

| File | Coverage |
|------|----------|
| `parameter_rules_string_test_scenarios.md` | Possible values CRUD, duplicates, min 1 |
| `test_string_parameter_rules.sh` | curl + jq |
| `parameter_rules_numeric_test_scenarios.md` | Three rule kinds, exclusivity, slots |
| `test_numeric_parameter_rules.sh` | |
| `parameter_rules_geospatial_test_scenarios.md` | Circle, polygon, route, combined |
| `test_geospatial_parameter_rules.sh` | |

Prerequisites: reuse platform/object/parameter setup from `test_platform_object_management.sh` (helper functions or `run_all.sh` extension).

---

## 9. Risks and decisions to validate before coding

| # | Topic | Options | Recommendation |
|---|--------|---------|----------------|
| 1 | Geometry storage | GeoJSON CLOB vs PostGIS | GeoJSON CLOB in v1 |
| 2 | Numeric `unite` | Add column vs defer | Defer; document in API backlog |
| 3 | Trend enum language | French vs English API | French (`BAISSE`…) + README mapping table |
| 4 | Route point states | Seed on create vs runtime only | Seed on create if checklist API needed; else Phase 5 |
| 5 | Bulk vs granular endpoints | PUT whole config vs CRUD slots | Bulk PUT for dynamic/string list; matches UI save |
| 6 | Parameter response shape | Flat vs nested `rules` | Add `ParameterDetailResponse` for GET by id |
| 7 | DB migrations | JPA ddl-auto vs Flyway | Introduce Flyway before multi-table rules |

---

## 10. Mapping UML → code naming (reference)

| UML (French) | Proposed Java / table |
|--------------|----------------------|
| `ValeurPossible` | `PossibleValue` / `possible_values` |
| `RegleSeuilSimple` | `SimpleThresholdRule` / `simple_threshold_rules` |
| `RegleSeuilDynamique` | `DynamicThresholdRule` / `dynamic_threshold_rules` |
| `PlageHoraire` | `TimeSlot` / `time_slots` |
| `RegleTendance` | `TrendRule` / `trend_rules` |
| `RegleZoneCercle` | `CircleZoneRule` / `circle_zone_rules` |
| `RegleZonePolygone` | `PolygonZoneRule` / `polygon_zone_rules` |
| `TrajetPredefini` | `PredefinedRoute` / `predefined_routes` |
| `EtatPointTrajet` | `RoutePointState` / `route_point_states` |
| `TypeRegleZone` | `ZoneRuleType` enum |
| `TypeTendance` | `TrendType` enum |
| `TypeRegleNumerique` | Not on parameter; enforced by exclusivity + `NumericRuleKind` optional |

---

## 11. Acceptance criteria (definition of done)

1. For each parameter type, rules can be **created, read, updated, and deleted** via REST under the existing platform/object scope.
2. Cardinalities from UML are enforced by domain validation and database constraints.
3. Numeric parameters cannot hold more than one rule family simultaneously.
4. Geospatial parameters can hold any combination of circle, polygon, and route (0..1 each), with product-level validation when at least one is required.
5. All new behaviors are covered by unit tests and `tests/endpoints` bash scripts.
6. No regression on existing parameter CRUD (`test_platform_object_management.sh` still passes).

---

## 12. Estimated effort

| Phase | Duration (developer-days) |
|-------|---------------------------|
| Phase 0 | 0.5–1 |
| Phase 1 STRING | 2–3 |
| Phase 2 NUMERIC | 4–5 |
| Phase 3 GEOSPATIAL | 5–7 |
| Phase 4 Integration | 2 |
| **Total** | **~14–18 days** |

Parallel work possible: Phase 1 can complete before Phase 3 starts; Phase 2 and 3 can be split across two developers after shared Phase 0 contracts (ports/DTOs) are agreed.

---

*Document generated for review. Update version and checkboxes as implementation progresses.*
