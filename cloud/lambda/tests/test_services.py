import unittest

from sipy.errors import BadRequest, NotFound
from sipy.services import (
    ClimateService,
    DeviceService,
    ScheduleService,
    TelemetryService,
    validate_schedule,
)

from tests.fakes import (
    ALICE_DEVICE,
    QUIET_LOGGER,
    FakeDevices,
    FakeNotifier,
    FakeReadings,
    FakeSchedules,
    FakeShadow,
    FakeSkippedRuns,
    FakeWaterings,
)

VALID = {
    "name": "Сутрин",
    "start_time": "07:00",
    "interval_hours": 24,
    "duration_min": 5,
}


class ValidateScheduleTest(unittest.TestCase):
    def test_valid_schedule_defaults_to_enabled(self):
        self.assertTrue(validate_schedule(VALID)["enabled"])

    def test_rejects_interval_outside_allowed_steps(self):
        with self.assertRaises(BadRequest):
            validate_schedule({**VALID, "interval_hours": 5})

    def test_rejects_duration_above_maximum(self):
        with self.assertRaises(BadRequest):
            validate_schedule({**VALID, "duration_min": 61})

    def test_rejects_boolean_as_duration(self):
        with self.assertRaises(BadRequest):
            validate_schedule({**VALID, "duration_min": True})

    def test_rejects_invalid_start_time(self):
        for bad in ("7:00", "24:00", "07:60", "morning"):
            with self.subTest(start_time=bad), self.assertRaises(BadRequest):
                validate_schedule({**VALID, "start_time": bad})

    def test_rejects_blank_name(self):
        with self.assertRaises(BadRequest):
            validate_schedule({**VALID, "name": "   "})

    def test_rejects_non_object_body(self):
        with self.assertRaises(BadRequest):
            validate_schedule(["not", "an", "object"])


class DeviceServiceTest(unittest.TestCase):
    def setUp(self):
        self.service = DeviceService(FakeDevices([ALICE_DEVICE]), FakeReadings())

    def test_owner_gets_device(self):
        self.assertEqual(self.service.require_owned(1, 1)["codename"], "SIPY-47AC")

    def test_other_user_gets_not_found(self):
        with self.assertRaises(NotFound):
            self.service.require_owned(2, 1)


class ScheduleServiceTest(unittest.TestCase):
    def setUp(self):
        self.schedules = FakeSchedules()
        self.shadow = FakeShadow()
        self.service = ScheduleService(
            self.schedules,
            FakeSkippedRuns(self.schedules),
            self.shadow,
            clock=lambda: 1766400000.0,
        )

    def test_create_sends_enabled_schedules_to_shadow(self):
        self.service.create(ALICE_DEVICE, VALID)
        thing, desired = self.shadow.updates[-1]
        self.assertEqual(thing, "SIPY-47AC")
        self.assertEqual(
            desired["schedules"],
            [{"id": 1, "start_time": "07:00", "interval_hours": 24, "duration_min": 5}],
        )

    def test_disabled_schedule_is_not_sent_to_device(self):
        self.service.create(ALICE_DEVICE, {**VALID, "enabled": False})
        self.assertEqual(self.shadow.updates[-1][1]["schedules"], [])

    def test_invalid_schedule_does_not_touch_shadow(self):
        with self.assertRaises(BadRequest):
            self.service.create(ALICE_DEVICE, {**VALID, "interval_hours": 0})
        self.assertEqual(self.shadow.updates, [])

    def test_update_missing_schedule_is_not_found(self):
        with self.assertRaises(NotFound):
            self.service.update(ALICE_DEVICE, 99, VALID)

    def test_delete_removes_schedule_from_shadow(self):
        created = self.service.create(ALICE_DEVICE, VALID)
        self.service.delete(ALICE_DEVICE, created["id"])
        self.assertEqual(self.shadow.updates[-1][1]["schedules"], [])

    def test_skip_next_writes_new_token(self):
        token = self.service.skip_next(ALICE_DEVICE)
        self.assertEqual(token, 1766400000000)
        self.assertEqual(
            self.shadow.updates[-1], ("SIPY-47AC", {"skip_token": 1766400000000})
        )


class ClimateServiceTest(unittest.TestCase):
    def test_summary_has_min_avg_max(self):
        readings = FakeReadings(
            [
                {
                    "device_id": 1,
                    "measured_at": "t1",
                    "temperature_c": 10.0,
                    "humidity_pct": 50.0,
                },
                {
                    "device_id": 1,
                    "measured_at": "t2",
                    "temperature_c": 14.0,
                    "humidity_pct": 70.0,
                },
            ]
        )
        result = ClimateService(readings).history(ALICE_DEVICE, 24)
        self.assertEqual(result["temperature"], {"min": 10.0, "avg": 12.0, "max": 14.0})
        self.assertEqual(result["humidity"]["avg"], 60.0)

    def test_no_readings_gives_empty_summary(self):
        result = ClimateService(FakeReadings()).history(ALICE_DEVICE, 24)
        self.assertEqual(result["readings"], [])
        self.assertIsNone(result["temperature"])


class TelemetryServiceTest(unittest.TestCase):
    def setUp(self):
        self.devices = FakeDevices([ALICE_DEVICE])
        self.readings = FakeReadings()
        self.waterings = FakeWaterings()
        self.notifier = FakeNotifier()
        self.service = TelemetryService(
            self.devices,
            self.readings,
            self.waterings,
            self.notifier,
            freeze_threshold_c=1.0,
            logger=QUIET_LOGGER,
        )

    def reading(self, temperature):
        return {
            "type": "reading",
            "codename": "SIPY-47AC",
            "temperature_c": temperature,
            "humidity_pct": 60,
            "received_ms": 1766400000000,
        }

    def test_reading_is_stored_and_device_marked_seen(self):
        self.assertEqual(self.service.ingest(self.reading(18.4)), "reading")
        self.assertEqual(len(self.readings.rows), 1)
        self.assertEqual(self.devices.seen, [1])

    def test_missing_measured_at_uses_arrival_time(self):
        self.service.ingest(self.reading(18.4))
        self.assertTrue(self.readings.rows[0]["measured_at"].startswith("2025-12-22"))

    def test_freeze_warning_sent_once_when_crossing_threshold(self):
        for temperature in (5.0, 0.5, 0.2, -1.0):
            self.service.ingest(self.reading(temperature))
        self.assertEqual(self.notifier.warnings, [("SIPY-47AC", 0.5)])

    def test_unknown_device_is_ignored(self):
        message = {**self.reading(10.0), "codename": "SIPY-0000"}
        self.assertEqual(self.service.ingest(message), "unknown_device")
        self.assertEqual(self.readings.rows, [])

    def test_reading_without_temperature_is_rejected(self):
        with self.assertRaises(ValueError):
            self.service.ingest(
                {"type": "reading", "codename": "SIPY-47AC", "humidity_pct": 60}
            )

    def test_watering_event_is_stored(self):
        self.service.ingest(
            {
                "type": "watering",
                "codename": "SIPY-47AC",
                "schedule_id": 1,
                "started_at": "2026-12-24T07:00:00Z",
                "duration_min": 5,
                "status": "skipped",
            }
        )
        self.assertEqual(self.waterings.rows[0]["status"], "skipped")

    def test_watering_with_unknown_status_is_rejected(self):
        with self.assertRaises(ValueError):
            self.service.ingest(
                {"type": "watering", "codename": "SIPY-47AC", "status": "maybe"}
            )


if __name__ == "__main__":
    unittest.main()
