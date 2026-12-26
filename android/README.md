# Sipy — Android app

The Android app for Sipy: sign in, add your Sipy devices, and plan when they water.

## Requirements

- Android Studio (recent version) with JDK 11 or newer
- Android SDK 36 (compile/target), runs on Android 7.0+ (minSdk 24)

## Build and run

Open the `android/` folder in Android Studio and press **Run**, or from the command line:

```sh
./gradlew assembleDebug        # build the debug APK
./gradlew installDebug         # install it on a connected phone/emulator
./gradlew test                 # run the unit tests
```

On Windows use `gradlew.bat` instead of `./gradlew`.

### Demo account

There is no backend yet, so accounts, devices and schedules live in an in-memory fake. **Everything
resets when the app is closed.** This account exists on every start, with one device and two schedules:

- **Email:** `demo@sipy.bg`
- **Password:** `sipy1234`

You can also register a new account. To try adding a device, use one of these codes:
`SIPY-9B1C-2D4E` or `SIPY-7H3J-5K8L`.

Temperature and humidity are invented sample data. The app does not label them as such.

## Features

| Screen | Status |
|---|---|
| Sign in / register | Done (against the fake service) |
| Начало: device status, next watering, cancel it or bring it back | Done (fake data) |
| План: create, edit, delete, turn schedules on and off | Done (fake data) |
| Климат: temperature and humidity over 24 hours | Done (sample data) |
| Add a device by its code, switch between devices | Done (fake data) |
| Settings: rename or remove a device, sign out | Done (fake data) |
| Real backend, saved data, connecting a device to Wi-Fi | Planned |

## Code structure

All code is in `app/src/main/java/com/example/myapplication/`:

| Package | Purpose |
|---|---|
| `AppContainer` | The composition root: the only place that chooses concrete classes. Everything else gets interfaces through its constructor. |
| `auth/` | Sign-in and sign-up (`AuthService`), the signed-in session, input validation |
| `core/` | Small abstractions over time (`Clock`) and threads (`ResultDispatcher`) so logic can be tested |
| `domain/` | Plain model classes (`Device`, `Schedule`, `ClimateReading`…) and `ScheduleTimes`, which works out when a schedule runs |
| `data/` | Interfaces for devices, schedules and climate, and which device is selected |
| `data/fake/` | `FakeSipyCloud` and `FakeClimateSource`, which stand in for the backend, and their demo data |
| `ui/` | Activities, fragments and presenters (MVP), plus shared buttons and helpers |

Screens follow **MVP**: the Activity implements a `View` interface and passes user actions to a
`Presenter`, which holds the logic and has no Android dependencies.

### Moving to a real backend

The fakes are built only in `AppContainer`. To switch to AWS, write Cognito and REST
implementations of `AuthService`, `DeviceSource`, `ScheduleSource`, `ClimateSource`, etc., and build those in
`AppContainer` instead. No screen needs to change.

## Tests

Unit tests are in `app/src/test/`. `FixedClock` and `QueuedDispatcher` in `testing/` let tests
control time and run async callbacks on demand.
