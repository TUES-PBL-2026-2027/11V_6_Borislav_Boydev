# Sipy — Android app

The Android app for Sipy: sign in with your Sipy account, see your devices, their climate readings, and plan when they water. It talks to the Sipy AWS backend (Cognito for sign-in, API Gateway for data).

## Requirements

- Android Studio (recent version) with JDK 17 or newer (the one bundled with Android Studio works)
- Android SDK 36 (compile/target), runs on Android 7.0+ (minSdk 24)

## Configuration

The backend addresses are read from `local.properties` (git-ignored) and exposed as `BuildConfig` fields. Copy the example and keep the `sdk.dir` line Android Studio adds:

```sh
cp local.properties.example local.properties
```

| Key | BuildConfig field | Value |
|---|---|---|
| `sipy.apiUrl` | `API_URL` | API Gateway base URL, ending in `/prod` |
| `sipy.cognitoUrl` | `COGNITO_URL` | `https://cognito-idp.<region>.amazonaws.com/` |
| `sipy.cognitoClientId` | `COGNITO_CLIENT_ID` | Cognito app client ID (public client, `USER_PASSWORD_AUTH`) |

Sync Gradle after changing them.

## Build and run

Open the `android/` folder in Android Studio and press **Run**, or from the command line:

```sh
./gradlew assembleDebug        # build the debug APK
./gradlew installDebug         # install it on a connected phone/emulator
./gradlew test                 # run the unit tests
```

On Windows use `gradlew.bat` instead of `./gradlew`.

Sign in with an existing Cognito user. The app has no sign-up screen; users are created in Cognito.

## Features

| Screen | What it does | API |
|---|---|---|
| Sign in | Email and password | Cognito `InitiateAuth` (`USER_PASSWORD_AUTH`) |
| Начало | Device status, latest reading, next watering, "skip next watering" | `GET /devices`, `GET /devices/{id}/schedules`, `POST /devices/{id}/skip-next` |
| План | Create, edit, delete, turn schedules on and off | `POST` / `PUT` / `DELETE /devices/{id}/schedules…` |
| Климат | Temperature and humidity over 24 hours with min / average / max | `GET /devices/{id}/climate?hours=24` |
| Settings | Account, selected device, sign out | – |

Server error messages (`{"error": "..."}`) are shown as they are. When the API answers 401, the token is cleared and the app returns to the sign-in screen.

## Code structure

All code is in `app/src/main/java/com/example/myapplication/` (package `tues.sipy.app`):

| Package | Purpose |
|---|---|
| `AppContainer` | The composition root: the only place that chooses concrete classes. Everything else gets interfaces through its constructor. |
| `auth/` | `AuthService` and `CognitoAuthService`, `TokenStore` (SharedPreferences), the session, input validation |
| `core/` | Small abstractions over time (`Clock`) and threads (`ResultDispatcher`) so logic can be tested |
| `domain/` | Plain model classes (`Device`, `Schedule`, `ClimateReading`, `ClimateStats`) and `ScheduleTimes`, which works out when a schedule runs |
| `data/` | Source interfaces for devices, schedules and climate, and which device is selected |
| `data/remote/` | OkHttp API client, `AuthInterceptor`, DTOs, the DTO → domain mapper and the remote sources |
| `ui/` | Activities, fragments and presenters (MVP), plus shared buttons and helpers |

Screens follow **MVP**: the Activity implements a `View` interface and passes user actions to a `Presenter`, which holds the logic and has no Android dependencies. Network calls run on OkHttp's threads; results are posted back to the main thread by `MainThreadDispatcher`.

## Tests

Unit tests are in `app/src/test/` and run with `./gradlew test`:

- `DtoMapperTest`: JSON → DTO → domain mapping, timestamps, schedule anchors
- `AuthInterceptorTest`: adds the `Authorization` header, a 401 clears the token
- `RemoteScheduleRepositoryTest`, `CognitoAuthServiceTest`: real HTTP against MockWebServer
- Presenter tests (`HomePresenterTest`, `ScheduleEditPresenterTest`, `LoginPresenterTest`) with fake sources from `testing/`, including server errors
