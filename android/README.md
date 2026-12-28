# Sipy — Android app

The Android app for Sipy: create an account or sign in, add your devices by code, see their climate readings, and plan when they water. It talks to the Sipy AWS backend (Cognito for accounts, API Gateway for data).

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

Push notifications need `app/google-services.json` from the Firebase console (project settings → Android app `tues.sipy.app`). The `google-services` Gradle plugin reads it at build time; the build fails without it.

## Build and run

Open the `android/` folder in Android Studio and press **Run**, or from the command line:

```sh
./gradlew assembleDebug        # build the debug APK
./gradlew installDebug         # install it on a connected phone/emulator
./gradlew test                 # run the unit tests
```

On Windows use `gradlew.bat` instead of `./gradlew`.

Create an account on the sign-up screen ("Регистрация" on the login screen). Cognito emails a 6-digit code; after you enter it the app signs you in automatically. Passwords follow Cognito's default policy: at least 8 characters with upper- and lower-case letters, a digit and a symbol.

## Features

| Screen | What it does | API |
|---|---|---|
| Sign in | Email and password; an unconfirmed account goes to the code screen | Cognito `InitiateAuth` (`USER_PASSWORD_AUTH`) |
| Sign up | Email, password, repeat password | Cognito `SignUp` |
| Confirm | 6-digit email code, resend code, then automatic sign-in | Cognito `ConfirmSignUp`, `ResendConfirmationCode` |
| Начало | Device status, latest reading, next watering, skip or undo the next watering | `GET /devices`, `GET /devices/{id}/schedules`, `POST` / `DELETE /devices/{id}/schedules/{sid}/skips`, `POST /devices/{id}/skip-next` |
| План | Create, edit, delete, turn schedules on and off; skip or undo single upcoming runs | `POST` / `PUT` / `DELETE /devices/{id}/schedules…`, `POST` / `DELETE /devices/{id}/schedules/{sid}/skips` |
| Add device | Code from the device label (`SIPY-XXXX-XXXX`), checked before sending; the new device becomes selected. Opened from the device sheet or the "no devices" screen | `POST /devices/claim` |
| Климат | Temperature and humidity over 24 hours with min / average / max | `GET /devices/{id}/climate?hours=24` |
| Settings | Account, selected device, remove device (with confirmation), sign out | `DELETE /devices/{id}` |
| Notifications | Freeze warnings from the backend on the "Предупреждения" channel (`sipy_alerts`); asks for the notification permission on Android 13+ | `POST /me/push-token` |

Server error messages (`{"error": "..."}`) are shown as they are.

### Single-run skip

The plan shows the next 3 runs of every schedule that repeats every 24 hours or more often. Each run has "Пропусни" (skip), and a skipped run shows "пропуска се" with "Върни" (undo). The run time is sent in UTC with minute precision, e.g. `2026-12-29T05:00:00Z`. Schedules every 48 h, 72 h or a week don't offer it, because the app and the device may anchor their runs on different days. "Откажи" on the home screen uses the same single-run skip for the next run, so Home and the plan always agree, and "Върни" on Home undoes it. Only when the next run belongs to a schedule every 48 h or longer does Home fall back to `POST /devices/{id}/skip-next` (the device's `skip_token`), which has no undo.

### Push notifications

The backend sends a freeze warning through SNS to Firebase Cloud Messaging when a device reports a temperature near freezing. The app sends its FCM token to `POST /me/push-token` (`{"token": "…"}`) each time the main screen opens after a sign-in or a cold start, and again from `SipyMessagingService.onNewToken` when Firebase rotates the token while someone is signed in. A failed registration is not shown; it is retried on the next start. While the app is in the background Android shows the notification itself, using the channel, icon and colour set in the manifest; while it is open `SipyMessagingService` shows it, and a newer alert for the same device replaces the old one. Tapping a notification opens the app. On Android 13 and later the main screen asks for `POST_NOTIFICATIONS`; without it no notifications are shown, everything else works.

To test by hand: sign in on an emulator with Google Play, allow notifications, then publish to the user's SNS endpoint (its ARN is in `users.push_endpoint_arn`) with a `fcmV1Message` like the one in `cloud/lambda/sipy/gateways.py`, once with the app open and once in the background.

### Staying signed in

Sign-in stores the ID token, the refresh token and when the ID token expires (from Cognito's `ExpiresIn`, counted on the phone's clock). Before each request `AuthInterceptor` asks `SessionTokens` for a token; a token expiring within a minute is renewed first with Cognito (`REFRESH_TOKEN_AUTH`). This matters because API Gateway answers some token problems with 403, which can't trigger a refresh afterwards. As a backup, a 401 makes `TokenAuthenticator` refresh once and repeat the request. Both paths share one lock, so parallel requests cause a single refresh. If Cognito rejects the refresh token, or the repeated request is 401 again, the tokens are cleared and the app returns to the sign-in screen. If Cognito can't be reached, the request fails with a network error and the session is kept.

## Code structure

All code is in `app/src/main/java/com/example/myapplication/` (package `tues.sipy.app`):

| Package | Purpose |
|---|---|
| `AppContainer` | The composition root: the only place that chooses concrete classes. Everything else gets interfaces through its constructor. |
| `auth/` | `AuthService` and `CognitoAuthService` (also the `TokenRefresher`), `TokenStore` (SharedPreferences), `SessionTokens` (when to refresh), the session, input validation |
| `core/` | Small abstractions over time (`Clock`) and threads (`ResultDispatcher`) so logic can be tested |
| `domain/` | Plain model classes (`Device`, `Schedule`, `ClimateReading`, `ClimateStats`) and `ScheduleTimes`, which works out when a schedule runs |
| `data/` | Source interfaces for devices, schedules and climate, and which device is selected |
| `push/` | `PushRegistrar` (when the FCM token is sent), the Firebase token source, `SipyMessagingService` and `AlertNotifications` (channel and notification) |
| `data/remote/` | OkHttp API client, `AuthInterceptor` (adds the token), `TokenAuthenticator` (refreshes it on 401), DTOs, the DTO → domain mapper and the remote sources |
| `ui/` | Activities, fragments and presenters (MVP), plus shared buttons and helpers |

Screens follow **MVP**: the Activity implements a `View` interface and passes user actions to a `Presenter`, which holds the logic and has no Android dependencies. Network calls run on OkHttp's threads; results are posted back to the main thread by `MainThreadDispatcher`.

## Tests

Unit tests are in `app/src/test/` and run with `./gradlew test`:

- `DtoMapperTest`: JSON → DTO → domain mapping, timestamps, schedule anchors, skipped runs
- `IsoTimeTest`: run times formatted as UTC with minute precision
- `AuthInterceptorTest`: adds the `Authorization` header, renews a token before it expires, signs out when the refresh token is rejected, keeps the session when Cognito is unreachable
- `TokenAuthenticatorTest`: 401 → refresh → retry with the new token, rejected refresh signs out, no retry loop, one refresh for parallel calls, unreachable Cognito keeps the session
- `ChartSeriesTest`: the 24-hour window, time labels every 6 hours, dashed line where readings are missing, round value axes (humidity kept within 0–100 %)
- `PushRegistrarTest`: the token is sent only while signed in, including a sign-out before Firebase answers
- `RemoteScheduleRepositoryTest`, `RemoteDeviceSourceTest`, `RemotePushTokenSinkTest`, `CognitoAuthServiceTest`: real HTTP against MockWebServer (paths, bodies, error messages, refresh flow)
- Presenter tests (`HomePresenterTest`, `PlanPresenterTest`, `ScheduleEditPresenterTest`, `AddDevicePresenterTest`, `SettingsPresenterTest`, `LoginPresenterTest`, `SignUpPresenterTest`, `ConfirmSignUpPresenterTest`) with stand-ins from `testing/` (such as `MockAuthService`), including server errors
- `EmailPasswordValidatorTest`: email, password policy, repeat password, confirmation code
