"""In-memory stand-ins for the repositories and AWS gateways, used by the unit tests."""

import logging


class FakeDevices:
    def __init__(self, devices):
        self._devices = {d["id"]: dict(d) for d in devices}
        self.seen = []

    def list_for_user(self, user_id):
        return [dict(d) for d in self._devices.values() if d["user_id"] == user_id]

    def find_owned(self, device_id, user_id):
        device = self._devices.get(device_id)
        return dict(device) if device and device["user_id"] == user_id else None

    def find_by_codename(self, codename):
        return next(
            (dict(d) for d in self._devices.values() if d["codename"] == codename), None
        )

    def find_for_claim(self, codename):
        return self.find_by_codename(codename)

    def claim(self, device_id, user_id):
        device = self._devices.get(device_id)
        if device is None or device["user_id"] is not None:
            return None
        device["user_id"] = user_id
        return dict(device)

    def release(self, device_id, user_id):
        device = self._devices.get(device_id)
        if device is None or device["user_id"] != user_id:
            return False
        device["user_id"] = None
        return True

    def owner_of(self, device_id):
        return self._devices[device_id]["user_id"]

    def mark_seen(self, device_id):
        self.seen.append(device_id)


class FakeSchedules:
    def __init__(self):
        self._rows = {}
        self._next_id = 1

    def list_for_device(self, device_id):
        return [dict(r) for r in self._rows.values() if r["device_id"] == device_id]

    def list_enabled(self, device_id):
        return [r for r in self.list_for_device(device_id) if r["enabled"]]

    def create(self, device_id, schedule):
        row = {"id": self._next_id, "device_id": device_id, **schedule}
        self._rows[self._next_id] = row
        self._next_id += 1
        return dict(row)

    def update(self, device_id, schedule_id, schedule):
        row = self._rows.get(schedule_id)
        if row is None or row["device_id"] != device_id:
            return None
        row.update(schedule)
        return dict(row)

    def delete(self, device_id, schedule_id):
        row = self._rows.get(schedule_id)
        if row is None or row["device_id"] != device_id:
            return False
        del self._rows[schedule_id]
        return True


class FakeSkippedRuns:
    def __init__(self, schedules):
        self._schedules = schedules
        self.rows = []

    def add(self, schedule_id, run_at):
        row = {"schedule_id": schedule_id, "run_at": run_at}
        if row not in self.rows:
            self.rows.append(row)

    def remove(self, schedule_id, run_at):
        row = {"schedule_id": schedule_id, "run_at": run_at}
        if row not in self.rows:
            return False
        self.rows.remove(row)
        return True

    def upcoming_for_device(self, device_id, limit):
        own_ids = {s["id"] for s in self._schedules.list_for_device(device_id)}
        return sorted(
            (dict(r) for r in self.rows if r["schedule_id"] in own_ids),
            key=lambda r: r["run_at"],
        )[:limit]


class FakeReadings:
    def __init__(self, rows=None):
        self.rows = list(rows or [])

    def add(self, device_id, measured_at, temperature_c, humidity_pct):
        self.rows.append(
            {
                "device_id": device_id,
                "measured_at": measured_at,
                "temperature_c": temperature_c,
                "humidity_pct": humidity_pct,
            }
        )

    def latest(self, device_id):
        own = [r for r in self.rows if r["device_id"] == device_id]
        return own[-1] if own else None

    def since_hours(self, device_id, hours):
        return [r for r in self.rows if r["device_id"] == device_id]


class FakeWaterings:
    def __init__(self):
        self.rows = []

    def add(self, device_id, event):
        self.rows.append({"device_id": device_id, **event})

    def recent(self, device_id, limit):
        return [r for r in self.rows if r["device_id"] == device_id][:limit]


class FakeShadow:
    def __init__(self):
        self.updates = []

    def update_desired(self, thing_name, desired):
        self.updates.append((thing_name, desired))


class FakeNotifier:
    def __init__(self):
        self.warnings = []

    def freeze_warning(self, device, temperature_c):
        self.warnings.append((device["codename"], temperature_c))


class FakeUsers:
    def __init__(self, devices=None):
        self._devices = devices
        self.push_targets = {}

    def get_or_create(self, cognito_sub, email):
        return {"sub-alice": 1, "sub-bob": 2}[cognito_sub]

    def save_push_target(self, user_id, fcm_token, endpoint_arn):
        self.push_targets[user_id] = (fcm_token, endpoint_arn)

    def push_endpoint_of_device_owner(self, device_id):
        owner = self._devices.owner_of(device_id) if self._devices else None
        return self.push_targets.get(owner, (None, None))[1]


class FakePushGateway:
    def __init__(self):
        self.sent = []

    def endpoint_for(self, fcm_token):
        return f"arn:aws:sns:test:endpoint/{fcm_token}"

    def send(self, endpoint_arn, title, body, data):
        self.sent.append((endpoint_arn, title, body, data))


QUIET_LOGGER = logging.getLogger("sipy-tests")
QUIET_LOGGER.addHandler(logging.NullHandler())
QUIET_LOGGER.propagate = False

ALICE_DEVICE = {
    "id": 1,
    "user_id": 1,
    "codename": "SIPY-47AC",
    "name": "Градина",
    "last_seen_at": None,
}
# Sticker secret "C3PO" hashed with SHA-256, as stored in devices.claim_secret.
UNCLAIMED_DEVICE = {
    "id": 2,
    "user_id": None,
    "codename": "SIPY-B0B0",
    "name": "Нова",
    "last_seen_at": None,
    "claim_secret": "be42a1339f42c648e57c78586c631f3322cb9c4c3060b812e9a82eb55e8a5425",
}
