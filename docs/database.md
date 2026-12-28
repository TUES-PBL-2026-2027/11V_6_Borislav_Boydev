# Database

Sipy stores its data in **Aurora Serverless v2 (PostgreSQL)**, in a database called `sipy`. The Lambdas reach it through the RDS Data API. The whole schema is in [cloud/db/schema.sql](../cloud/db/schema.sql). Running it **drops all six tables first**, so it deletes existing data.

```mermaid
erDiagram
    users ||--o{ devices : "owns (user_id)"
    devices ||--o{ schedules : "has (device_id)"
    schedules ||--o{ skipped_runs : "skips (schedule_id)"
    devices ||--o{ watering_events : "logged (device_id)"
    schedules |o--o{ watering_events : "started by (schedule_id)"
    devices ||--o{ sensor_readings : "measured (device_id)"

    users {
        SERIAL id PK
        TEXT cognito_sub UK "NOT NULL"
        TEXT email "NOT NULL"
        TIMESTAMPTZ created_at "NOT NULL, default now()"
        TEXT fcm_token
        TEXT push_endpoint_arn
    }
    devices {
        SERIAL id PK
        INT user_id FK "NULL until claimed; ON DELETE SET NULL"
        TEXT codename UK "NOT NULL, = IoT thing name"
        TEXT name
        TIMESTAMPTZ created_at "NOT NULL, default now()"
        TEXT claim_secret "SHA-256 hex of the sticker secret"
        TIMESTAMPTZ last_seen_at
    }
    schedules {
        SERIAL id PK
        INT device_id FK "NOT NULL; ON DELETE CASCADE"
        TEXT name "NOT NULL"
        TIME start_time "NOT NULL"
        INT interval_hours "NOT NULL, 1,2,3,4,6,8,12,24,48,72,168"
        INT duration_min "NOT NULL, 1..60"
        BOOLEAN enabled "NOT NULL, default TRUE"
    }
    skipped_runs {
        SERIAL id PK
        INT schedule_id FK "NOT NULL; ON DELETE CASCADE"
        TIMESTAMPTZ run_at "NOT NULL; UNIQUE with schedule_id"
    }
    watering_events {
        SERIAL id PK
        INT device_id FK "NOT NULL; ON DELETE CASCADE"
        INT schedule_id FK "ON DELETE SET NULL"
        TIMESTAMPTZ started_at "NOT NULL"
        INT duration_min "NOT NULL"
        TEXT status "NOT NULL, done | skipped"
    }
    sensor_readings {
        SERIAL id PK
        INT device_id FK "NOT NULL; ON DELETE CASCADE"
        TIMESTAMPTZ measured_at "NOT NULL"
        REAL temperature_c "NOT NULL"
        REAL humidity_pct "NOT NULL"
    }
```

## Tables

### `users`

One row per person who has used the API. Nobody inserts users by hand. The first API call with a new Cognito user creates the row (`UserRepository.get_or_create`), keyed by `cognito_sub`, the user's permanent ID in Cognito. The email can change in Cognito; the `sub` can't. `fcm_token` is the phone's Firebase token from `POST /me/push-token`. `push_endpoint_arn` is the SNS endpoint created for that token. It is empty until the SNS platform application is configured. There is one endpoint per user, so the last phone that signed in gets the notifications.

### `devices`

One row per physical Sipy, added once with [cloud/db/seed.sql](../cloud/db/seed.sql). `codename` (for example `SIPY-47AC`) is the same as the AWS IoT thing name and the MQTT client ID, which is how telemetry is matched to the row. `user_id` is `NULL` until someone claims the device. The claim sets it only if it is still `NULL` (`… WHERE user_id IS NULL`), so two people can't claim the same device at the same moment. Removing the device in the app sets it back to `NULL`; its schedules stay. If the user row is deleted, `ON DELETE SET NULL` releases the device instead of deleting it, because the hardware still exists. `last_seen_at` is updated on every telemetry message.

**Why `claim_secret` is a hash.** The sticker code `SIPY-47AC-7K3M` is the codename plus a 4-character secret. Anyone who can read the table should not be able to claim devices, so only `sha256(upper(secret))` is stored as hex. The API hashes what the user typed and compares the two in constant time (`hmac.compare_digest`). It answers "Device code not recognised" both for an unknown device and for a wrong secret, so the code can't be guessed one half at a time.

### `schedules`

Watering plans for a device. `start_time` is local time on the device. `interval_hours` is limited by a `CHECK` to the values the app offers, and `duration_min` to 1–60, the same as the firmware's `MAX_DURATION_MIN`. `ON DELETE CASCADE` deletes a device's schedules with the device. Only rows with `enabled = TRUE` are sent to the device's shadow.

### `skipped_runs`

Single planned runs the user chose not to water, stored as the run's start time in UTC. `UNIQUE (schedule_id, run_at)` makes skipping the same run twice harmless. `ON DELETE CASCADE` removes them with their schedule. The API allows them only for schedules every 24 h or more often, and keeps at most 20 upcoming ones per device, which is the same limit as `MAX_SKIPPED_RUNS` in the firmware. The index on `run_at` supports "upcoming skipped runs".

### `watering_events`

What the device actually did: one row per run, with `status` `done` or `skipped`. `ON DELETE SET NULL` on `schedule_id` keeps the history when a schedule is deleted.

**Why it keeps its own `duration_min`.** The schedule can be edited or deleted later. Copying the duration into the event keeps the history true: a run that watered 5 minutes stays 5 minutes, even if the schedule now says 10, or no longer exists.

### `sensor_readings`

Temperature and humidity from the DHT11, one row per wake (about every 30 minutes). `measured_at` comes from the device. If the device doesn't know the time yet, the time the message arrived is used instead. The freeze warning compares each new reading with the previous one, so it is sent only once per cold spell.

## Indexes

The app always asks for "rows of one device, newest first", so both history tables have a matching index:

| Index | Columns |
|---|---|
| `idx_readings_device_time` | `sensor_readings (device_id, measured_at DESC)` |
| `idx_events_device_time` | `watering_events (device_id, started_at DESC)` |
| `idx_skipped_runs_time` | `skipped_runs (run_at)` |
