# Architecture

Sipy has three parts: the **device** (ESP32), the **cloud** (AWS) and the **Android app**. They never talk to each other directly. The app talks only to the REST API; the device talks only to AWS IoT Core over MQTT.

```mermaid
flowchart LR
    subgraph Phone
        app["Android app"]
    end
    subgraph AWS["AWS (us-east-1)"]
        cognito["Cognito user pool"]
        apigw["API Gateway<br/>REST, stage prod"]
        api["sipy-api<br/>(Python Lambda)"]
        tele["sipy-telemetry<br/>(Python Lambda)"]
        db[("Aurora Serverless v2<br/>PostgreSQL")]
        iot["IoT Core<br/>MQTT + Device Shadow"]
        rule["IoT rule<br/>sipy_telemetry"]
        sns["SNS platform<br/>application"]
    end
    fcm["Firebase Cloud Messaging"]
    esp["ESP32 device"]

    app -- "SignUp / InitiateAuth" --> cognito
    app -- "REST + ID token" --> apigw
    apigw -- "checks token" --> cognito
    apigw --> api
    api -- "RDS Data API" --> db
    api -- "UpdateThingShadow" --> iot
    esp <-- "MQTT/TLS 8883" --> iot
    iot -- "sipy/+/telemetry" --> rule --> tele
    tele -- "RDS Data API" --> db
    tele -- "Publish" --> sns --> fcm --> app
```

## Components and why they were chosen

| Component | What it does in Sipy | Why this choice |
|---|---|---|
| **ESP32 DevKit V1** | Reads the DHT11, switches the pump through a relay module on GPIO 25, talks MQTT over TLS | Built-in Wi-Fi and TLS, deep sleep, cheap, Arduino support |
| **IoT Core (MQTT)** | Receives readings and watering events from the device | Each device logs in with its own X.509 certificate. The IoT policy only lets it use its own topics. |
| **Device Shadow** | Holds the device's schedules and skips as `desired` state; the device reports what it stored as `reported` | The device sleeps most of the time, so it can't receive a direct message. The shadow keeps the latest wanted state until the device wakes up and asks for it. |
| **IoT rule `sipy_telemetry`** | Sends every message on `sipy/+/telemetry` to `sipy-telemetry`, adding `codename` (from the topic) and `received_ms` | Moves data from MQTT into code without the device knowing about the database |
| **Lambda `sipy-api`** | The REST API for the app (devices, schedules, skips, climate, waterings, push token) | No server to run; costs nothing while idle |
| **Lambda `sipy-telemetry`** | Stores readings and watering events, sends the freeze warning | Same code package as `sipy-api`, a different entry point |
| **Aurora Serverless v2 (PostgreSQL)** | Users, devices, schedules, skipped runs, watering events, readings | A real relational database with constraints and foreign keys; scales down when quiet |
| **RDS Data API** | The Lambdas send SQL over HTTPS instead of a database connection | The Lambdas need no VPC, no connection pool and no database driver in the zip. The database password stays in Secrets Manager. |
| **Cognito** | Sign-up with an email code, sign-in, ID and refresh tokens | Ready-made accounts; API Gateway can check its tokens without any code |
| **API Gateway + Cognito authorizer** | Rejects calls without a valid ID token before they reach the Lambda, and passes the user's `sub` and `email` to it | Authentication is handled in one place; the Lambda only reads the claims |
| **SNS → Firebase Cloud Messaging** | Delivers the freeze warning to the phone | Android push goes through FCM. SNS holds one endpoint per phone token and sends the FCM v1 message. |

### The code inside the Lambdas

Both Lambdas use the same package. See [cloud/README.md](../cloud/README.md#layers) for the layer table. In short: `handlers.py` wires the objects together; `routes.py` handles HTTP; `services.py` holds the rules; `repositories.py` holds all SQL; `gateways.py` and `db.py` wrap the AWS SDK. See [design-patterns.md](design-patterns.md).

## MQTT topics and messages

The thing name is the device codename, for example `SIPY-47AC`. The device uses MQTT over TLS on port 8883 with client ID `SIPY-47AC`.

| Direction (device) | Topic | Payload |
|---|---|---|
| publish | `sipy/SIPY-47AC/telemetry` | a reading or a watering event (below) |
| publish | `$aws/things/SIPY-47AC/shadow/get` | empty |
| subscribe | `$aws/things/SIPY-47AC/shadow/get/accepted` | the whole shadow document |
| subscribe | `$aws/things/SIPY-47AC/shadow/get/rejected` | an error |
| subscribe | `$aws/things/SIPY-47AC/shadow/update/delta` | desired keys that differ from reported |
| publish | `$aws/things/SIPY-47AC/shadow/update` | `{"state":{"reported":{...}}}` |

**Reading** (`measured_at` is left out when the device doesn't know the time yet; the Lambda then uses `received_ms`):

```json
{"type": "reading", "measured_at": "2026-12-24T07:00:00Z", "temperature_c": 4.2, "humidity_pct": 61}
```

**Watering event** (`status` is `done` or `skipped`):

```json
{"type": "watering", "schedule_id": 1, "started_at": "2026-12-24T07:00:00Z", "duration_min": 5, "status": "done"}
```

The IoT rule ([cloud/iot/rule.sql](../cloud/iot/rule.sql)) adds two fields before calling `sipy-telemetry`:

```sql
SELECT *, topic(2) AS codename, timestamp() AS received_ms FROM 'sipy/+/telemetry'
```

**Shadow `desired` state** (written by `sipy-api`; any key may be missing):

```json
{"schedules": [{"id": 1, "start_time": "07:00", "interval_hours": 24, "duration_min": 5}],
 "skipped_runs": [{"schedule_id": 1, "run_at": "2026-12-29T05:00:00Z"}],
 "skip_token": 1766400000000}
```

- `schedules` holds only the **enabled** schedules. It is always sent whole, because the shadow replaces arrays whole.
- `skipped_runs` holds up to 20 upcoming skipped runs, with times in UTC.
- `skip_token` is a new number (milliseconds) on each "skip next watering". The device skips one run whenever it sees a number newer than the last one it used.
- `start_time` is local time on the device (time zone `EET-2EEST`, set in `Config.h`).

## REST API

Base URL: `<API_URL>` (for example `https://<id>.execute-api.us-east-1.amazonaws.com/prod`). Every call needs the header `Authorization: <Cognito ID token>`. Errors come back as `{"error": "..."}`. A call without a valid token is rejected by API Gateway with 401 before it reaches the Lambda.

| Method | Path | Body | Returns |
|---|---|---|---|
| GET | `/devices` | – | the user's devices, each with its latest reading |
| POST | `/devices/claim` | `{"code": "SIPY-47AC-7K3M"}` | 200 device · 400 bad format · 404 unknown device or wrong secret · 409 already linked to another account |
| DELETE | `/devices/{id}` | – | 204 (the device is released; its schedules stay with it) |
| GET | `/devices/{id}/climate?hours=24` | – | readings and min / average / max (`hours` 1–168, default 24) |
| GET | `/devices/{id}/schedules` | – | schedules, each with its `skipped_runs` |
| POST | `/devices/{id}/schedules` | `{"name", "start_time": "HH:MM", "interval_hours", "duration_min", "enabled"}` | 201 schedule |
| PUT | `/devices/{id}/schedules/{sid}` | same fields | 200 schedule |
| DELETE | `/devices/{id}/schedules/{sid}` | – | 204 |
| POST | `/devices/{id}/schedules/{sid}/skips` | `{"run_at": "2026-12-29T05:00:00Z"}` | 201 (only for intervals ≤ 24 h, run in the future, at most 20 upcoming) |
| DELETE | `/devices/{id}/schedules/{sid}/skips?run_at=…` | – | 204 · 404 if that run isn't skipped |
| POST | `/devices/{id}/skip-next` | – | 202 `{"skip_token": …}` |
| GET | `/devices/{id}/waterings?limit=20` | – | watering history (`limit` 1–100, default 20) |
| POST | `/me/push-token` | `{"token": "<FCM token>"}` | 204 |

Schedule rules (from `services.py`): `name` 1–40 characters; `interval_hours` one of 1, 2, 3, 4, 6, 8, 12, 24, 48, 72, 168; `duration_min` 1–60. A device that isn't yours answers 404, the same as one that doesn't exist, so device IDs can't be probed.

## Sequence diagrams

### (a) One wake cycle of the device

The device wakes from its timer, or when someone presses BOOT. It wakes at the next half-hour slot (`TELEMETRY_PERIOD_S` = 30 min) or 30 s before the next watering, whichever comes first.

```mermaid
sequenceDiagram
    participant D as ESP32
    participant S as DHT11
    participant W as Wi-Fi + NTP
    participant M as IoT Core (MQTT)
    participant SH as Device Shadow

    Note over D: Wake (timer or BOOT button)
    D->>D: BOOT held 5 s? → erase Wi-Fi, open setup portal
    D->>S: read temperature + humidity
    D->>W: connect Wi-Fi, sync time (NTP)
    alt no Wi-Fi or no time
        Note over D: continue offline with the stored schedules
    else online
        D->>M: connect (TLS, client ID = thing name)
        D->>M: publish reading to sipy/SIPY-47AC/telemetry
        D->>SH: publish to shadow/get
        SH-->>D: get/accepted (state.desired)
        D->>D: commands: replace schedules, new skip token, skipped runs → save in NVS
        D->>SH: shadow/update {"state":{"reported":{...}}}
    end
    D->>D: is a schedule due now (±2 min)?
    alt skipped run, new skip token, or ≤ 1 °C
        D->>M: publish watering event (status "skipped")
    else
        D->>D: pump on for duration_min, then off
        D->>M: publish watering event (status "done")
    end
    D->>D: apply any update/delta that arrived, report again
    D->>M: disconnect
    Note over D: deep sleep (pump pin held low) until the next slot or 30 s before the next watering
```

If the device has never synced its clock, it does not water at all and tries again in 10 minutes. Without the time, it can't tell when a schedule is due.

### (b) A new schedule travels from the app to the device

```mermaid
sequenceDiagram
    participant A as Android app
    participant G as API Gateway
    participant L as sipy-api
    participant DB as Aurora
    participant SH as Device Shadow
    participant D as ESP32

    A->>G: POST /devices/1/schedules (ID token)
    G->>G: Cognito authorizer checks the token
    G->>L: request + claims (sub, email)
    L->>DB: INSERT INTO schedules
    L->>DB: SELECT enabled schedules, upcoming skipped runs
    L->>SH: UpdateThingShadow desired {schedules, skipped_runs}
    L-->>A: 201 schedule
    Note over D: sleeping…
    D->>SH: shadow/get (next wake)
    SH-->>D: desired with the new schedule
    D->>D: save in NVS ("Saved N schedules")
    D->>SH: shadow/update reported (delta cleared)
```

### (c) The freeze notification

```mermaid
sequenceDiagram
    participant D as ESP32
    participant M as IoT Core
    participant R as IoT rule
    participant T as sipy-telemetry
    participant DB as Aurora
    participant SNS as SNS
    participant F as FCM
    participant P as Phone

    D->>M: reading {"temperature_c": 0.6, ...}
    M->>R: sipy/SIPY-47AC/telemetry
    R->>T: message + codename + received_ms
    T->>DB: find device, mark last_seen_at
    T->>DB: previous latest reading
    T->>DB: INSERT reading
    alt now ≤ 1.0 °C and the previous reading was above
        T->>DB: push_endpoint_arn of the device owner
        T->>SNS: Publish (fcmV1Message with notification + data)
        SNS->>F: FCM v1 message
        F->>P: "Sipy: risk of freezing"
    else still freezing, or warm
        Note over T: no notification (warn once per cold spell)
    end
```

The threshold is `FREEZE_THRESHOLD_C` (default 1.0) on `sipy-telemetry`, and `FROST_LIMIT_C` = 1.0 in the firmware. Without `PUSH_PLATFORM_APP_ARN` the warning only goes to the Lambda's log.

### (d) Sign-up, sign-in and token refresh

```mermaid
sequenceDiagram
    participant A as Android app
    participant C as Cognito
    participant G as API Gateway
    participant L as sipy-api

    A->>C: SignUp (email, password)
    C-->>A: code sent by email
    A->>C: ConfirmSignUp (6-digit code)
    A->>C: InitiateAuth USER_PASSWORD_AUTH
    C-->>A: ID token, refresh token, ExpiresIn
    Note over A: store tokens and the expiry time
    A->>G: GET /devices (Authorization: ID token)
    G->>L: claims
    L->>L: users row created on first call (cognito_sub)
    A->>L: POST /me/push-token (FCM token)
    Note over A: later: the ID token expires within 60 s
    A->>C: InitiateAuth REFRESH_TOKEN_AUTH
    C-->>A: new ID token (same refresh token)
    A->>G: request with the new token
    alt API still answers 401
        A->>C: refresh once and retry
    else refresh token rejected
        Note over A: clear tokens → sign-in screen
    end
```

More on the app side: [android/README.md → Staying signed in](../android/README.md#staying-signed-in).
