# Alert Generation & Notifications — Design Plan

> **Status:** Design document (conception phase — not implemented yet)
> **Scope:** Ingest periodic device measurements → store per-parameter value + history → evaluate the rules attached to each parameter → create alerts on violation → notify (webhook for platforms/developers, email for individuals) → store alerts in-app → expose query/consumption endpoints with full filtering.
> **Architecture:** Hexagonal (aligned with the current Geofence API codebase), Spring Boot 4 / WebFlux, JPA, PostgreSQL + PostGIS, Flyway.

---

## 1. Context and objectives

### 1.1 Business goal

A device attached to an object sends, **periodically**, a JSON payload containing the current value of one or more of the object's parameters, e.g.:

```json
{ "Temperature": 12.4, "Engine state": "EN_PANNE", "Position": { "lat": 3.86, "lng": 11.52 } }
```

For each reception, the platform must:

1. **Parse** the JSON and, for each entry, find the matching `ObjectParameter` (by object + name) and **store the value** in that parameter's row (`last_value`) **and** in a measurement **history** (needed by trend rules, route history, position).
2. **Evaluate every rule** configured on each parameter. If at least one rule is **violated**, **create an Alert** (with the triggering value and a clear, human-readable message).
3. **Notify** the right recipient through the right channel:
   - **Developer / Platform** → the platform's configured **webhook**.
   - **Individual** → **email**.
4. **Persist** the alert in-app (read/unread lifecycle) and expose **endpoints to consume** alerts with all filters (by individual, by developer, by platform, by object, by parameter, read/unread, rule type, time range, …).

Two explicit "agents" are requested:

| Agent | Responsibility |
|-------|----------------|
| **Ingestion Agent** | Receive the JSON, parse it, resolve each parameter, persist `last_value` + a history row. |
| **Evaluation Agent** | Apply each rule attached to each parameter; on violation, build and persist an Alert and trigger notification. |

This document covers the **end-to-end pipeline**: ingestion, history, rule evaluation, alert persistence, notification dispatch, and the consumption API.

### 1.2 What already exists in code (baseline — reuse, don't redesign)

```
ObjectParameter (abstract, JOINED inheritance)
├── id, object_id, name, last_value (JSON string), parameter_type, created_at, updated_at
├── NumericParameter      → numeric_parameters
├── StringParameter       → string_parameters
└── GeospatialParameter   → geospatial_parameters

Rules already implemented (configuration + REST), with find-by-parameter out-ports:
├── STRING:      PossibleValue (value, triggersAlert)                       → PossibleValuePersistencePort
├── NUMERIC:     SimpleThresholdRule | DynamicThresholdRule(TimeSlot[]) | TrendRule   → NumericRulePersistencePort
└── GEOSPATIAL:  CircleZoneRule(Point,radius) | PolygonZoneRule(Polygon) | PredefinedRoute(LineString,tolerance) → GeospatialRulePersistencePort

Ownership chain:  Device → PlatformObject(platform_id, external_identifier) → Platform(developer_id, Webhook) → UserAccount(role)
Roles:            SUPER_ADMIN, DEVELOPER, INDIVIDUAL
Webhook:          Platform.webhook = { url, secret, active, created_at }; ManageWebhookUseCase currently only pings.
Stack:            WebFlux controllers, JPA, PostGIS + Hibernate Spatial + JTS, Flyway (V1, V2), H2 test profile.
```

**Key gaps the design must fill:**

- **No measurement history table** — only `last_value` is kept. Trend rules and route history/position need a time series.
- **No outbound webhook delivery** — only a "ping". We need real alert delivery (POST + HMAC + retry).
- **No email sender.**
- **No Alert domain/entity/endpoints.**
- **No rule-evaluation engine** (rules are only *configured* today, never *evaluated*).
- **Individuals do not currently own objects** (objects require a `platform_id`). See §11 open decision.

### 1.3 Reference semantics (from `README.md`, source of truth)

- Numeric simple: alert when value `< min` (if `alertIfBelow`) or `> max` (if `alertIfAbove`).
- Numeric dynamic: pick the time slot covering the current local time, apply its interval.
- Numeric trend: `DROP` / `RISE` / `VARIATION` of X% over Y minutes (enums in code: `BAISSE`, `HAUSSE`, `VARIATION`).
- Geospatial zone: `NO_EXIT` (`INTERDITE_SORTIE`) alerts when leaving; `NO_ENTRY` (`INTERDITE_ENTREE`) alerts when entering.
- Geospatial route: waypoints + tolerance corridor; alert when off-corridor / waypoint missed.
- String: value belongs to a finite list; the subset flagged `triggersAlert` fires.
- Notifications: Individual → email; Platform → webhook (payload includes `external_identifier` as `userIdentifier`); webhook retried **3 attempts total**, then a failure email to the platform admin.

---

## 2. High-level pipeline

```
                 ┌───────────────────────── Ingestion Agent ─────────────────────────┐
Device  ──POST──▶│ MeasureIngestionController                                          │
{name:value,...} │   → MeasurementIngestionService                                     │
                 │       • resolve object (active) + device auth                       │
                 │       • for each (name → value): resolve ObjectParameter            │
                 │       • validate value vs parameter_type                            │
                 │       • update last_value  +  insert parameter_measurements row      │
                 │       • publish MeasurementRecordedEvent (one per parameter)         │
                 └───────────────────────────────┬────────────────────────────────────┘
                                                  │  (AFTER_COMMIT, async)
                 ┌───────────────────────── Evaluation Agent ───────────────────────────┐
                 │ RuleEvaluationService                                                 │
                 │   • load rules for the parameter (by type)                            │
                 │   • run the matching RuleEvaluator → List<RuleViolation>              │
                 │   • debounce via AlertState (OK→VIOLATED transition)                  │
                 │   • on violation: AlertService.create(Alert)  → persist               │
                 │       └─ publish AlertRaisedEvent                                      │
                 └───────────────────────────────┬──────────────────────────────────────┘
                                                  │  (AFTER_COMMIT, async, outbox)
                 ┌──────────────────────── Notification Dispatch ───────────────────────┐
                 │ NotificationDispatchService                                           │
                 │   • RecipientResolver: object → platform → owner → channel            │
                 │   • DEVELOPER + active webhook → WebhookDispatchPort (POST+HMAC, 3x)  │
                 │   • INDIVIDUAL / no webhook   → EmailSenderPort                        │
                 │   • update Alert.notification_status (SENT / FAILED)                  │
                 │   • webhook all-attempts-failed → email platform admin                │
                 └───────────────────────────────────────────────────────────────────────┘

Consumption:  GET /api/alerts (+ scoped routes) with filters, read/unread, counts.
```

**Why event-driven & async:** ingestion must stay fast and non-blocking (high device frequency). Evaluation and notification run after the measurement is committed. In the monolith this uses Spring `ApplicationEventPublisher` + `@TransactionalEventListener(phase = AFTER_COMMIT)` + `@Async` (or a Reactor `Sinks.many` worker). This maps 1:1 onto the README's future Kafka topics (`mesures-entrantes`, `alertes-generees`) without redesign.

---

## 3. New domain models

```
ParameterMeasurement            // one stored reading (the time series)
├── id, parameter_id, parameter_type
├── numeric_value  (BigDecimal, nullable)
├── string_value   (String, nullable)
├── geo_point      (JTS Point 4326, nullable)
├── raw_json       (original entry, for audit)
└── recorded_at    (Instant)

RuleViolation                   // transient result of evaluation (not persisted as-is)
├── ruleType (RuleType)         // SIMPLE_THRESHOLD, DYNAMIC_THRESHOLD, TREND, POSSIBLE_VALUE, CIRCLE_ZONE, POLYGON_ZONE, ROUTE
├── triggeringValue (String)    // rendered value that broke the rule
├── message (String)            // clear, localized human message
└── severity (Severity)         // INFO | WARNING | CRITICAL (default WARNING)

Alert                           // persisted, consumable
├── id
├── object_id, external_identifier, parameter_id, parameter_name, parameter_type
├── platform_id (nullable), owner_user_id, owner_type (DEVELOPER|INDIVIDUAL)
├── rule_type (RuleType), severity (Severity)
├── triggering_value (String), message (String)
├── status (AlertStatus: UNREAD | READ)
├── notification_channel (WEBHOOK | EMAIL | NONE)
├── notification_status (PENDING | SENT | FAILED)
├── delivery_attempts (int)
├── created_at, read_at (nullable), notified_at (nullable)

AlertState                      // debounce / hysteresis (one row per parameter+ruleType)
├── parameter_id, rule_type
├── current_state (OK | VIOLATED)
└── changed_at
```

**Enums:** `RuleType`, `AlertStatus`, `Severity`, `NotificationChannel`, `NotificationStatus`, `AlertEvaluationState`.

---

## 4. Persistence (Flyway `V3__alerts_and_measurements.sql`)

```
parameter_measurements
  id UUID PK
  parameter_id UUID NOT NULL  (FK → object_parameters.id, ON DELETE CASCADE)
  parameter_type VARCHAR NOT NULL
  numeric_value NUMERIC NULL
  string_value  VARCHAR NULL
  geo_point     GEOMETRY(Point, 4326) NULL
  raw_json      JSONB NULL
  recorded_at   TIMESTAMPTZ NOT NULL
  INDEX (parameter_id, recorded_at DESC)        -- trend window + history + latest position
  GIST INDEX (geo_point)                        -- spatial queries

alerts
  id UUID PK
  object_id UUID NOT NULL (FK → platform_objects.id, ON DELETE CASCADE)
  external_identifier UUID NULL
  parameter_id UUID NOT NULL (FK → object_parameters.id, ON DELETE CASCADE)
  parameter_name VARCHAR NOT NULL
  parameter_type VARCHAR NOT NULL
  platform_id UUID NULL (FK → platforms.id)
  owner_user_id UUID NULL (FK → users.id)
  owner_type VARCHAR NULL
  rule_type VARCHAR NOT NULL
  severity VARCHAR NOT NULL
  triggering_value VARCHAR NOT NULL
  message VARCHAR NOT NULL
  status VARCHAR NOT NULL DEFAULT 'UNREAD'
  notification_channel VARCHAR NOT NULL DEFAULT 'NONE'
  notification_status  VARCHAR NOT NULL DEFAULT 'PENDING'
  delivery_attempts INT NOT NULL DEFAULT 0
  created_at TIMESTAMPTZ NOT NULL
  read_at TIMESTAMPTZ NULL
  notified_at TIMESTAMPTZ NULL
  INDEX (platform_id, status, created_at DESC)
  INDEX (owner_user_id, status, created_at DESC)
  INDEX (object_id, created_at DESC)
  INDEX (parameter_id, created_at DESC)
  INDEX (notification_status)                    -- outbox worker scan

alert_states
  parameter_id UUID NOT NULL (FK → object_parameters.id, ON DELETE CASCADE)
  rule_type VARCHAR NOT NULL
  current_state VARCHAR NOT NULL
  changed_at TIMESTAMPTZ NOT NULL
  PK (parameter_id, rule_type)
```

> **Test note:** `geo_point` + GIST + spatial predicates require **PostGIS**. The H2 test profile cannot evaluate geospatial rules; geospatial evaluation/persistence tests run against the **dockerized PostGIS** stack (or Testcontainers `postgis/postgis`). Non-spatial layers keep using H2.

---

## 5. Ingestion Agent — design

### 5.1 Endpoint

```
POST /api/measures/{objectId}            (device sends measurements)
  body (primary, per your description — name-keyed map):
    { "Temperature": 12.4, "Engine state": "EN_PANNE", "Position": { "lat": 3.86, "lng": 11.52 } }
  optional: ?recordedAt=<ISO-8601>   (defaults to server time)
```

- **Object resolution:** `{objectId}` is our internal id. (Variant: accept `external_identifier`; decide in §11.) Object must exist and be **active**.
- **Device authentication:** out of the current implemented scope, but the design reserves `?apiKey=dev_...` (README). For now the endpoint can be guarded the same way as other write endpoints; device API-key auth is a follow-up.
- **Per-entry processing** (a measurement may carry several parameters):
  1. Resolve `ObjectParameter` by `(object_id, name)`. Unknown name → collect into a `ignored[]` report (HTTP 207-style partial result), do not fail the whole batch.
  2. **Validate value against `parameter_type`:**
     - NUMERIC → must parse to a number.
     - STRING → non-empty string.
     - GEOSPATIAL → `{lat,lng}` or GeoJSON Point (reuse `GeoJsonConverter`).
  3. **Store**: update `last_value` (canonical JSON) **and** insert a `parameter_measurements` row (typed column + `raw_json`).
  4. **Publish** `MeasurementRecordedEvent(parameterId, parameterType, recordedAt)`.

### 5.2 Response

```json
{
  "objectId": "...",
  "accepted": ["Temperature", "Engine state", "Position"],
  "ignored":  [{ "name": "Foo", "reason": "no matching parameter" }],
  "recordedAt": "2026-06-04T10:00:00Z"
}
```

### 5.3 Ports & service

- **In:** `IngestMeasurementsUseCase.ingest(UUID objectId, Map<String,Object> values, Instant recordedAt)`.
- **Out:** `ParameterMeasurementPersistencePort` (save, `findRecentByParameter(parameterId, since)`, `findLatestByParameter`, history by range), reuse `ParameterPersistencePort`, `PlatformObjectPersistencePort`.
- **Service:** `MeasurementIngestionService` (transactional; publishes events only after commit).

---

## 6. Evaluation Agent — design

### 6.1 Strategy per parameter type

```
interface RuleEvaluator<V> {
    ParameterType supports();
    List<RuleViolation> evaluate(ObjectParameter parameter, MeasurementValue value, EvaluationContext ctx);
}
```

`RuleEvaluationService` listens to `MeasurementRecordedEvent`, loads the parameter, selects the evaluator, runs it, applies debounce, and persists alerts.

### 6.2 Evaluation logic

**STRING — `StringRuleEvaluator`**
- Load `PossibleValue[]`. If received value matches (case-insensitive `normalized()`) a value with `triggersAlert = true` → violation.
- Value not in the list → **policy** (default: no alert, log as "unknown value"; configurable to raise a `WARNING`). Decision in §11.
- Message: `"<param> reached alerting state: \"SURCHAUFFE\""`.

**NUMERIC — `NumericRuleEvaluator`** (exactly one of three rule kinds)
- *Simple*: `v < min && alertIfBelow` → "too low"; `v > max && alertIfAbove` → "too high".
  Message: `"Temperature too low: 12 (min 15)"`.
- *Dynamic*: pick the `TimeSlot` covering current local time (handle midnight wrap via existing `coverage()` logic), then apply its `[min,max]` like simple. No matching slot → no alert.
- *Trend*: query `parameter_measurements` for the parameter over the last `durationMinutes`. Need ≥ 2 points. Compute `delta% = (latest - earliest) / |earliest| * 100`.
  - `BAISSE` (DROP): `delta% <= -percentage`.
  - `HAUSSE` (RISE): `delta% >= +percentage`.
  - `VARIATION`: `|delta%| >= percentage`.
  Insufficient history → no alert. Message: `"Fuel level dropped 25% in 10 min (limit 15%)"`.

**GEOSPATIAL — `GeospatialRuleEvaluator`** (up to three facets, evaluate each)
- *Circle*: compute geodesic distance center↔point. Recommended via **PostGIS** `ST_DWithin(center::geography, point::geography, radius)`; alternatively JTS with a geodesic calculator. `NO_EXIT`: alert if distance > radius. `NO_ENTRY`: alert if distance ≤ radius.
- *Polygon*: `ST_Contains(area, point)` (or JTS `covers`). `NO_EXIT`: alert if outside. `NO_ENTRY`: alert if inside.
- *Route*: distance from point to route `LineString` (`ST_Distance::geography`). Off-corridor if > tolerance → "vehicle off route". **Waypoint-missed** detection (per-object route progress) is a richer feature → MVP = corridor check; full waypoint state machine is a documented enhancement (§11).
  Message: `"Vehicle has left the authorized zone (3.1 km from centre, radius 50 km)"`.

### 6.3 Debounce / hysteresis (avoid alert storms)

Devices emit frequently; a value can stay out of bounds for many readings. To avoid one alert per reading:

- Maintain `AlertState(parameter_id, rule_type, current_state)`.
- Create an alert only on transition **OK → VIOLATED**. While it stays `VIOLATED`, suppress. On `VIOLATED → OK`, reset (optionally emit a "resolved" info alert — decision in §11).
- This makes evaluation **idempotent-ish** and bounds alert volume. Configurable: `geofence.alerts.debounce=true|false`.

### 6.4 Ports & service

- **In:** `EvaluateParameterRulesUseCase.evaluate(UUID parameterId, Instant at)` (internal).
- **Out:** reuse rule out-ports + `ParameterMeasurementPersistencePort`; new `AlertPersistencePort`, `AlertStatePersistencePort`.
- **Services:** `RuleEvaluationService` + three `RuleEvaluator`s + `AlertService` (creates + persists alerts, resolves owner snapshot).

---

## 7. Notification dispatch — design

### 7.1 Recipient & channel resolution

`RecipientResolver`: `object → platform → developer (UserAccount)`.

| Owner | Condition | Channel |
|-------|-----------|---------|
| DEVELOPER | platform has an **active** webhook | **WEBHOOK** |
| DEVELOPER | no/inactive webhook | EMAIL (developer email) — fallback |
| INDIVIDUAL | always | **EMAIL** |

> The INDIVIDUAL path depends on the §11 ownership decision (individuals don't own objects in the current schema). `RecipientResolver` is the single abstraction to evolve when that's settled.

### 7.2 Webhook delivery

- `WebhookDispatchPort.deliver(Webhook, AlertWebhookPayload): DeliveryResult`.
- Adapter: `WebhookDispatchAdapter` using **WebClient** (non-blocking). Payload (README-compatible):

```json
{
  "alertId": "...", "objectId": "...", "userIdentifier": "<external_identifier>",
  "parameter": "Fuel level", "ruleType": "SIMPLE_THRESHOLD",
  "message": "Fuel level below threshold: 18", "triggeringValue": "18",
  "severity": "WARNING", "triggeredAt": "2026-06-04T10:00:00Z"
}
```

- **HMAC signature** header `X-Geofence-Signature: sha256=<hmac(secret, body)>` using `Webhook.secret`.
- **Retry: 3 attempts total** (1 + 2), exponential backoff. All fail → mark `notification_status=FAILED` and send a **failure email to the platform admin** (README template).

### 7.3 Email delivery

- `EmailSenderPort.send(EmailMessage)`.
- Adapter: `EmailSenderAdapter` (`spring-boot-starter-mail` / `JavaMailSender`; pluggable, can be a no-op/log sender in dev/test). Templates per README (individual alert; platform webhook-failure).

### 7.4 Reliability — outbox

- Alert is persisted with `notification_status = PENDING` **inside** the evaluation transaction.
- A scheduled worker (`@Scheduled`) scans `PENDING`/retriable `FAILED` and dispatches → **at-least-once**, survives restarts. `AlertRaisedEvent` triggers an immediate first attempt for low latency; the scheduler is the safety net.

---

## 8. Consumption API (alerts)

### 8.1 Query endpoint with full filtering

```
GET /api/alerts
  ?platformId=    &developerId=   &individualId=   &objectId=   &parameterId=
  &status=UNREAD|READ            &ruleType=...      &severity=...
  &channel=WEBHOOK|EMAIL         &from=ISO &to=ISO
  &page=0 &size=20 &sort=created_at,desc
→ paginated list
```

### 8.2 Scoped convenience routes (mirror existing controller style)

```
GET   /api/developers/{developerId}/alerts            // across all the developer's platforms
GET   /api/platforms/{platformId}/alerts
GET   /api/individuals/{individualId}/alerts
GET   /api/objects/{objectId}/alerts
GET   /api/platforms/{platformId}/objects/{objectId}/parameters/{parameterId}/alerts
GET   /api/alerts/{alertId}
```

### 8.3 Lifecycle & counters

```
PATCH /api/alerts/{alertId}/read
PATCH /api/alerts/{alertId}/unread
PATCH /api/developers/{developerId}/alerts/read-all      // bulk
PATCH /api/individuals/{individualId}/alerts/read-all
GET   /api/developers/{developerId}/alerts/summary       // { total, unread, by_severity, by_rule_type }
GET   /api/individuals/{individualId}/alerts/summary
DELETE /api/alerts/{alertId}                             // optional
```

- **In port:** `ManageAlertsUseCase` (query with `AlertFilter`, get, markRead/Unread, readAll, summary, delete).
- **Out port:** `AlertPersistencePort` (filtered/paged queries via Spring Data `Specification` or explicit JPQL).

---

## 9. Hexagonal package layout (new files)

```
domain/model/            Alert, AlertStatus, Severity, RuleType, NotificationChannel,
                         NotificationStatus, AlertEvaluationState, AlertState,
                         RuleViolation, ParameterMeasurement, MeasurementValue, AlertFilter
domain/event/            MeasurementRecordedEvent, AlertRaisedEvent
domain/port/in/          IngestMeasurementsUseCase, EvaluateParameterRulesUseCase, ManageAlertsUseCase
domain/port/out/         ParameterMeasurementPersistencePort, AlertPersistencePort,
                         AlertStatePersistencePort, WebhookDispatchPort, EmailSenderPort
application/service/     MeasurementIngestionService          (Agent 1)
                         RuleEvaluationService                (Agent 2 orchestrator)
                         evaluator/StringRuleEvaluator, NumericRuleEvaluator, GeospatialRuleEvaluator
                         AlertService                         (create + owner snapshot)
                         NotificationDispatchService          (webhook/email + outbox + retry)
                         AlertQueryService                    (consumption)
infrastructure/adapter/in/web/controller/   MeasureIngestionController, AlertController
infrastructure/adapter/in/web/dto/          IngestMeasurementResponse, AlertResponse, AlertSummaryResponse
infrastructure/adapter/in/messaging/        (future) MeasurementKafkaConsumer / event listeners
infrastructure/adapter/out/persistence/     entity + repository + mapper + adapter for
                                            ParameterMeasurement, Alert, AlertState
infrastructure/adapter/out/notification/    WebhookDispatchAdapter (WebClient),
                                            EmailSenderAdapter (JavaMailSender / log)
resources/db/migration/  V3__alerts_and_measurements.sql
```

New dependencies: `spring-boot-starter-mail` (email), `spring-boot-starter-validation` (if not present), WebClient (already via WebFlux).

---

## 10. Evaluation scenario matrix (drives tests)

| # | Type | Config | Incoming | Expected |
|---|------|--------|----------|----------|
| 1 | Simple | min15,max25,below+above | 12 | ALERT "too low: 12 (min 15)" |
| 2 | Simple | idem | 15 | no alert (boundary inclusive) |
| 3 | Simple | idem | 26 | ALERT "too high" |
| 4 | Dynamic | 06–18:[20,35], 18–06:[10,20] | 18 @14:00 | ALERT (day rule) |
| 5 | Dynamic | idem | 18 @22:00 | no alert (night ok) |
| 6 | Dynamic | slot 22→06 (midnight) | 8 @02:00 | rule applies (wrap) |
| 7 | Trend DROP | 15%/10min | 80 then 60 | ALERT (25% drop) |
| 8 | Trend DROP | idem | 80 then 75 | no alert (6.25%) |
| 9 | Trend | only 1 point in window | — | no alert (insufficient) |
| 10 | String | EN_PANNE→alert | "EN_PANNE" | ALERT |
| 11 | String | idem | "EN_MARCHE" | no alert |
| 12 | String | finite list | "UNKNOWN" | policy (default no alert) |
| 13 | Circle | NO_EXIT 50km | 55km away | ALERT (left) |
| 14 | Circle | NO_EXIT 50km | inside | no alert |
| 15 | Circle | NO_ENTRY | inside | ALERT (entered) |
| 16 | Polygon | NO_EXIT | outside | ALERT |
| 17 | Route | tolerance 150m | 300m off line | ALERT (off route) |
| 18 | Debounce | simple, below | 12,11,10 consecutive | exactly 1 ALERT (OK→VIOLATED) |
| 19 | Debounce | recovers | 12 then 20 | state→OK (no new alert / optional resolved) |
| 20 | Routing | object→developer+webhook | any violation | WEBHOOK dispatch |
| 21 | Routing | individual / no webhook | any violation | EMAIL |
| 22 | Webhook fail | endpoint 500 ×3 | violation | FAILED + failure email |

---

## 11. Open decisions (need your input)

1. **Individual ownership of objects.** Objects require `platform_id` today; individuals own none. Options: (a) give each individual an implicit personal "platform"; (b) add a nullable `owner_user_id` on `platform_objects`; (c) keep webhook-only for now and treat email as a fallback. → Affects `RecipientResolver` only.
2. **Ingestion payload shape.** Your description = **name-keyed map** `{param: value}` (this plan's primary). README shows a single `{parameterId, value, timestamp}`. Keep name-keyed map as primary, support the single form as a variant?
3. **Object identification on ingestion.** Path = internal `objectId` (this plan) vs the platform's `external_identifier`. The README device URL uses `objectId`.
4. **Unknown string value** (not in the configured list): silent / log / `WARNING` alert?
5. **Debounce policy** on by default? Emit a "resolved" alert on recovery?
6. **Route rule depth**: corridor-only MVP vs full waypoint state machine (per-object progress tracking).
7. **Sync vs async**: confirm Spring events + `@Async` + outbox now (Kafka later), as proposed.
8. **Device auth** (`?apiKey=dev_...`): in-scope now or a separate phase?

---

## 12. Phased delivery (each phase independently testable)

| Phase | Deliverable | Tests |
|-------|-------------|-------|
| **P0** | `parameter_measurements` + ingestion endpoint + value storage + history (Agent 1) | unit (validation/mapping), persistence (history window), WebFlux (ingest ok/partial/invalid), bash E2E |
| **P1** | Alert domain + persistence + consumption API (filters, read/unread, summary) | persistence (filters/paging), WebFlux (all filters), bash |
| **P2** | Rule evaluation engine + evaluators + alert creation + debounce (Agent 2) | domain unit per evaluator (the §10 matrix), service orchestration/debounce |
| **P3** | Notification dispatch: webhook (HMAC+retry) + email + outbox + failure email | service (routing dev→webhook / individual→email, retry→fail→email), adapter (WebClient mock server, GreenMail/log email) |
| **P4** | Full functional `test_alert_generation.sh` (configure rule → send measure → assert alert → query/filter → mark read → webhook received by local sink); wire into `run_all.sh`; docs | end-to-end on dockerized PostGIS |

---

## 13. Testing strategy (complete — no scenario left out)

- **Domain unit tests** (no Spring): each `RuleEvaluator` against the full §10 matrix incl. boundaries (equality, midnight wrap, insufficient trend history), message rendering, `AlertState` transitions.
- **Application-service tests** (Mockito): ingestion parsing/partial batch; evaluation orchestration; debounce; `RecipientResolver` routing; webhook retry → failure → admin email; outbox re-dispatch of `FAILED`.
- **Persistence tests**: alert filter/pagination/sort; measurement window & latest-position queries; **geospatial predicates** (`ST_DWithin`, `ST_Contains`, `ST_Distance`) → **PostGIS profile / Testcontainers** (H2 cannot do PostGIS — geospatial tests are skipped on H2 and run on the docker stack).
- **WebFlux controller tests**: ingestion endpoint (valid / unknown-parameter partial / type-mismatch); all alert query filters; read/unread/read-all; summary counters.
- **Functional bash** (`tests/endpoints/test_alert_generation.sh`): full pipeline against the running API + PostGIS, with a tiny local **webhook sink** to assert delivery and an email **log/GreenMail** capture; covers every rule family and the read/unread + filter endpoints; added to `run_all.sh` and documented in `tests/endpoints/alert_generation_test_scenarios.md`.

---

## 14. Naming map (FR ↔ code)

| Concept (FR) | Code identifier |
|--------------|-----------------|
| Mesure entrante | `ParameterMeasurement` / `MeasurementRecordedEvent` |
| Agent d'ingestion | `MeasurementIngestionService` |
| Agent d'évaluation | `RuleEvaluationService` + `RuleEvaluator` |
| Violation de règle | `RuleViolation` |
| Alerte | `Alert` (`AlertStatus` UNREAD/READ) |
| Anti-rebond | `AlertState` (OK/VIOLATED) |
| Notification webhook | `WebhookDispatchAdapter` (`WEBHOOK`) |
| Notification e-mail | `EmailSenderAdapter` (`EMAIL`) |
| Résolution destinataire | `RecipientResolver` |
| Consommation des alertes | `AlertController` / `ManageAlertsUseCase` |
```
