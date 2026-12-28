-- Sipy database schema (Aurora Serverless v2, PostgreSQL).
-- Run in the RDS Query Editor, connected to the "sipy" database.
-- WARNING: the DROP statements delete all existing Sipy data.

DROP TABLE IF EXISTS skipped_runs, sensor_readings, watering_events, schedules, devices, users CASCADE;

-- People who signed in through Cognito; cognito_sub links the row to the Cognito user.
CREATE TABLE users (
    id                 SERIAL PRIMARY KEY,
    cognito_sub        TEXT NOT NULL UNIQUE,
    email              TEXT NOT NULL,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    fcm_token          TEXT,
    push_endpoint_arn  TEXT                               -- SNS endpoint of the user's phone
);

-- One row per physical Sipy; user_id is NULL until someone claims it with the sticker code.
CREATE TABLE devices (
    id            SERIAL PRIMARY KEY,
    user_id       INT REFERENCES users (id) ON DELETE SET NULL,
    codename      TEXT NOT NULL UNIQUE,                  -- Thing name in AWS IoT Core
    name          TEXT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    claim_secret  TEXT,                                  -- SHA-256 hash of the sticker secret
    last_seen_at  TIMESTAMPTZ
);

CREATE TABLE schedules (
    id              SERIAL PRIMARY KEY,
    device_id       INT NOT NULL REFERENCES devices (id) ON DELETE CASCADE,
    name            TEXT NOT NULL,
    start_time      TIME NOT NULL,
    interval_hours  INT NOT NULL CHECK (interval_hours IN (1, 2, 3, 4, 6, 8, 12, 24, 48, 72, 168)),
    duration_min    INT NOT NULL CHECK (duration_min BETWEEN 1 AND 60),
    enabled         BOOLEAN NOT NULL DEFAULT TRUE
);

-- Single planned runs the user chose to skip.
CREATE TABLE skipped_runs (
    id           SERIAL PRIMARY KEY,
    schedule_id  INT NOT NULL REFERENCES schedules (id) ON DELETE CASCADE,
    run_at       TIMESTAMPTZ NOT NULL,
    UNIQUE (schedule_id, run_at)
);

CREATE TABLE watering_events (
    id            SERIAL PRIMARY KEY,
    device_id     INT NOT NULL REFERENCES devices (id) ON DELETE CASCADE,
    schedule_id   INT REFERENCES schedules (id) ON DELETE SET NULL,
    started_at    TIMESTAMPTZ NOT NULL,
    duration_min  INT NOT NULL,
    status        TEXT NOT NULL CHECK (status IN ('done', 'skipped'))
);

CREATE TABLE sensor_readings (
    id             SERIAL PRIMARY KEY,
    device_id      INT NOT NULL REFERENCES devices (id) ON DELETE CASCADE,
    measured_at    TIMESTAMPTZ NOT NULL,
    temperature_c  REAL NOT NULL,
    humidity_pct   REAL NOT NULL
);

-- The app always asks for "rows of one device, newest first".
CREATE INDEX idx_readings_device_time ON sensor_readings (device_id, measured_at DESC);
CREATE INDEX idx_events_device_time   ON watering_events (device_id, started_at DESC);
CREATE INDEX idx_skipped_runs_time    ON skipped_runs (run_at);
