# Design patterns

This page lists the patterns used in Sipy. For each one it gives the problem it solves here, why it fits, and where to find it in the code. Paths are relative to the repository root. The Android code lives under `android/app/src/main/java/com/example/myapplication/` (its package is `tues.sipy.app`); below it is shortened to `app/`.

## Android

### Layers (Clean Architecture) + MVP

**Problem.** Screens need data from Cognito and the API, plus rules such as "when does this schedule run next?". If an Activity did all of that, it couldn't be tested without a phone.

**Pattern.** The code is split into layers, and each layer only depends on the ones below it:

| Layer | Folder | Holds |
|---|---|---|
| UI | `app/ui/` | Activities and Fragments (the **View**) and Presenters |
| Data | `app/data/`, `app/data/remote/` | Source interfaces and their HTTP implementations, DTOs, the DTO → domain mapper |
| Domain | `app/domain/` | Plain model classes (`Device`, `Schedule`, `ClimateReading`) and `ScheduleTimes`, which works out when a schedule runs |
| Cross-cutting | `app/auth/`, `app/core/`, `app/push/` | Sign-in and tokens, `Clock` and threads, push notifications |

Each screen uses **Model–View–Presenter**. The Activity or Fragment implements a small View interface (for example `LoginContract.View`) and only shows what it is told. The Presenter (`LoginPresenter`, `HomePresenter`, `PlanPresenter`…) holds the screen logic and knows nothing about Android views. `BasePresenter` attaches and detaches the view. `PresenterHolder` keeps a presenter alive across screen rotations. Screens that depend on the selected device share `DeviceTabPresenter`.

**Why it fits.** Presenters are plain Java, so the unit tests drive them with fakes and check what the View was told. Examples are `HomePresenterTest` and `PlanPresenterTest` in `android/app/src/test/`.

### Repository

**Problem.** Presenters need schedules and devices, but shouldn't care whether those come from HTTP, a cache or a test.

**Pattern.** Presenters see interfaces: `ScheduleSource`, `ScheduleEditing`, `DeviceSource`, `ClimateSource` in `app/data/`. `RemoteScheduleRepository`, `RemoteDeviceSource` and `RemoteClimateSource` in `app/data/remote/` implement them over the REST API. `DeviceSelector` adds "which device is selected" on top.

**Why it fits.** Swapping the backend, or using an in-memory fake in tests (`FakeSipyCloud`), needs no change in any presenter.

### Dependency injection and the composition root

**Problem.** Classes need collaborators (HTTP client, token store, clock). If each class built its own, nothing could be replaced in tests, and the wiring would be spread everywhere.

**Pattern.** Every class receives its dependencies through its constructor. Exactly one place builds the real objects:

| Part | Composition root |
|---|---|
| Android | `app/AppContainer.java` (created once in `SipyApplication`) |
| Cloud | `cloud/lambda/handlers.py` (built once per Lambda container with `lru_cache`) |
| Firmware | `hardware/code/code.ino` (global objects passed into `Device`) |

**Why it fits.** Tests pass in fakes. `AppContainer`, `handlers.py` and `code.ino` are the only places that name concrete classes.

### Adapter (Android)

`CognitoAuthService` turns Cognito's JSON-over-HTTP API into the app's own `AuthService` interface (`signIn`, `signUp`, `confirmSignUp`…) and `AuthFailure` kinds. `SipyApi` wraps OkHttp and turns HTTP status codes into `DataError` kinds. `DtoMapper` turns API JSON into domain objects. The rest of the app never sees Cognito or HTTP details.

## Cloud

### Layers and Repository

`routes.py` (HTTP) → `services.py` (rules: validation, ownership, shadow sync, freeze warning) → `repositories.py` (all SQL) and `gateways.py` (AWS). Services contain no SQL and no boto3 calls. Each repository class (`UserRepository`, `DeviceRepository`, `ScheduleRepository`, `SkippedRunRepository`, `ReadingRepository`, `WateringEventRepository`) owns one table, so a schema change touches one class.

### Adapter (gateways around the AWS SDK)

**Problem.** boto3 calls are verbose, and the services shouldn't depend on AWS details.

**Pattern.** Small classes wrap each AWS API behind a method that says what Sipy needs:

| Adapter | File | Wraps | Sipy-shaped method |
|---|---|---|---|
| `DataApi` | `cloud/lambda/sipy/db.py` | RDS Data API `execute_statement` | `query`, `query_one`, `execute` with named parameters |
| `ShadowGateway` | `cloud/lambda/sipy/gateways.py` | IoT Data `update_thing_shadow` | `update_desired(thing, desired)` |
| `SnsPushGateway` | `cloud/lambda/sipy/gateways.py` | SNS `create_platform_endpoint`, `publish` | `endpoint_for(token)`, `send(endpoint, title, body, data)` |

**Why it fits.** The tests in `cloud/lambda/tests/` replace each adapter with a fake from `fakes.py`, so they run without AWS.

### Strategy for the notifier

`TelemetryService` needs "something that sends a freeze warning". `handlers.py` gives it a `PushNotifier` (SNS) when `PUSH_PLATFORM_APP_ARN` is set, otherwise a `LogNotifier` that only writes to the log. The backend therefore works before Firebase is set up.

## Firmware

### State (device lifecycle)

**Problem.** One wake goes through clear phases: Wi-Fi setup if needed, syncing with the cloud, watering, sleeping. Each phase decides what comes next, and a wake can skip phases (no Wi-Fi → straight to watering from storage).

**Pattern.** `hardware/code/Device.h` has a `DeviceState` base class and four states: `ProvisioningState`, `SyncingState`, `WateringState`, `SleepingState`. Each `run()` does its work and returns the next state. `Device::run()` loops until no state is left.

```mermaid
stateDiagram-v2
    [*] --> Provisioning: no Wi-Fi saved, 3 failed wakes, or BOOT held 5 s
    [*] --> Syncing: otherwise
    Provisioning --> Syncing: Wi-Fi saved
    Provisioning --> Watering: portal timed out or postponed
    Syncing --> Watering: synced, or offline
    Watering --> Sleeping
    Sleeping --> Provisioning: BOOT held 5 s
    Sleeping --> [*]: deep sleep
```

**Why it fits.** Each phase is short and readable, and the offline path is just a different arrow.

### Observer (`TopicDispatcher`)

**Problem.** PubSubClient has one callback for all incoming MQTT messages, but `get/accepted`, `get/rejected` and `update/delta` each need different handling.

**Pattern.** `hardware/code/TopicDispatcher.h`: handlers (`TopicHandler`) subscribe to a topic, and the MQTT callback calls `dispatch(topic, payload)`, which notifies the handler for that topic. `AwsCloudClient` registers its shadow handlers there.

**Why it fits.** Adding a topic means adding a handler, without touching the callback.

### Command (`ShadowCommands.h`)

**Problem.** A shadow document can carry several independent changes (new schedules, a new skip token, new skipped runs). Each must be applied to storage and logged.

**Pattern.** `hardware/code/ShadowCommands.h`: `ShadowCommand` with `apply(ScheduleStore&)`, and `ReplaceSchedulesCommand`, `SkipNextWateringCommand` and `SkipRunsCommand`. `shadowCommandsFor(update, …)` turns a parsed shadow update into a list of commands, and `Device::applyCloudUpdate` runs them, then reports the stored state.

**Why it fits.** The same commands are used for `get/accepted` and for `update/delta`. Each change is one small class.

### Strategy / interfaces (`ClimateSensor`, `CloudClient`)

`ClimateSensor.h` is an interface with `read()`; `DhtClimateSensor.h` is the DHT11 implementation. `CloudClient.h` is an interface (publish reading, publish watering, sync shadow, take delta, report, disconnect); `AwsCloudClient.h` is the MQTT/TLS implementation. `Device` only knows the interfaces, so a DHT22 or another cloud needs a new class, not a change to `Device`.

## System level

### Publish–subscribe

The device never calls the backend directly. It publishes to `sipy/<codename>/telemetry`, and the IoT rule subscribes to `sipy/+/telemetry` and calls `sipy-telemetry`. Device and backend don't need to know about each other, and one rule serves every device.

### Device Shadow (digital twin)

The shadow is a JSON copy of the device kept in AWS. The app (through `sipy-api`) writes what it **wants** (`desired`), and the device writes what it **has** (`reported`). The difference is the `delta`. Because the device sleeps for up to 30 minutes, it can't receive commands live. On each wake it asks for the shadow, applies the changes and reports back, which clears the delta. See [architecture.md](architecture.md#mqtt-topics-and-messages).

## Design principles

- **Single responsibility.** Each class has one job: `WateringPlanner` only does schedule maths, `ScheduleStore` only does NVS storage, `repositories.py` is the only place with SQL, `ChartSeries` only computes the chart's axes.
- **Dependency inversion.** High-level code depends on interfaces, not on AWS, Cognito or hardware: `ClimateSensor`/`CloudClient` on the device, `AuthService`/`ScheduleSource`/`Clock` in the app, and the gateways in the cloud. The composition roots pick the real implementations.
- **Testability with fakes.** Because of the two points above, every part has tests without real infrastructure:
  - **Android:** presenters with fakes from `android/app/src/test/.../testing/`, HTTP with MockWebServer.
  - **Cloud:** services and routes with `cloud/lambda/tests/fakes.py`.
  - **Firmware:** `CloudJson.h` (pure parsing and building, no Arduino) with `hardware/code/test/CloudJsonTest.cpp`.
