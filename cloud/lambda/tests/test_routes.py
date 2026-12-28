import json
import unittest

from sipy.routes import Api
from sipy.services import ClimateService, DeviceService, PushService, ScheduleService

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
    FakeWaterings,
)

FUTURE_RUN = "2099-01-01T07:00:00Z"


def event(method, path, sub="sub-alice", body=None, query=None):
    return {
        "httpMethod": method,
        "path": path,
        "body": json.dumps(body) if body is not None else None,
        "queryStringParameters": query,
        "requestContext": {
            "authorizer": {"claims": {"sub": sub, "email": "a@example.com"}}
        },
    }


class ApiTest(unittest.TestCase):
    def setUp(self):
        readings = FakeReadings()
        schedules = FakeSchedules()
        devices = FakeDevices([ALICE_DEVICE, UNCLAIMED_DEVICE])
        self.users = FakeUsers(devices)
        self.shadow = FakeShadow()
        self.api = Api(
            users=self.users,
            device_service=DeviceService(devices, readings),
            schedule_service=ScheduleService(
                schedules, FakeSkippedRuns(schedules), self.shadow
            ),
            climate_service=ClimateService(readings),
            waterings=FakeWaterings(),
            push_service=PushService(self.users, FakePushGateway()),
            logger=QUIET_LOGGER,
        )

    def call(self, *args, **kwargs):
        response = self.api.handle(event(*args, **kwargs))
        return response["statusCode"], json.loads(response.get("body") or "null")

    def test_lists_only_own_devices(self):
        self.assertEqual(len(self.call("GET", "/devices")[1]["devices"]), 1)
        self.assertEqual(self.call("GET", "/devices", sub="sub-bob")[1]["devices"], [])

    def test_create_schedule_returns_201(self):
        status, body = self.call(
            "POST",
            "/devices/1/schedules",
            body={
                "name": "Вечер",
                "start_time": "19:30",
                "interval_hours": 48,
                "duration_min": 3,
            },
        )
        self.assertEqual(status, 201)
        self.assertEqual(body["start_time"], "19:30")

    def test_other_users_device_is_404(self):
        status, _ = self.call("GET", "/devices/1/schedules", sub="sub-bob")
        self.assertEqual(status, 404)

    def test_invalid_schedule_is_400_with_message(self):
        status, body = self.call("POST", "/devices/1/schedules", body={"name": "x"})
        self.assertEqual(status, 400)
        self.assertIn("start_time", body["error"])

    def test_invalid_json_is_400(self):
        response = self.api.handle(
            {**event("POST", "/devices/1/schedules"), "body": "{not json"}
        )
        self.assertEqual(response["statusCode"], 400)

    def test_unknown_route_is_404(self):
        self.assertEqual(self.call("GET", "/nope")[0], 404)

    def test_bad_hours_query_is_400(self):
        self.assertEqual(
            self.call("GET", "/devices/1/climate", query={"hours": "abc"})[0], 400
        )

    def test_delete_returns_204_without_body(self):
        self.call(
            "POST",
            "/devices/1/schedules",
            body={
                "name": "A",
                "start_time": "07:00",
                "interval_hours": 24,
                "duration_min": 5,
            },
        )
        response = self.api.handle(event("DELETE", "/devices/1/schedules/1"))
        self.assertEqual(response["statusCode"], 204)
        self.assertNotIn("body", response)

    def test_skip_next_is_202(self):
        status, body = self.call("POST", "/devices/1/skip-next")
        self.assertEqual(status, 202)
        self.assertIn("skip_token", body)

    def test_missing_claims_is_500_not_crash(self):
        response = self.api.handle(
            {"httpMethod": "GET", "path": "/devices", "requestContext": {}}
        )
        self.assertEqual(response["statusCode"], 500)

    def test_claim_returns_device_without_secret(self):
        status, body = self.call(
            "POST", "/devices/claim", sub="sub-bob", body={"code": "SIPY-B0B0-C3PO"}
        )
        self.assertEqual(status, 200)
        self.assertEqual(body["codename"], "SIPY-B0B0")
        self.assertNotIn("claim_secret", body)
        self.assertEqual(
            len(self.call("GET", "/devices", sub="sub-bob")[1]["devices"]), 1
        )

    def test_claim_with_bad_format_is_400(self):
        self.assertEqual(
            self.call("POST", "/devices/claim", body={"code": "hello"})[0], 400
        )

    def test_release_is_204_then_device_is_gone(self):
        self.assertEqual(
            self.api.handle(event("DELETE", "/devices/1"))["statusCode"], 204
        )
        self.assertEqual(self.call("GET", "/devices")[1]["devices"], [])

    def test_skip_and_unskip_a_run(self):
        self.call(
            "POST",
            "/devices/1/schedules",
            body={
                "name": "A",
                "start_time": "07:00",
                "interval_hours": 24,
                "duration_min": 5,
            },
        )
        status, body = self.call(
            "POST", "/devices/1/schedules/1/skips", body={"run_at": FUTURE_RUN}
        )
        self.assertEqual((status, body["run_at"]), (201, FUTURE_RUN))
        self.assertEqual(
            self.call("GET", "/devices/1/schedules")[1]["schedules"][0]["skipped_runs"],
            [FUTURE_RUN],
        )
        undo = self.api.handle(
            event(
                "DELETE", "/devices/1/schedules/1/skips", query={"run_at": FUTURE_RUN}
            )
        )
        self.assertEqual(undo["statusCode"], 204)
        self.assertEqual(
            self.call("GET", "/devices/1/schedules")[1]["schedules"][0]["skipped_runs"],
            [],
        )

    def test_push_token_is_stored_with_endpoint(self):
        response = self.api.handle(
            event("POST", "/me/push-token", body={"token": "fcm-123"})
        )
        self.assertEqual(response["statusCode"], 204)
        self.assertEqual(
            self.users.push_targets[1], ("fcm-123", "arn:aws:sns:test:endpoint/fcm-123")
        )


if __name__ == "__main__":
    unittest.main()
