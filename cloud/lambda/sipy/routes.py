"""Maps API Gateway proxy requests to service calls and back to HTTP responses."""
import json
import re

from .errors import ApiError, BadRequest, NotFound
from .services import (DEFAULT_CLIMATE_HOURS, DEFAULT_WATERING_LIMIT, MAX_CLIMATE_HOURS,
                       MAX_WATERING_LIMIT, parse_bounded_int)


class Api:
    def __init__(self, users, device_service, schedule_service, climate_service, waterings, push_service, logger):
        self._users = users
        self._devices = device_service
        self._schedules = schedule_service
        self._climate = climate_service
        self._waterings = waterings
        self._push = push_service
        self._log = logger
        self._routes = [
            ("GET", r"/devices", self._list_devices),
            ("POST", r"/devices/claim", self._claim_device),
            ("DELETE", r"/devices/(\d+)", self._release_device),
            ("GET", r"/devices/(\d+)/climate", self._climate_history),
            ("GET", r"/devices/(\d+)/schedules", self._list_schedules),
            ("POST", r"/devices/(\d+)/schedules", self._create_schedule),
            ("PUT", r"/devices/(\d+)/schedules/(\d+)", self._update_schedule),
            ("DELETE", r"/devices/(\d+)/schedules/(\d+)", self._delete_schedule),
            ("POST", r"/devices/(\d+)/schedules/(\d+)/skips", self._skip_run),
            ("DELETE", r"/devices/(\d+)/schedules/(\d+)/skips", self._unskip_run),
            ("POST", r"/devices/(\d+)/skip-next", self._skip_next),
            ("GET", r"/devices/(\d+)/waterings", self._list_waterings),
            ("POST", r"/me/push-token", self._register_push_token),
        ]

    def handle(self, event):
        try:
            user_id = self._current_user(event)
            handler, ids = self._match(event.get("httpMethod", ""), event.get("path", ""))
            status, body = handler(user_id, ids, Request(event))
            return _response(status, body)
        except ApiError as error:
            return _response(error.status, {"error": error.message})
        except Exception:
            self._log.exception("Unhandled error for %s %s", event.get("httpMethod"), event.get("path"))
            return _response(500, {"error": "Internal error"})

    def _current_user(self, event):
        claims = event.get("requestContext", {}).get("authorizer", {}).get("claims", {})
        if "sub" not in claims:
            raise ApiError("Missing Cognito claims: is the authorizer attached?")
        return self._users.get_or_create(claims["sub"], claims.get("email"))

    def _match(self, method, path):
        for route_method, pattern, handler in self._routes:
            match = re.fullmatch(pattern, path.rstrip("/"))
            if match and route_method == method:
                return handler, [int(group) for group in match.groups()]
        raise NotFound(f"No route for {method} {path}")

    def _list_devices(self, user_id, ids, request):
        return 200, {"devices": self._devices.list_with_latest(user_id)}

    def _claim_device(self, user_id, ids, request):
        body = request.json()
        return 200, self._devices.claim(user_id, body.get("code") if isinstance(body, dict) else None)

    def _release_device(self, user_id, ids, request):
        self._devices.release(user_id, ids[0])
        return 204, None

    def _climate_history(self, user_id, ids, request):
        device = self._devices.require_owned(user_id, ids[0])
        hours = parse_bounded_int(request.query("hours"), DEFAULT_CLIMATE_HOURS, 1, MAX_CLIMATE_HOURS, "hours")
        return 200, self._climate.history(device, hours)

    def _list_schedules(self, user_id, ids, request):
        device = self._devices.require_owned(user_id, ids[0])
        return 200, {"schedules": self._schedules.list(device)}

    def _create_schedule(self, user_id, ids, request):
        device = self._devices.require_owned(user_id, ids[0])
        return 201, self._schedules.create(device, request.json())

    def _update_schedule(self, user_id, ids, request):
        device = self._devices.require_owned(user_id, ids[0])
        return 200, self._schedules.update(device, ids[1], request.json())

    def _delete_schedule(self, user_id, ids, request):
        device = self._devices.require_owned(user_id, ids[0])
        self._schedules.delete(device, ids[1])
        return 204, None

    def _skip_run(self, user_id, ids, request):
        device = self._devices.require_owned(user_id, ids[0])
        body = request.json()
        return 201, self._schedules.skip_run(device, ids[1], body.get("run_at") if isinstance(body, dict) else None)

    def _unskip_run(self, user_id, ids, request):
        device = self._devices.require_owned(user_id, ids[0])
        self._schedules.unskip_run(device, ids[1], request.query("run_at"))
        return 204, None

    def _skip_next(self, user_id, ids, request):
        device = self._devices.require_owned(user_id, ids[0])
        return 202, {"skip_token": self._schedules.skip_next(device)}

    def _list_waterings(self, user_id, ids, request):
        device = self._devices.require_owned(user_id, ids[0])
        limit = parse_bounded_int(request.query("limit"), DEFAULT_WATERING_LIMIT, 1, MAX_WATERING_LIMIT, "limit")
        return 200, {"waterings": self._waterings.recent(device["id"], limit)}


    def _register_push_token(self, user_id, ids, request):
        self._push.register(user_id, request.json())
        return 204, None


class Request:
    def __init__(self, event):
        self._event = event

    def query(self, name):
        return (self._event.get("queryStringParameters") or {}).get(name)

    def json(self):
        try:
            return json.loads(self._event.get("body") or "{}")
        except json.JSONDecodeError:
            raise BadRequest("Body is not valid JSON") from None


def _response(status, body):
    response = {"statusCode": status, "headers": {"Content-Type": "application/json"}}
    if body is not None:
        response["body"] = json.dumps(body, ensure_ascii=False, default=str)
    return response
