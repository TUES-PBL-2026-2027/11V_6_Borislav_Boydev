"""Business rules. No SQL and no AWS calls here: those come in through the constructors."""

import hashlib
import hmac
import re
import time
from datetime import datetime, timezone

from .errors import BadRequest, Conflict, NotFound

ALLOWED_INTERVAL_HOURS = (1, 2, 3, 4, 6, 8, 12, 24, 48, 72, 168)
MIN_DURATION_MIN = 1
MAX_DURATION_MIN = 60
MAX_NAME_LENGTH = 40
DEFAULT_CLIMATE_HOURS = 24
MAX_CLIMATE_HOURS = 24 * 7
DEFAULT_WATERING_LIMIT = 20
MAX_WATERING_LIMIT = 100
WATERING_STATUSES = ("done", "skipped")
_START_TIME_PATTERN = re.compile(r"^([01]\d|2[0-3]):[0-5]\d$")
# Sticker code: codename (as the IoT Thing name) + a 4-character secret, e.g. SIPY-47AC-C3PO.
_DEVICE_CODE_PATTERN = re.compile(r"^(SIPY-[0-9A-F]{4})-([0-9A-Z]{4})$")
# The device keeps at most this many skipped runs in flash, so the shadow never sends more.
MAX_SKIPPED_RUNS = 20
# For longer intervals the app and the device may anchor runs on different days, so a single run
# could be skipped on one side and not the other.
MAX_SKIPPABLE_INTERVAL_HOURS = 24
INVALID_CODE_MESSAGE = "Device code not recognised"


def validate_schedule(data):
    """Checks a schedule from the app and returns only the fields we store."""
    if not isinstance(data, dict):
        raise BadRequest("Body must be a JSON object")

    name = str(data.get("name", "")).strip()
    if not 1 <= len(name) <= MAX_NAME_LENGTH:
        raise BadRequest(f"name must be 1-{MAX_NAME_LENGTH} characters")

    start_time = str(data.get("start_time", ""))
    if not _START_TIME_PATTERN.match(start_time):
        raise BadRequest("start_time must be HH:MM (24h)")

    interval_hours = data.get("interval_hours")
    if interval_hours not in ALLOWED_INTERVAL_HOURS or isinstance(interval_hours, bool):
        raise BadRequest(
            f"interval_hours must be one of {list(ALLOWED_INTERVAL_HOURS)}"
        )

    duration_min = data.get("duration_min")
    if (
        not _is_int(duration_min)
        or not MIN_DURATION_MIN <= duration_min <= MAX_DURATION_MIN
    ):
        raise BadRequest(f"duration_min must be {MIN_DURATION_MIN}-{MAX_DURATION_MIN}")

    enabled = data.get("enabled", True)
    if not isinstance(enabled, bool):
        raise BadRequest("enabled must be true or false")

    return {
        "name": name,
        "start_time": start_time,
        "interval_hours": interval_hours,
        "duration_min": duration_min,
        "enabled": enabled,
    }


def parse_bounded_int(raw, default, minimum, maximum, field):
    if raw is None:
        return default
    try:
        value = int(raw)
    except (TypeError, ValueError):
        raise BadRequest(f"{field} must be a whole number") from None
    if not minimum <= value <= maximum:
        raise BadRequest(f"{field} must be {minimum}-{maximum}")
    return value


def parse_device_code(code):
    """Splits a sticker code into (codename, secret), or raises BadRequest."""
    match = _DEVICE_CODE_PATTERN.match(str(code or "").strip().upper())
    if not match:
        raise BadRequest("code must look like SIPY-XXXX-XXXX")
    return match.group(1), match.group(2)


def hash_claim_secret(secret):
    return hashlib.sha256(secret.upper().encode("utf-8")).hexdigest()


def parse_run_at(raw, now):
    """Validates a planned run time from the app and returns it as a UTC ISO string (minute precision)."""
    try:
        run_at = datetime.fromisoformat(str(raw).replace("Z", "+00:00"))
    except ValueError:
        raise BadRequest(
            "run_at must be an ISO-8601 time, e.g. 2026-12-29T05:00:00Z"
        ) from None
    if run_at.tzinfo is None:
        raise BadRequest("run_at must include a time zone (use Z for UTC)")
    run_at = run_at.astimezone(timezone.utc)
    if run_at.second or run_at.microsecond:
        raise BadRequest("run_at must be on a whole minute")
    if run_at <= now:
        raise BadRequest("run_at must be in the future")
    return run_at.strftime("%Y-%m-%dT%H:%M:%SZ")


def _is_int(value):
    return isinstance(value, int) and not isinstance(value, bool)


class DeviceService:
    def __init__(self, devices, readings):
        self._devices = devices
        self._readings = readings

    def list_with_latest(self, user_id):
        return [
            self._for_app(device) for device in self._devices.list_for_user(user_id)
        ]

    def claim(self, user_id, code):
        codename, secret = parse_device_code(code)
        device = self._devices.find_for_claim(codename)
        stored_hash = (device or {}).get("claim_secret") or ""
        # Same answer for "no such device" and "wrong secret", so codes can't be guessed one part at a time.
        if device is None or not hmac.compare_digest(
            stored_hash, hash_claim_secret(secret)
        ):
            raise NotFound(INVALID_CODE_MESSAGE)
        if device["user_id"] == user_id:
            return self._for_app(device)
        if device["user_id"] is not None:
            raise Conflict("This device is already linked to another account")
        claimed = self._devices.claim(device["id"], user_id)
        if claimed is None:
            raise Conflict("This device is already linked to another account")
        return self._for_app(claimed)

    def release(self, user_id, device_id):
        if not self._devices.release(device_id, user_id):
            raise NotFound("Device not found")

    def _for_app(self, device):
        device = {
            key: value
            for key, value in device.items()
            if key not in ("user_id", "claim_secret")
        }
        device["latest"] = self._readings.latest(device["id"])
        return device

    def require_owned(self, user_id, device_id):
        device = self._devices.find_owned(device_id, user_id)
        if device is None:
            # Same answer for "doesn't exist" and "not yours", so ids can't be probed.
            raise NotFound("Device not found")
        return device


class ScheduleService:
    def __init__(self, schedules, skipped_runs, shadow, clock=time.time):
        self._schedules = schedules
        self._skipped_runs = skipped_runs
        self._shadow = shadow
        self._clock = clock

    def list(self, device):
        skipped = self._skipped_runs.upcoming_for_device(device["id"], MAX_SKIPPED_RUNS)
        schedules = self._schedules.list_for_device(device["id"])
        for schedule in schedules:
            schedule["skipped_runs"] = [
                s["run_at"] for s in skipped if s["schedule_id"] == schedule["id"]
            ]
        return schedules

    def create(self, device, data):
        schedule = self._schedules.create(device["id"], validate_schedule(data))
        self._sync_shadow(device)
        return schedule

    def update(self, device, schedule_id, data):
        schedule = self._schedules.update(
            device["id"], schedule_id, validate_schedule(data)
        )
        if schedule is None:
            raise NotFound("Schedule not found")
        self._sync_shadow(device)
        return schedule

    def delete(self, device, schedule_id):
        if not self._schedules.delete(device["id"], schedule_id):
            raise NotFound("Schedule not found")
        self._sync_shadow(device)

    def skip_next(self, device):
        # A new token each time: the device skips one watering whenever the token changes.
        token = int(self._clock() * 1000)
        self._shadow.update_desired(device["codename"], {"skip_token": token})
        return token

    def skip_run(self, device, schedule_id, raw_run_at):
        schedule = self._require_schedule(device, schedule_id)
        if schedule["interval_hours"] > MAX_SKIPPABLE_INTERVAL_HOURS:
            raise BadRequest(
                f"Single runs can only be skipped for intervals up to {MAX_SKIPPABLE_INTERVAL_HOURS} h"
            )
        run_at = parse_run_at(raw_run_at, self._now())
        if (
            len(self._skipped_runs.upcoming_for_device(device["id"], MAX_SKIPPED_RUNS))
            >= MAX_SKIPPED_RUNS
        ):
            raise BadRequest(f"At most {MAX_SKIPPED_RUNS} upcoming runs can be skipped")
        self._skipped_runs.add(schedule_id, run_at)
        self._sync_shadow(device)
        return {"schedule_id": schedule_id, "run_at": run_at}

    def unskip_run(self, device, schedule_id, raw_run_at):
        self._require_schedule(device, schedule_id)
        run_at = parse_run_at(raw_run_at, self._now())
        if not self._skipped_runs.remove(schedule_id, run_at):
            raise NotFound("This run is not skipped")
        self._sync_shadow(device)

    def _require_schedule(self, device, schedule_id):
        schedule = next(
            (
                s
                for s in self._schedules.list_for_device(device["id"])
                if s["id"] == schedule_id
            ),
            None,
        )
        if schedule is None:
            raise NotFound("Schedule not found")
        return schedule

    def _now(self):
        return datetime.fromtimestamp(self._clock(), tz=timezone.utc)

    def _sync_shadow(self, device):
        # Arrays in a shadow are replaced whole, so we always send the full lists.
        enabled = [
            {
                key: s[key]
                for key in ("id", "start_time", "interval_hours", "duration_min")
            }
            for s in self._schedules.list_enabled(device["id"])
        ]
        skipped = self._skipped_runs.upcoming_for_device(device["id"], MAX_SKIPPED_RUNS)
        self._shadow.update_desired(
            device["codename"], {"schedules": enabled, "skipped_runs": skipped}
        )


class PushService:
    """Remembers where to send a user's push notifications."""

    def __init__(self, users, push_gateway):
        self._users = users
        self._push_gateway = (
            push_gateway  # None until the SNS platform application exists
        )

    def register(self, user_id, data):
        token = (
            str((data or {}).get("token", "")).strip() if isinstance(data, dict) else ""
        )
        if not token:
            raise BadRequest("token is required")
        endpoint_arn = (
            self._push_gateway.endpoint_for(token) if self._push_gateway else None
        )
        self._users.save_push_target(user_id, token, endpoint_arn)


class ClimateService:
    def __init__(self, readings):
        self._readings = readings

    def history(self, device, hours):
        rows = self._readings.since_hours(device["id"], hours)
        return {
            "readings": rows,
            "temperature": _summary([r["temperature_c"] for r in rows]),
            "humidity": _summary([r["humidity_pct"] for r in rows]),
        }


def _summary(values):
    if not values:
        return None
    return {
        "min": min(values),
        "avg": round(sum(values) / len(values), 1),
        "max": max(values),
    }


class TelemetryService:
    """Handles messages from the IoT rule: readings and watering events."""

    def __init__(
        self, devices, readings, waterings, notifier, freeze_threshold_c, logger
    ):
        self._devices = devices
        self._readings = readings
        self._waterings = waterings
        self._notifier = notifier
        self._freeze_threshold_c = freeze_threshold_c
        self._log = logger

    def ingest(self, message):
        device = self._devices.find_by_codename(message.get("codename", ""))
        if device is None:
            self._log.warning(
                "Telemetry from unknown device: %s", message.get("codename")
            )
            return "unknown_device"

        self._devices.mark_seen(device["id"])
        kind = message.get("type", "reading")
        if kind == "reading":
            self._store_reading(device, message)
        elif kind == "watering":
            self._store_watering(device, message)
        else:
            self._log.warning(
                "Unknown telemetry type %r from %s", kind, device["codename"]
            )
            return "unknown_type"
        return kind

    def _store_reading(self, device, message):
        temperature = _number(message, "temperature_c")
        humidity = _number(message, "humidity_pct")
        previous = self._readings.latest(device["id"])
        measured_at = message.get("measured_at") or _iso_from_ms(
            message.get("received_ms")
        )
        self._readings.add(device["id"], measured_at, temperature, humidity)

        # Warn once when it crosses into freezing, not on every cold reading.
        was_freezing = (
            previous is not None
            and previous["temperature_c"] <= self._freeze_threshold_c
        )
        if temperature <= self._freeze_threshold_c and not was_freezing:
            self._log.info("Freeze warning triggered for %s: %.1f °C", device["codename"], temperature)
            self._notifier.freeze_warning(device, temperature)

    def _store_watering(self, device, message):
        status = message.get("status")
        if status not in WATERING_STATUSES:
            raise ValueError(f"status must be one of {WATERING_STATUSES}")
        self._waterings.add(
            device["id"],
            {
                "schedule_id": message.get("schedule_id"),
                "started_at": message.get("started_at")
                or _iso_from_ms(message.get("received_ms")),
                "duration_min": int(message.get("duration_min", 0)),
                "status": status,
            },
        )


def _number(message, field):
    value = message.get(field)
    if not isinstance(value, (int, float)) or isinstance(value, bool):
        raise ValueError(f"{field} must be a number")
    return float(value)


def _iso_from_ms(epoch_ms):
    seconds = (epoch_ms / 1000) if epoch_ms else time.time()
    return datetime.fromtimestamp(seconds, tz=timezone.utc).isoformat()
