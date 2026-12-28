"""Data access. This is the only place in the backend that contains SQL."""

# Timestamps and times are sent as strings and cast in SQL, so the Data API needs no type hints.


class UserRepository:
    def __init__(self, db):
        self._db = db

    def get_or_create(self, cognito_sub, email):
        row = self._db.query_one(
            "INSERT INTO users (cognito_sub, email) VALUES (:sub, :email) "
            "ON CONFLICT (cognito_sub) DO UPDATE SET email = EXCLUDED.email "
            "RETURNING id",
            sub=cognito_sub, email=email,
        )
        return row["id"]

    def save_push_target(self, user_id, fcm_token, endpoint_arn):
        self._db.execute(
            "UPDATE users SET fcm_token = :token, push_endpoint_arn = :endpoint WHERE id = :id",
            id=user_id, token=fcm_token, endpoint=endpoint_arn,
        )

    def push_endpoint_of_device_owner(self, device_id):
        row = self._db.query_one(
            "SELECT u.push_endpoint_arn FROM users u JOIN devices d ON d.user_id = u.id WHERE d.id = :device_id",
            device_id=device_id,
        )
        return row["push_endpoint_arn"] if row else None


class DeviceRepository:
    _COLUMNS = "id, codename, name, user_id, last_seen_at"

    def __init__(self, db):
        self._db = db

    def list_for_user(self, user_id):
        return self._db.query(
            f"SELECT {self._COLUMNS} FROM devices WHERE user_id = :user_id ORDER BY id",
            user_id=user_id,
        )

    def find_owned(self, device_id, user_id):
        return self._db.query_one(
            f"SELECT {self._COLUMNS} FROM devices WHERE id = :id AND user_id = :user_id",
            id=device_id, user_id=user_id,
        )

    def find_by_codename(self, codename):
        return self._db.query_one(
            f"SELECT {self._COLUMNS} FROM devices WHERE codename = :codename",
            codename=codename,
        )

    def find_for_claim(self, codename):
        return self._db.query_one(
            f"SELECT {self._COLUMNS}, claim_secret FROM devices WHERE codename = :codename",
            codename=codename,
        )

    def claim(self, device_id, user_id):
        # "user_id IS NULL" makes the claim atomic: two users can't take the same device at once.
        return self._db.query_one(
            "UPDATE devices SET user_id = :user_id WHERE id = :id AND user_id IS NULL "
            f"RETURNING {self._COLUMNS}",
            id=device_id, user_id=user_id,
        )

    def release(self, device_id, user_id):
        return self._db.execute(
            "UPDATE devices SET user_id = NULL WHERE id = :id AND user_id = :user_id",
            id=device_id, user_id=user_id,
        ) > 0

    def mark_seen(self, device_id):
        self._db.execute("UPDATE devices SET last_seen_at = now() WHERE id = :id", id=device_id)


class ScheduleRepository:
    _COLUMNS = ("id, name, to_char(start_time, 'HH24:MI') AS start_time, "
                "interval_hours, duration_min, enabled")

    def __init__(self, db):
        self._db = db

    def list_for_device(self, device_id):
        return self._db.query(
            f"SELECT {self._COLUMNS} FROM schedules WHERE device_id = :device_id ORDER BY start_time",
            device_id=device_id,
        )

    def list_enabled(self, device_id):
        return [s for s in self.list_for_device(device_id) if s["enabled"]]

    def create(self, device_id, schedule):
        return self._db.query_one(
            "INSERT INTO schedules (device_id, name, start_time, interval_hours, duration_min, enabled) "
            "VALUES (:device_id, :name, CAST(:start_time AS TIME), :interval_hours, :duration_min, :enabled) "
            f"RETURNING {self._COLUMNS}",
            device_id=device_id, **schedule,
        )

    def update(self, device_id, schedule_id, schedule):
        return self._db.query_one(
            "UPDATE schedules SET name = :name, start_time = CAST(:start_time AS TIME), "
            "interval_hours = :interval_hours, duration_min = :duration_min, enabled = :enabled "
            "WHERE id = :id AND device_id = :device_id "
            f"RETURNING {self._COLUMNS}",
            id=schedule_id, device_id=device_id, **schedule,
        )

    def delete(self, device_id, schedule_id):
        return self._db.execute(
            "DELETE FROM schedules WHERE id = :id AND device_id = :device_id",
            id=schedule_id, device_id=device_id,
        ) > 0


class SkippedRunRepository:
    _COLUMNS = "schedule_id, to_char(run_at AT TIME ZONE 'UTC', 'YYYY-MM-DD\"T\"HH24:MI:SS\"Z\"') AS run_at"

    def __init__(self, db):
        self._db = db

    def add(self, schedule_id, run_at):
        self._db.execute(
            "INSERT INTO skipped_runs (schedule_id, run_at) VALUES (:schedule_id, CAST(:run_at AS TIMESTAMPTZ)) "
            "ON CONFLICT (schedule_id, run_at) DO NOTHING",
            schedule_id=schedule_id, run_at=run_at,
        )

    def remove(self, schedule_id, run_at):
        return self._db.execute(
            "DELETE FROM skipped_runs WHERE schedule_id = :schedule_id AND run_at = CAST(:run_at AS TIMESTAMPTZ)",
            schedule_id=schedule_id, run_at=run_at,
        ) > 0

    def upcoming_for_device(self, device_id, limit):
        return self._db.query(
            f"SELECT {self._COLUMNS} FROM skipped_runs "
            "WHERE run_at > now() AND schedule_id IN (SELECT id FROM schedules WHERE device_id = :device_id) "
            "ORDER BY run_at LIMIT :limit",
            device_id=device_id, limit=limit,
        )


class ReadingRepository:
    def __init__(self, db):
        self._db = db

    def add(self, device_id, measured_at, temperature_c, humidity_pct):
        self._db.execute(
            "INSERT INTO sensor_readings (device_id, measured_at, temperature_c, humidity_pct) "
            "VALUES (:device_id, CAST(:measured_at AS TIMESTAMPTZ), :temperature_c, :humidity_pct)",
            device_id=device_id, measured_at=measured_at,
            temperature_c=temperature_c, humidity_pct=humidity_pct,
        )

    def latest(self, device_id):
        return self._db.query_one(
            "SELECT measured_at, temperature_c, humidity_pct FROM sensor_readings "
            "WHERE device_id = :device_id ORDER BY measured_at DESC LIMIT 1",
            device_id=device_id,
        )

    def since_hours(self, device_id, hours):
        return self._db.query(
            "SELECT measured_at, temperature_c, humidity_pct FROM sensor_readings "
            "WHERE device_id = :device_id AND measured_at > now() - CAST(:hours AS INT) * INTERVAL '1 hour' "
            "ORDER BY measured_at",
            device_id=device_id, hours=hours,
        )


class WateringEventRepository:
    def __init__(self, db):
        self._db = db

    def add(self, device_id, event):
        self._db.execute(
            "INSERT INTO watering_events (device_id, schedule_id, started_at, duration_min, status) "
            "VALUES (:device_id, :schedule_id, CAST(:started_at AS TIMESTAMPTZ), :duration_min, :status)",
            device_id=device_id, **event,
        )

    def recent(self, device_id, limit):
        return self._db.query(
            "SELECT id, schedule_id, started_at, duration_min, status FROM watering_events "
            "WHERE device_id = :device_id ORDER BY started_at DESC LIMIT :limit",
            device_id=device_id, limit=limit,
        )
