# Yowfencer

> A generic, real-time monitoring API — track anything, alert on everything.

Yowfencer lets you attach sensors to any physical object, define threshold rules, and receive instant alerts the moment a value goes out of bounds. Whether you are monitoring a truck fleet across a city, a greenhouse temperature overnight, or an industrial machine's operating state, Yowfencer handles the data pipeline so you don't have to .

---

## Table of Contents

- [Overview](#overview)
- [Key Concepts](#key-concepts)
- [Actors](#actors)
- [Subscriptions](#subscriptions)
- [Parameter Types & Alert Rules](#parameter-types--alert-rules)
- [Devices](#devices)
- [Alerts & Notifications](#alerts--notifications)
- [Authentication](#authentication)
- [Architecture](#architecture)
- [Quick Start](#quick-start)
- [API Reference](#api-reference)

---

## Overview

Yowfencer is a multi-tenant monitoring platform built around three core ideas:

- **Generic** — any physical object with an internet-connected sensor can be monitored.
- **Rule-based** — you define what "normal" looks like; Yowfencer fires an alert the moment reality deviates.
- **Multi-audience** — a B2B2C model where businesses (Platforms) embed Yowfencer into their own products, while individuals can also use it directly.

### Use-case examples

| Scenario | Object | Parameters | Alert trigger |
|---|---|---|---|
| Office plant | Plant | Temperature (°C) | Below 15°C or above 25°C |
| Delivery fleet | Truck | GPS position, Fuel level (%) | Exits authorized zone or fuel < 20% |
| Factory machine | Machine | Operating state (string) | State = `EN_PANNE` or `SURCHAUFFE` |

---

## Key Concepts

### Templates (for Platforms)

When a Platform integrates Yowfencer, its admin starts by defining **templates** — blueprints that describe what kind of objects the platform manages and which parameters those objects expose.

```
Template — TypeObject: "Vehicle"
├── TypeParameter: "Position"       (type: Geospatial)
├── TypeParameter: "Fuel level"     (type: Numeric, unit: %)
└── TypeParameter: "Engine state"   (type: String)
```

All object instances created by the platform's users must conform to these templates.

### Object Instances

An **instance** is a concrete object created from a template by the Platform system on behalf of one of its users.

```
Object instance: "Truck 03"
├── Belongs to user: "usr_789456"
├── Based on template: "Vehicle"
├── Parameter "Position"   → rule: authorized polygon zone
├── Parameter "Fuel level" → rule: alert if < 20%
└── Parameter "Engine state" → alert if "EN_PANNE" or "SURCHAUFFE"
```

### Individuals (no templates)

Individuals create objects and parameters freely without any template constraint.

```
Object: "My Office Plant"
└── Parameter "Temperature" (Numeric, unit: °C)
    └── Rule: alert if < 15 or > 25
```

---

## Actors

Yowfencer distinguishes five actor types, each with a distinct authentication mechanism and permission scope.

### SuperAdmin

The owner of the Yowfencer platform.

- Creates, updates and deletes subscription plans
- Manages Platform and Individual accounts
- Suspends or reactivates accounts
- Views platform-wide statistics

**Auth:** JWT (login + password)

---

### Platform Admin

The technical representative of a Platform inside Yowfencer.

- Defines object type templates and their parameter types
- Configures the webhook URL for notifications
- Manages the platform's API keys
- Views platform-level statistics

**Auth:** JWT (login + password)

---

### Platform System

The Platform's own backend, which calls the Yowfencer API programmatically.

- Creates object instances on behalf of its users
- Defines alert rules per object
- Queries measurement history
- Generates device API keys

**Auth:** Platform API key (`plt_...`)

> Yowfencer never knows the Platform's end-users. It only receives an opaque identifier (e.g. a UUID) attached to each object. The Platform is responsible for mapping that identifier to its own user records and forwarding notifications accordingly.

---

### Individual

A person using Yowfencer directly.

- Creates objects and parameters freely
- Defines alert rules
- Receives notifications by email

**Auth:** JWT (login + password)

---

### Device (Sensor)

A physical sensor attached to a monitored object.

- Sends measurement values periodically via HTTP POST
- Has a single unique API key scoped to its object

**Auth:** Device API key (`dev_...`) passed as a query parameter

---

## Subscriptions

### For Individuals

| Plan | Price | Max objects | Max parameters/object |
|---|---|---|---|
| Free | €0 | 2 | 2 |
| Standard | X€/month | 10 | 5 |
| Premium | Y€/month | Unlimited | Unlimited |

### For Platforms

| Plan | Price | Max users | Max objects/user | Max parameters/object |
|---|---|---|---|---|
| Free | €0 | 5 | 3 | 2 |
| Business | X€/month | 50 | 20 | 10 |
| Enterprise | Y€/month | Unlimited | Unlimited | Unlimited |

> Exact pricing and limits are set by the SuperAdmin and can be updated at any time.

---

## Parameter Types & Alert Rules

### Numeric

Used for any measurable value: temperature, fuel level, pressure, humidity, speed, etc.

**Incoming value:** a decimal number — e.g. `23.5`

#### Simple Threshold

Define a `[min, max]` interval. An alert fires when the value falls outside it.

```
Parameter: Temperature
Min: 15°C    Max: 25°C
Received: 12°C → ALERT "Temperature too low: 12°C"
Received: 20°C → No alert
```

#### Dynamic Threshold

Define multiple time windows, each with its own `[min, max]` interval. Yowfencer applies the rule matching the current time.

```
Parameter: Greenhouse temperature
06:00–18:00 → alert if < 20°C or > 35°C
18:00–06:00 → alert if < 10°C or > 20°C

At 14:00, received 18°C → ALERT (below 20°C, daytime rule applies)
At 22:00, received 18°C → No alert (within nighttime interval)
```

#### Trend

Detect abnormal rate of change over a time window.

| Sub-type | Trigger |
|---|---|
| `DROP` | Value drops by X% within Y minutes |
| `RISE` | Value rises by X% within Y minutes |
| `VARIATION` | Value changes (either direction) by X% within Y minutes |

```
Parameter: Fuel level
Rule: alert if drop > 15% in 10 minutes
14:00 → 80%  |  14:10 → 60%  → 25% drop → ALERT
14:00 → 80%  |  14:10 → 75%  → 6.25% drop → No alert
```

---

### Geospatial

Used to track the geographic position of an object. Richest feature set of the three types.

**Incoming value:** `{ "lat": 3.8634, "lng": 11.5165 }`

#### Real-time position

Yowfencer always stores the latest known position for instant retrieval.

```
GET /objects/{objectId}/position
→ { "lat": 3.8634, "lng": 11.5165, "updatedAt": "2026-05-25T14:32:00Z" }
```

#### Route history

All received positions are stored chronologically and queryable by time range.

```
GET /objects/{objectId}/history?from=2026-05-25T08:00:00Z&to=2026-05-25T18:00:00Z
→ Ordered list of all positions with timestamps
```

#### Geographic zone restriction

Define a zone as either a **circle** (center point + radius in meters) or a **polygon** (list of GPS coordinates), then choose a restriction type:

- `NO_EXIT` — alert if the object leaves the zone
- `NO_ENTRY` — alert if the object enters the zone

```
Zone: Circle centered on Yaoundé, radius 50 km, type: NO_EXIT
→ Truck drives 55 km away → ALERT "Vehicle has left the authorized zone"
```

#### Predefined route

Define an ordered list of waypoints the object must pass through, with a proximity tolerance (in meters). The last waypoint is treated as the destination.

```
Route: Depot → Point A → Point B → Warehouse
Tolerance: 150 m

Point 1 (Depot)   → reached at 08:00 ✓
Point 2 (Point A) → reached at 09:30 ✓
Point 3 (Point B) → not reached → ALERT "Truck missed waypoint B"
```

#### ETA (Estimated Time of Arrival)

On demand, Yowfencer estimates time to destination based on current position and recent average speed.

```
GET /objects/{objectId}/eta
→ { "destination": "Central Warehouse", "eta": "14:45", "remainingDistance": "23km" }
```

---

### String

Used for parameters whose value is one of a finite set of text states: operating codes, door statuses, machine modes, etc.

**Incoming value:** a string — e.g. `"EN_PANNE"`

Configure two things:
1. The **complete list of possible values**
2. The **subset of values that trigger an alert**

```
Parameter: Machine state
Possible values:
  "EN_MARCHE"   → no alert
  "EN_PAUSE"    → no alert
  "MAINTENANCE" → no alert
  "EN_PANNE"    → ALERT
  "SURCHAUFFE"  → ALERT

Received: "EN_PAUSE"    → No alert
Received: "SURCHAUFFE"  → ALERT "Machine overheating detected"
```

---

## Devices

Each object is associated with exactly one device. When an object is created, Yowfencer automatically generates a unique API key and a ready-to-use endpoint URL for the device.

### Sending a measurement

```http
POST https://api.geofence.io/measures/{objectId}?apiKey=dev_yyyyyyyyyyyyyyyy
Content-Type: application/json
```

**Numeric value:**
```json
{
  "parameterId": "param_456",
  "value": 23.5,
  "timestamp": "2026-05-25T14:32:00Z"
}
```

**Geospatial value:**
```json
{
  "parameterId": "param_789",
  "value": { "lat": 3.8634, "lng": 11.5165 },
  "timestamp": "2026-05-25T14:32:00Z"
}
```

**String value:**
```json
{
  "parameterId": "param_321",
  "value": "EN_PANNE",
  "timestamp": "2026-05-25T14:32:00Z"
}
```

### Recommended send frequency

| Parameter criticality | Example | Frequency |
|---|---|---|
| High | Vehicle GPS position | Every 5–10 seconds |
| Low | Ambient temperature | Every hour |

---

## Alerts & Notifications

Every incoming measurement is evaluated against the configured alert rules. If a violation is detected, Yowfencer creates an alert record containing:

- A human-readable description of the violation
- The value that triggered the alert
- An exact timestamp

### Notification channels

#### Individual → Email

```
From: alerts@geofence.io
To:   user@email.com
Subject: [Yowfencer] Alert — My Office Plant

The temperature of your object "My Office Plant" dropped to 12°C,
below the minimum threshold of 15°C.
Date: 25/05/2026 at 14:32
```

#### Platform → Webhook

```http
POST https://api.yourplatform.com/webhooks/geofence
Content-Type: application/json

{
  "alertId": "alert_abc123",
  "objectId": "obj_truck03",
  "userIdentifier": "usr_789456",
  "parameter": "Fuel level",
  "message": "Fuel level below threshold: 18%",
  "triggeringValue": 18,
  "triggeredAt": "2026-05-25T14:32:00Z"
}
```

The Platform is then responsible for mapping `userIdentifier` to its own user records and delivering the notification through its own channels (push notification, SMS, in-app alert, etc.).

### Webhook failure handling

If the Platform's webhook endpoint is unreachable or returns an error, Yowfencer retries **2 additional times**. If all attempts fail, an alert email is sent to the Platform admin:

```
From: alerts@geofence.io
To:   admin@yourplatform.com
Subject: [Yowfencer] Webhook delivery failure

Your webhook did not respond after 3 attempts.
Affected alert: Fuel level — Truck 03
Please verify your webhook configuration.
```

---

## Authentication

| Actor | Mechanism | Header / Location |
|---|---|---|
| SuperAdmin | JWT | `Authorization: Bearer <token>` |
| Platform Admin | JWT | `Authorization: Bearer <token>` |
| Individual | JWT | `Authorization: Bearer <token>` |
| Platform System | API key | `Authorization: plt_...` |
| Device | API key | `?apiKey=dev_...` (query param) |

JWT tokens are obtained by posting credentials to `/auth/login`. API keys are generated through the platform dashboard or the API itself.

---

## Architecture

Yowfencer is built to handle high-frequency, real-time data from hundreds of concurrent devices.

```
                          ┌─────────────────────────────────────────────┐
                          │              API Gateway                    │
                          │  (reverse proxy · rate limiter · routing)   │
                          └──────────────────┬──────────────────────────┘
                                             │
                    ┌────────────────────────┼─────────────────────────┐
                    │                        │                         │
          ┌─────────▼────────┐   ┌──────────▼──────────┐   ┌─────────▼────────┐
          │   Auth Service   │   │    Core Service     │   │ Ingestion Service │
          │  JWT · API keys  │   │   (Spring Boot)     │   │ (Spring WebFlux) │
          └──────────────────┘   │  Business logic ·   │   │  Non-blocking ·  │
                                 │     PostgreSQL      │   │  high-throughput  │
                                 └─────────────────────┘   └─────────┬────────┘
                                                                      │
                                                           ┌──────────▼──────────┐
                                                           │     Apache Kafka     │
                                                           │  mesures-entrantes   │
                                                           └──────────┬──────────┘
                                                                      │
                                                           ┌──────────▼──────────┐
                                                           │  Processing Service  │
                                                           │  Rule evaluation    │
                                                           └──┬──────────────┬───┘
                                                              │              │
                                              ┌───────────────▼──┐   ┌──────▼──────────────┐
                                              │   ElasticSearch  │   │  Kafka               │
                                              │  Measurement     │   │  alertes-generees    │
                                              │  history index   │   └──────┬───────────────┘
                                              └──────────────────┘         │
                                                                   ┌────────▼────────┐
                                                                   │ Notification    │
                                                                   │ Service         │
                                                                   ├─────────────────┤
                                                                   │ Email (Individual)│
                                                                   │ Webhook (Platform)│
                                                                   └─────────────────┘
```

### Components

| Component | Technology | Role |
|---|---|---|
| API Gateway | — | Single entry point, reverse proxy, rate limiting, routing |
| Auth Service | — | Validates JWT tokens and API keys on every incoming request |
| Core Service | Spring Boot | Business logic: accounts, templates, objects, rules |
| Ingestion Service | Spring WebFlux | Receives device measurements; non-blocking for high concurrency |
| Apache Kafka | — | Message buffer between ingestion and processing; absorbs load spikes |
| Processing Service | — | Consumes measurements, evaluates rules, publishes alerts |
| Notification Service | — | Delivers emails (Individuals) and webhooks (Platforms) with retry logic |
| PostgreSQL | — | Primary store for structured/transactional data |
| ElasticSearch | — | Time-series store for measurement history; optimized for range queries |

> Measurements are stored in ElasticSearch rather than PostgreSQL because their volume would be too large for a relational database to handle efficiently at scale.

---

## Quick Start

### 1 — Individual: monitor your first object

```bash
# 1. Register and get a JWT
POST /auth/register
{
  "email": "you@example.com",
  "password": "••••••••",
  "type": "INDIVIDUAL"
}

# 2. Create an object
POST /objects
Authorization: Bearer <jwt>
{
  "name": "My Office Plant",
  "parameters": [
    {
      "name": "Temperature",
      "type": "NUMERIC",
      "unit": "°C",
      "rule": {
        "type": "SIMPLE_THRESHOLD",
        "min": 15,
        "max": 25,
        "alertIfBelow": true,
        "alertIfAbove": true
      }
    }
  ]
}

# 3. Retrieve the device API key from the response, then configure your sensor:
POST https://api.geofence.io/measures/{objectId}?apiKey=dev_...
{
  "parameterId": "param_...",
  "value": 26.1,
  "timestamp": "2026-05-25T10:00:00Z"
}
# → ALERT email sent automatically
```

### 2 — Platform: integrate Yowfencer into your product

```bash
# 1. Platform Admin: define a template
POST /templates
Authorization: Bearer <admin-jwt>
{
  "objectTypeName": "Vehicle",
  "parameterTypes": [
    { "name": "Position",   "type": "GEOSPATIAL" },
    { "name": "Fuel level", "type": "NUMERIC", "unit": "%" }
  ]
}

# 2. Platform System: create an object instance for a user
POST /objects
Authorization: plt_xxxxxxxxxxxxxxxx
{
  "objectTypeId": "type_vehicle",
  "name": "Truck 03",
  "userIdentifier": "usr_789456",
  "parameters": [
    {
      "parameterTypeId": "type_position",
      "rule": {
        "type": "ZONE",
        "zoneType": "POLYGON",
        "ruleType": "NO_EXIT",
        "coordinates": [[3.85,11.50],[3.87,11.50],[3.87,11.52],[3.85,11.52]]
      }
    },
    {
      "parameterTypeId": "type_fuel",
      "rule": {
        "type": "SIMPLE_THRESHOLD",
        "min": 20,
        "alertIfBelow": true
      }
    }
  ]
}

# 3. Yowfencer returns a device API key. Configure the truck's GPS module with it.
# 4. When the truck exits the polygon, your webhook receives:
{
  "alertId": "alert_...",
  "objectId": "obj_truck03",
  "userIdentifier": "usr_789456",
  "parameter": "Position",
  "message": "Vehicle Truck 03 has left the authorized zone",
  "triggeringValue": { "lat": 3.91, "lng": 11.55 },
  "triggeredAt": "2026-05-25T14:32:00Z"
}
```

---

## API Reference

Full interactive documentation is available at:

```
https://api.geofence.io/docs
```

Key endpoint groups:

| Group | Base path | Who uses it |
|---|---|---|
| Authentication | `/auth` | All actors |
| Subscriptions | `/subscriptions` | SuperAdmin |
| Accounts | `/accounts` | SuperAdmin |
| Templates | `/templates` | Platform Admin |
| Objects | `/objects` | Platform System, Individual |
| Measures | `/measures` | Device |
| History | `/objects/{id}/history` | Platform System, Individual |
| Position | `/objects/{id}/position` | Platform System, Individual |
| ETA | `/objects/{id}/eta` | Platform System, Individual |
| Alerts | `/alerts` | Platform System, Individual |
| Webhooks | `/webhooks` | Platform Admin |

---

## License

Proprietary — all rights reserved----.
