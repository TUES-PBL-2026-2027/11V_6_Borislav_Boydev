# Sipy – cloud

AWS backend for Sipy: IoT Core (MQTT + Device Shadow), two Python Lambdas, Aurora Serverless v2 (PostgreSQL, through the RDS Data API), Cognito and API Gateway. Region: `eu-central-1`.

```
cloud/
├── db/schema.sql            # 5 tables (run once in the RDS Query Editor)
├── db/seed.sql              # your device + giving it to your user
├── iot/policy.json          # device may use only its own topics
├── iot/rule.sql             # telemetry topic -> sipy-telemetry Lambda
├── iam/lambda-policy.json   # inline policy for sipy-lambda-role
├── lambda/
│   ├── handlers.py          # entry points + wiring (composition root)
│   ├── sipy/                # routes -> services -> repositories / gateways
│   └── tests/               # unit tests with in-memory fakes
└── scripts/                 # CloudShell helpers (token, smoke test)
```

## Layers

| Layer | File | Job |
| --- | --- | --- |
| Entry point | `handlers.py` | Builds the objects once per Lambda container and calls them |
| HTTP | `sipy/routes.py` | Matches the route, reads the request, turns errors into status codes |
| Business rules | `sipy/services.py` | Validation, ownership, shadow sync, freeze warning. No SQL, no boto3 |
| Data access | `sipy/repositories.py` | The only place with SQL |
| AWS adapters | `sipy/gateways.py`, `sipy/db.py` | Device Shadow, SNS, Data API behind small classes |

Dependencies are passed in through constructors, so the tests replace the database and AWS with fakes.

## Run the tests

```bash
cd cloud/lambda
python3 -m unittest discover -s tests -t . -v
```

No AWS account or packages needed (Python 3.12+).

## Build the Lambda package

```bash
cd cloud/lambda
zip -r ../sipy-lambda.zip handlers.py sipy -x '*/__pycache__/*'
```

Upload the same zip to both functions:

| Function | Handler |
| --- | --- |
| `sipy-api` | `handlers.api_handler` |
| `sipy-telemetry` | `handlers.telemetry_handler` |

Environment variables (both): `DB_CLUSTER_ARN`, `DB_SECRET_ARN`, `DB_NAME=sipy`, `IOT_ENDPOINT=https://xxxx-ats.iot.eu-central-1.amazonaws.com`. Optional for both: `PUSH_PLATFORM_APP_ARN` (SNS platform application for Firebase Cloud Messaging; without it, push tokens are only stored and freeze warnings go to the logs). Optional for `sipy-telemetry`: `FREEZE_THRESHOLD_C` (default `1.0`).

## Console setup

Step-by-step console guide: see `docs/aws-setup.md` (exported from the setup guide doc). A CloudFormation/SAM template is planned.

## API

All routes need `Authorization: <Cognito ID token>`. Errors are `{"error": "..."}`.

| Method | Path | Body | Returns |
| --- | --- | --- | --- |
| GET | /devices | – | devices with their latest reading |
| POST | /devices/claim | `{"code": "SIPY-47AC-C3PO"}` | 200 device · 400 bad format · 404 unknown or wrong secret · 409 already claimed |
| DELETE | /devices/{id} | – | 204 (releases the device) |
| GET | /devices/{id}/climate?hours=24 | – | readings + min/avg/max |
| GET | /devices/{id}/schedules | – | schedules, each with `skipped_runs` |
| POST / PUT / DELETE | /devices/{id}/schedules[/{sid}] | schedule fields | 201 / 200 / 204 |
| POST | /devices/{id}/schedules/{sid}/skips | `{"run_at": "2026-12-29T05:00:00Z"}` | 201 (intervals ≤ 24 h only) |
| DELETE | /devices/{id}/schedules/{sid}/skips?run_at=… | – | 204 |
| POST | /devices/{id}/skip-next | – | 202 `{"skip_token": …}` |
| GET | /devices/{id}/waterings?limit=20 | – | watering history |
| POST | /me/push-token | `{"token": "<FCM token>"}` | 204 |

Database: `db/schema.sql` creates every table (it drops existing ones first), `db/seed.sql` registers the device.

## Telemetry messages (topic `sipy/{codename}/telemetry`)

```json
{"type": "reading", "measured_at": "2026-12-24T07:00:00Z", "temperature_c": 4.2, "humidity_pct": 61}
{"type": "watering", "schedule_id": 1, "started_at": "2026-12-24T07:00:00Z", "duration_min": 5, "status": "done"}
```

## Device Shadow `desired` state

```json
{"schedules": [{"id": 1, "start_time": "07:00", "interval_hours": 24, "duration_min": 5}],
 "skipped_runs": [{"schedule_id": 1, "run_at": "2026-12-29T05:00:00Z"}],
 "skip_token": 1766400000000}
```
