"""Lambda entry points. This file only wires the objects together (composition root).

sipy-api       -> handler: handlers.api_handler
sipy-telemetry -> handler: handlers.telemetry_handler
"""
import logging
import os
from functools import lru_cache

from sipy.db import DataApi
from sipy.gateways import LogNotifier, PushNotifier, ShadowGateway, SnsPushGateway
from sipy.repositories import (DeviceRepository, ReadingRepository, ScheduleRepository, SkippedRunRepository,
                               UserRepository, WateringEventRepository)
from sipy.routes import Api
from sipy.services import ClimateService, DeviceService, PushService, ScheduleService, TelemetryService

DEFAULT_FREEZE_THRESHOLD_C = 1.0

logger = logging.getLogger("sipy")
logger.setLevel(logging.INFO)


def api_handler(event, context):
    return _api().handle(event)


def telemetry_handler(event, context):
    try:
        result = _telemetry().ingest(event)
    except ValueError as error:
        # A malformed message will never succeed, so log it instead of letting Lambda retry it.
        logger.warning("Rejected telemetry from %s: %s (%s)", event.get("codename"), error, event)
        return {"result": "invalid"}
    logger.info("Telemetry from %s: %s", event.get("codename"), result)
    return {"result": result}


# Built once per Lambda container and reused across requests.
@lru_cache(maxsize=1)
def _db():
    import boto3
    return DataApi(boto3.client("rds-data"), os.environ["DB_CLUSTER_ARN"],
                   os.environ["DB_SECRET_ARN"], os.environ.get("DB_NAME", "sipy"))


@lru_cache(maxsize=1)
def _push_gateway():
    """None until PUSH_PLATFORM_APP_ARN is set, so the backend works before Firebase/SNS exist."""
    platform_arn = os.environ.get("PUSH_PLATFORM_APP_ARN")
    if not platform_arn:
        return None
    import boto3
    return SnsPushGateway(boto3.client("sns"), platform_arn, logger)


@lru_cache(maxsize=1)
def _api():
    import boto3
    db = _db()
    readings = ReadingRepository(db)
    users = UserRepository(db)
    shadow = ShadowGateway(boto3.client("iot-data", endpoint_url=os.environ["IOT_ENDPOINT"]))
    return Api(
        users=users,
        device_service=DeviceService(DeviceRepository(db), readings),
        schedule_service=ScheduleService(ScheduleRepository(db), SkippedRunRepository(db), shadow),
        climate_service=ClimateService(readings),
        waterings=WateringEventRepository(db),
        push_service=PushService(users, _push_gateway()),
        logger=logger,
    )


@lru_cache(maxsize=1)
def _telemetry():
    db = _db()
    gateway = _push_gateway()
    notifier = PushNotifier(UserRepository(db), gateway, logger) if gateway else LogNotifier(logger)
    return TelemetryService(
        devices=DeviceRepository(db),
        readings=ReadingRepository(db),
        waterings=WateringEventRepository(db),
        notifier=notifier,
        freeze_threshold_c=float(os.environ.get("FREEZE_THRESHOLD_C", DEFAULT_FREEZE_THRESHOLD_C)),
        logger=logger,
    )
