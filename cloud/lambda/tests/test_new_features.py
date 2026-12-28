import unittest

from sipy.errors import BadRequest, Conflict, NotFound
from sipy.gateways import PushNotifier
from sipy.services import (
    DeviceService,
    PushService,
    ScheduleService,
    hash_claim_secret,
    parse_device_code,
)

from tests.fakes import (
    ALICE_DEVICE,
    QUIET_LOGGER,
    UNCLAIMED_DEVICE,
    FakeDevices,
    FakePushGateway,
    FakeReadings,
    FakeSchedules,
    FakeShadow,
    FakeSkippedRuns,
    FakeUsers,
)

NOW = 1766400000.0  # 2025-12-22T10:40:00Z
DAILY = {
    "name": "Сутрин",
    "start_time": "07:00",
    "interval_hours": 24,
    "duration_min": 5,
}


class ClaimTest(unittest.TestCase):
    def setUp(self):
        self.devices = FakeDevices([ALICE_DEVICE, UNCLAIMED_DEVICE])
        self.service = DeviceService(self.devices, FakeReadings())

    def test_code_is_split_and_normalised(self):
        self.assertEqual(parse_device_code("  SIPY-B0B0-C3PO "), ("SIPY-B0B0", "C3PO"))

    def test_bad_code_format_is_rejected(self):
        for bad in (
            "",
            "SIPY-47AC",
            "SIPY-47AC-7K3",
            "ABCD-47AC-C3PO",
            "SIPY-47AZ-C3PO",
        ):
            with self.subTest(code=bad), self.assertRaises(BadRequest):
                parse_device_code(bad)

    def test_secret_hash_is_case_insensitive(self):
        self.assertEqual(hash_claim_secret("C3PO"), UNCLAIMED_DEVICE["claim_secret"])

    def test_claim_links_device_to_user(self):
        device = self.service.claim(2, "SIPY-B0B0-C3PO")
        self.assertEqual(device["codename"], "SIPY-B0B0")
        self.assertEqual(self.devices.owner_of(2), 2)

    def test_wrong_secret_and_unknown_device_look_the_same(self):
        with self.assertRaises(NotFound) as wrong:
            self.service.claim(2, "SIPY-B0B0-0000")
        with self.assertRaises(NotFound) as unknown:
            self.service.claim(2, "SIPY-FFFF-C3PO")
        self.assertEqual(wrong.exception.message, unknown.exception.message)

    def test_device_without_secret_cannot_be_claimed(self):
        # ALICE_DEVICE has no claim_secret; even after release it must not be claimable without one.
        self.service.release(1, 1)
        with self.assertRaises(NotFound):
            self.service.claim(2, "SIPY-47AC-C3PO")

    def test_device_of_another_user_is_conflict(self):
        self.service.claim(1, "SIPY-B0B0-C3PO")
        with self.assertRaises(Conflict):
            self.service.claim(2, "SIPY-B0B0-C3PO")

    def test_claiming_own_device_again_is_harmless(self):
        self.service.claim(2, "SIPY-B0B0-C3PO")
        self.assertEqual(
            self.service.claim(2, "SIPY-B0B0-C3PO")["codename"], "SIPY-B0B0"
        )

    def test_release_of_foreign_device_is_not_found(self):
        with self.assertRaises(NotFound):
            self.service.release(2, 1)


class SkipRunTest(unittest.TestCase):
    def setUp(self):
        self.schedules = FakeSchedules()
        self.skips = FakeSkippedRuns(self.schedules)
        self.shadow = FakeShadow()
        self.service = ScheduleService(
            self.schedules, self.skips, self.shadow, clock=lambda: NOW
        )
        self.schedule = self.service.create(ALICE_DEVICE, DAILY)

    def test_skip_is_stored_and_sent_to_device(self):
        result = self.service.skip_run(
            ALICE_DEVICE, self.schedule["id"], "2025-12-23T05:00:00Z"
        )
        self.assertEqual(result["run_at"], "2025-12-23T05:00:00Z")
        self.assertEqual(
            self.shadow.updates[-1][1]["skipped_runs"],
            [{"schedule_id": self.schedule["id"], "run_at": "2025-12-23T05:00:00Z"}],
        )

    def test_offset_times_are_normalised_to_utc(self):
        result = self.service.skip_run(
            ALICE_DEVICE, self.schedule["id"], "2025-12-23T07:00:00+02:00"
        )
        self.assertEqual(result["run_at"], "2025-12-23T05:00:00Z")

    def test_past_run_is_rejected(self):
        with self.assertRaises(BadRequest):
            self.service.skip_run(
                ALICE_DEVICE, self.schedule["id"], "2025-12-21T05:00:00Z"
            )

    def test_run_must_be_on_a_whole_minute(self):
        with self.assertRaises(BadRequest):
            self.service.skip_run(
                ALICE_DEVICE, self.schedule["id"], "2025-12-23T05:00:30Z"
            )

    def test_long_intervals_cannot_skip_single_runs(self):
        weekly = self.service.create(ALICE_DEVICE, {**DAILY, "interval_hours": 168})
        with self.assertRaises(BadRequest):
            self.service.skip_run(ALICE_DEVICE, weekly["id"], "2025-12-23T05:00:00Z")

    def test_unknown_schedule_is_not_found(self):
        with self.assertRaises(NotFound):
            self.service.skip_run(ALICE_DEVICE, 99, "2025-12-23T05:00:00Z")

    def test_undo_removes_the_skip(self):
        self.service.skip_run(ALICE_DEVICE, self.schedule["id"], "2025-12-23T05:00:00Z")
        self.service.unskip_run(
            ALICE_DEVICE, self.schedule["id"], "2025-12-23T05:00:00Z"
        )
        self.assertEqual(self.shadow.updates[-1][1]["skipped_runs"], [])

    def test_undo_of_run_that_is_not_skipped_is_not_found(self):
        with self.assertRaises(NotFound):
            self.service.unskip_run(
                ALICE_DEVICE, self.schedule["id"], "2025-12-23T05:00:00Z"
            )

    def test_list_includes_skipped_runs_per_schedule(self):
        self.service.skip_run(ALICE_DEVICE, self.schedule["id"], "2025-12-23T05:00:00Z")
        self.assertEqual(
            self.service.list(ALICE_DEVICE)[0]["skipped_runs"], ["2025-12-23T05:00:00Z"]
        )


class PushTest(unittest.TestCase):
    def setUp(self):
        self.devices = FakeDevices([ALICE_DEVICE])
        self.users = FakeUsers(self.devices)
        self.gateway = FakePushGateway()

    def test_register_without_platform_stores_token_only(self):
        PushService(self.users, None).register(1, {"token": "fcm-1"})
        self.assertEqual(self.users.push_targets[1], ("fcm-1", None))

    def test_register_requires_token(self):
        with self.assertRaises(BadRequest):
            PushService(self.users, self.gateway).register(1, {"token": "  "})

    def test_freeze_warning_goes_to_owner(self):
        PushService(self.users, self.gateway).register(1, {"token": "fcm-1"})
        PushNotifier(self.users, self.gateway, QUIET_LOGGER).freeze_warning(
            ALICE_DEVICE, 0.6
        )
        endpoint, title, body, data = self.gateway.sent[0]
        self.assertEqual(endpoint, "arn:aws:sns:test:endpoint/fcm-1")
        self.assertIn("0.6", body)
        self.assertEqual(data["type"], "freeze")

    def test_no_endpoint_means_no_push(self):
        PushNotifier(self.users, self.gateway, QUIET_LOGGER).freeze_warning(
            ALICE_DEVICE, 0.6
        )
        self.assertEqual(self.gateway.sent, [])


if __name__ == "__main__":
    unittest.main()


class SnsPushGatewayTest(unittest.TestCase):
    class FakeSns:
        class exceptions:
            class EndpointDisabledException(Exception):
                pass

        def __init__(self, disabled=False):
            self.calls = []
            self._disabled = disabled

        def create_platform_endpoint(self, **kwargs):
            self.calls.append(("create", kwargs))
            return {"EndpointArn": "arn:endpoint/1"}

        def set_endpoint_attributes(self, **kwargs):
            self.calls.append(("attributes", kwargs))

        def publish(self, **kwargs):
            if self._disabled:
                raise self.exceptions.EndpointDisabledException()
            self.calls.append(("publish", kwargs))

    def test_endpoint_is_created_and_enabled(self):
        from sipy.gateways import SnsPushGateway

        sns = self.FakeSns()
        self.assertEqual(
            SnsPushGateway(sns, "arn:app", QUIET_LOGGER).endpoint_for("tok"),
            "arn:endpoint/1",
        )
        self.assertEqual(sns.calls[1][1]["Attributes"]["Enabled"], "true")

    def test_message_is_fcm_v1_json_with_string_data(self):
        import json
        from sipy.gateways import SnsPushGateway

        sns = self.FakeSns()
        SnsPushGateway(sns, "arn:app", QUIET_LOGGER).send(
            "arn:endpoint/1", "T", "B", {"temperature_c": 0.6}
        )
        sent = sns.calls[0][1]
        self.assertEqual(sent["MessageStructure"], "json")
        fcm = json.loads(json.loads(sent["Message"])["GCM"])["fcmV1Message"]["message"]
        self.assertEqual(fcm["notification"], {"title": "T", "body": "B"})
        self.assertEqual(fcm["data"], {"temperature_c": "0.6"})

    def test_disabled_endpoint_is_logged_not_raised(self):
        from sipy.gateways import SnsPushGateway

        SnsPushGateway(self.FakeSns(disabled=True), "arn:app", QUIET_LOGGER).send(
            "arn:e", "T", "B", {}
        )
