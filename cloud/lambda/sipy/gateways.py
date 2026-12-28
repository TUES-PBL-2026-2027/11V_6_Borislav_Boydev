"""Adapters around AWS services, so the services don't depend on boto3 directly."""
import json


class ShadowGateway:
    """Writes the desired state of a Thing's classic Device Shadow."""

    def __init__(self, iot_data_client):
        self._client = iot_data_client

    def update_desired(self, thing_name, desired):
        payload = json.dumps({"state": {"desired": desired}})
        self._client.update_thing_shadow(thingName=thing_name, payload=payload.encode("utf-8"))


class SnsPushGateway:
    """Talks to the SNS platform application that forwards messages to Firebase Cloud Messaging."""

    def __init__(self, sns_client, platform_application_arn, logger):
        self._client = sns_client
        self._platform_application_arn = platform_application_arn
        self._log = logger

    def endpoint_for(self, fcm_token):
        # CreatePlatformEndpoint is idempotent for the same token, so re-registering is safe.
        response = self._client.create_platform_endpoint(
            PlatformApplicationArn=self._platform_application_arn, Token=fcm_token)
        endpoint_arn = response["EndpointArn"]
        # FCM can disable an endpoint after a token error; a fresh registration means the token works again.
        self._client.set_endpoint_attributes(
            EndpointArn=endpoint_arn, Attributes={"Token": fcm_token, "Enabled": "true"})
        return endpoint_arn

    def send(self, endpoint_arn, title, body, data):
        fcm_message = {"fcmV1Message": {"message": {
            "notification": {"title": title, "body": body},
            "data": {key: str(value) for key, value in data.items()},
        }}}
        try:
            self._client.publish(
                TargetArn=endpoint_arn,
                MessageStructure="json",
                Message=json.dumps({"default": body, "GCM": json.dumps(fcm_message)}),
            )
            self._log.info("Push sent to %s", endpoint_arn)
        except self._client.exceptions.EndpointDisabledException:
            self._log.warning("Push endpoint disabled, skipping: %s", endpoint_arn)


class PushNotifier:
    """Sends the freeze warning to the phone of the device's owner."""

    def __init__(self, users, push_gateway, logger):
        self._users = users
        self._push_gateway = push_gateway
        self._log = logger

    def freeze_warning(self, device, temperature_c):
        endpoint_arn = self._users.push_endpoint_of_device_owner(device["id"])
        if endpoint_arn is None:
            self._log.info("No push endpoint for the owner of %s", device["codename"])
            return
        name = device.get("name") or device["codename"]
        self._push_gateway.send(
            endpoint_arn,
            title="Sipy: risk of freezing",
            body=f"{name}: {temperature_c:.1f} °C. Waterings are skipped until it gets warmer.",
            data={"type": "freeze", "device": device["codename"], "temperature_c": f"{temperature_c:.1f}"},
        )


class LogNotifier:
    """Used when no SNS topic is configured: the warning only goes to the logs."""

    def __init__(self, logger):
        self._log = logger

    def freeze_warning(self, device, temperature_c):
        self._log.warning("Freeze warning for %s: %.1f °C", device["codename"], temperature_c)
