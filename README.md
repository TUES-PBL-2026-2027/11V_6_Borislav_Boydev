# 11V_6_Borislav_Boydev

# Sipy

Sipy is an automatic plant-watering system. A small 3D-printed sphere stands in the garden. It holds an ESP32, a 12 V pump and a temperature/humidity sensor. The device sleeps most of the time, wakes up on its own, waters the plants on the schedules you set, and goes back to sleep.

You plan everything in an Android app. The app talks to a backend on AWS. The device keeps a copy of its schedules, so it keeps watering even when Wi-Fi or the cloud is down. When the temperature drops to 1 °C or less, it does not water (a frozen pump or frozen soil is no help), and your phone gets a freeze warning.

School project by Borislav Boydev.

## Features

- **Account:** sign up with email and a 6-digit code, sign in, stay signed in (tokens refresh on their own).
- **Devices:** add a device with the code on its sticker (for example `SIPY-47AC-7K3M`), remove it again.
- **Climate:** current temperature and humidity, and a 24-hour chart with min / average / max.
- **Schedules:** water every 1, 2, 3, 4, 6, 8 or 12 hours, every day, every 2 or 3 days, or every week, for 1–60 minutes. Create, edit, delete, turn on and off.
- **Skipping:** skip one planned run (and undo it), or skip the next watering.
- **Freeze protection:** the device skips watering at ≤ 1 °C, and the phone gets a push notification.
- **Offline watering:** schedules are stored on the device, so it waters without a connection.

## Architecture at a glance

```mermaid
flowchart LR
    phone["Android app"]
    cognito["Cognito<br/>(accounts, tokens)"]
    apigw["API Gateway<br/>(REST + Cognito authorizer)"]
    api["Lambda<br/>sipy-api"]
    db[("Aurora Serverless v2<br/>PostgreSQL<br/>(RDS Data API)")]
    shadow["IoT Core<br/>Device Shadow"]
    iot["IoT Core<br/>MQTT broker"]
    rule["IoT rule<br/>sipy_telemetry"]
    tele["Lambda<br/>sipy-telemetry"]
    sns["SNS<br/>platform application"]
    fcm["Firebase Cloud<br/>Messaging"]
    esp["ESP32 device"]

    phone -- "sign up / sign in" --> cognito
    phone -- "HTTPS + ID token" --> apigw --> api
    api --> db
    api -- "desired state" --> shadow
    esp <-- "MQTT over TLS" --> iot
    iot <--> shadow
    iot --> rule --> tele --> db
    tele -- "freeze warning" --> sns --> fcm --> phone
```

More detail and the sequence diagrams are in [docs/architecture.md](docs/architecture.md).

## Repository layout

| Folder | What it holds |
|---|---|
| [`android/`](android/README.md) | The Android app (Java + XML, MVP) |
| [`hardware/`](hardware/README.md) | The ESP32 firmware (Arduino sketch), its host tests, and the KiCad schematic of the device ([`hardware/schematic/`](hardware/schematic/sipy-schematic.pdf)) |
| [`cloud/`](cloud/README.md) | The AWS backend: database schema, IoT policy and rule, IAM policy, the two Lambdas and their tests |
| [`docs/`](docs/) | Project documentation: architecture, design patterns, database and the setup guides |

## Quick start (from zero)

Set things up in this order, because each step needs values from the one before it:

1. **AWS:** database, IoT Core, Lambdas, Cognito and API Gateway. See [docs/aws-setup.md](docs/aws-setup.md), steps 0–7 and 9.
2. **Firebase and push:** Firebase project, `google-services.json`, the SNS platform application. See [docs/aws-setup.md, step 8](docs/aws-setup.md#8-push-notifications-firebase-and-sns).
3. **Android app:** `local.properties`, build and run. See [docs/app-setup.md](docs/app-setup.md).
4. **Device:** wiring, `secrets.h`, flashing and Wi-Fi setup. See [docs/device-setup.md](docs/device-setup.md).
5. **Check everything:** [docs/aws-setup.md, step 10](docs/aws-setup.md#10-check-everything-end-to-end).

## Running the tests

None of the tests need an AWS account or a real device.

| Part | Command | Notes |
|---|---|---|
| Android | `cd android && ./gradlew test` | On Windows: `gradlew.bat test`. JDK 17+ (the one in Android Studio works). |
| Cloud | `cd cloud/lambda && python3 -m unittest discover -s tests -t .` | Python 3.12+, no packages needed. |
| Firmware | see [hardware/README.md → Tests](hardware/README.md#tests) | Needs g++ and the ArduinoJson library. |

The firmware command, run from `hardware/code/test`:

```
g++ -std=c++17 -D_POSIX_C_SOURCE=200809L -I"$HOME/Documents/Arduino/libraries/ArduinoJson/src" CloudJsonTest.cpp -o cloud_json_test && ./cloud_json_test
```

With MinGW on Windows, also add `-D_POSIX_THREAD_SAFE_FUNCTIONS`, or `gmtime_r` is not declared.

## Current status

- All features listed above are implemented.
- The cloud and the app were tested end to end against the real AWS backend.
- The firmware is unit-tested on the host (JSON parsing and building). It was also verified against AWS with the MQTT test client standing in for the device.
- A full integration test with the real hardware (sensor, pump and battery together) is still pending.
- The hardware is still experimental: the parts, wiring and schematic are a prototype, and the final device and schematic aren't ready yet.

## Future work

- **CloudFormation/SAM template:** build and tear down the whole backend with one command, instead of the manual console setup.
- **Several phones per account:** today each user has one push endpoint. A `push_endpoints` table would allow more.
- **Clean up old SNS endpoints** when a phone's FCM token changes.
- **Better sensor:** a DHT22 or SHT31, which can measure below 0 °C. The DHT11 only goes down to 0 °C.
- **Lower-power supply:** a 3.3 V supply instead of the 12 V → 5 V buck converter, to save battery in deep sleep.
- **Over-the-air firmware updates:** needs a partition scheme with two app slots (the "Huge APP" scheme used now has one).
- **MAC-based device IDs** instead of the ID written in `Config.h`.
- **Rename the Android source folders** from `com/example/myapplication` to `tues/sipy/app`, to match the package name.
