#!/usr/bin/env bash
# Calls the real API with a real Cognito token. Run it in AWS CloudShell.
# Usage: API=https://xxxx.execute-api.eu-central-1.amazonaws.com/prod CLIENT_ID=... \
#        SIPY_USER=you@example.com SIPY_PASSWORD='...' ./smoke-test.sh
set -euo pipefail

: "${API:?set API}" "${CLIENT_ID:?set CLIENT_ID}" "${SIPY_USER:?set SIPY_USER}" "${SIPY_PASSWORD:?set SIPY_PASSWORD}"
DEVICE_ID="${DEVICE_ID:-1}"

TOKEN=$(aws cognito-idp initiate-auth \
  --auth-flow USER_PASSWORD_AUTH --client-id "$CLIENT_ID" \
  --auth-parameters "USERNAME=$SIPY_USER,PASSWORD=$SIPY_PASSWORD" \
  --query 'AuthenticationResult.IdToken' --output text)

call() {
  echo "== $1 $2"
  curl -s -X "$1" -H "Authorization: $TOKEN" -H "Content-Type: application/json" \
    ${3:+-d "$3"} "$API$2"
  echo
}

call GET  /devices
call GET  "/devices/$DEVICE_ID/climate?hours=24"
call POST "/devices/$DEVICE_ID/schedules" '{"name": "Test", "start_time": "07:00", "interval_hours": 24, "duration_min": 5}'
call GET  "/devices/$DEVICE_ID/schedules"
call POST "/devices/$DEVICE_ID/skip-next"
call GET  "/devices/$DEVICE_ID/waterings"
call POST "/me/push-token" '{"token": "smoke-test-token"}'
