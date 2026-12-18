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

There is no backend yet, so sign-in uses an in-memory fake. This account exists on every start:

- **Email:** `demo@sipy.bg`
- **Password:** `sipy1234`

You can also register a new account; it lasts until the app is closed.

## Features

| Screen | Status |
|---|---|
| Sign in / register | Done (against the fake service) |
| Main screen with bottom bar: Начало, План, Климат | Navigation done, tabs are placeholders |
| Device list and adding a device by its code | Planned |
| Watering schedules | Planned |

## Code structure

All code is in `app/src/main/java/com/example/myapplication/`:

| Package | Purpose |
|---|---|
| `AppContainer` | The composition root: the only place that chooses concrete classes. Everything else gets interfaces through its constructor. |
| `auth/` | Sign-in and sign-up (`AuthService`), the signed-in session, input validation |
| `core/` | Small abstractions over time (`Clock`) and threads (`ResultDispatcher`) so logic can be tested |
| `domain/` | Plain model classes: `Device`, `DeviceCode`, `Schedule`, `RepeatInterval`, name rules |
| `data/` | Interfaces for loading and saving devices and schedules (implementations to come) |
| `ui/` | Activities, fragments and presenters (MVP), plus shared buttons and helpers |

Screens follow **MVP**: the Activity implements a `View` interface and passes user actions to a
`Presenter`, which holds the logic and has no Android dependencies.

### Moving to a real backend

The fakes are built only in `AppContainer`. To switch to AWS, write Cognito and REST
implementations of `AuthService`, `DeviceSource`, `ScheduleSource`, etc., and build those in
`AppContainer` instead. No screen needs to change.

## Tests

Unit tests are in `app/src/test/`. `FixedClock` and `QueuedDispatcher` in `testing/` let tests
control time and run async callbacks on demand.
