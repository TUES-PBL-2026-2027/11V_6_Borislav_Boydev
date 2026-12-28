# Android app setup from zero

The app is in [`android/`](../android/). It is written in Java with XML layouts and uses MVP; see [design-patterns.md](design-patterns.md#android). [android/README.md](../android/README.md) has the developer details (features, code structure, the test list). This page is the step-by-step setup.

You need the AWS backend first ([aws-setup.md](aws-setup.md)), because the app needs `<API_URL>` and `<CLIENT_ID>`.

## 1. Install Android Studio

1. Install a recent **Android Studio** from developer.android.com/studio. It includes the JDK (17 or newer) that Gradle needs.
2. On first start, let it install the **Android SDK**. The app compiles against **SDK 36** and runs on **Android 7.0 (API 24)** and newer.

## 2. Open the project

**File → Open** → choose the **`android/`** folder, not the repository root.

## 3. `local.properties` (the backend addresses)

The backend addresses aren't in the code. They are read from `android/local.properties`, which is git-ignored, and turned into `BuildConfig` fields.

1. Copy the example:

   ```sh
   cd android
   cp local.properties.example local.properties
   ```

2. Keep the `sdk.dir=…` line that Android Studio adds, and set:

   ```properties
   sipy.apiUrl=<API_URL>
   sipy.cognitoUrl=https://cognito-idp.us-east-1.amazonaws.com/
   sipy.cognitoClientId=<CLIENT_ID>
   ```

   | Key | `BuildConfig` field | Value |
   |---|---|---|
   | `sipy.apiUrl` | `API_URL` | the API Gateway invoke URL, ending in `/prod` |
   | `sipy.cognitoUrl` | `COGNITO_URL` | Cognito's endpoint for your region |
   | `sipy.cognitoClientId` | `COGNITO_CLIENT_ID` | the app client ID (no secret) |

## 4. `google-services.json` (Firebase)

Put the file you downloaded in [aws-setup.md step 8](aws-setup.md#8-push-notifications-firebase-and-sns) into **`android/app/google-services.json`**. The `google-services` Gradle plugin reads it at build time. **The build fails without it.**

## 5. Gradle sync

Click **Sync Project with Gradle Files** (the elephant icon), or **File → Sync Project with Gradle Files**. Sync again whenever you change `local.properties`.

## 6. Run the app

### On a phone

1. On the phone: **Settings → About phone** → tap **Build number** seven times. This turns on **Developer options**.
2. **Settings → System → Developer options** → turn on **USB debugging**.
3. Connect the phone with a USB cable and accept the "Allow USB debugging?" prompt on the phone.
4. In Android Studio, choose the phone in the device menu and press **Run ▶**.

**Wireless instead of a cable** (Android 11+, phone and computer on the same Wi-Fi): Developer options → **Wireless debugging** on. In Android Studio: device menu → **Pair Devices Using Wi-Fi**, then scan the QR code from the phone.

### On an emulator

**Device Manager** → **Create virtual device** → for example *Medium Phone* → a system image **with Google Play** (the Play Store icon in the list). **Push notifications only work on an image with Google Play**, because FCM needs Google Play services. Then **Run ▶**.

### Command line

```sh
./gradlew assembleDebug     # build app/build/outputs/apk/debug/app-debug.apk
./gradlew installDebug      # install it on the connected phone/emulator
```

On Windows use `gradlew.bat`.

## 7. See the logs

**Logcat** tab → filter **`package:tues.sipy.app`**. This shows only Sipy's messages.

## 8. Run the tests

```sh
cd android
./gradlew test
```

These are unit tests only (presenters, HTTP against MockWebServer, the chart axes, token refresh…), and they need no phone. The list is in [android/README.md → Tests](../android/README.md#tests).

## 9. Using the app

1. **Create an account.** On the sign-in screen tap **Регистрация**. Enter your email and a password: at least 8 characters, with upper- and lower-case letters, a digit and a symbol. Cognito emails you a **6-digit code**. Type it in, and the app signs you in by itself.
2. **Allow notifications.** On Android 13 and newer the app asks the first time the main screen opens. Allow it to get freeze warnings.
3. **Add your device.** Tap **Добави устройство**: on the "no devices" screen, or in the device menu under the device name. Type the code from the sticker, for example `SIPY-47AC-7K3M`. Upper or lower case both work.
4. **Plan watering.** **План** tab → **Нов график**: name, start time, how often (every 1 h … every week) and how long (1–60 min). Use the switch to turn a schedule off; tap it to edit or delete it.
5. **Skip.**
   - **Начало** (home) → **Откажи** skips the next watering; **Върни** undoes it.
   - **План** → under a schedule, each of the next three runs has **Пропусни** (skip) and, once skipped, **Върни**. This is offered only for schedules every 24 hours or more often.
   - The device learns about a skip on its next wake. Wakes happen at least every 30 minutes, and 30 s before each watering.
6. **Climate.** **Климат** tab: the last reading, a 24-hour chart, and min / average / max. Drag along the chart to see a single reading. A dashed line means the device sent no readings for a while.
7. **Freeze warning.** When a reading drops to 1 °C or below, the phone gets "Sipy: risk of freezing", and the device skips watering until it is warmer.
8. **Settings** (gear icon): your account, the selected device, **Премахни устройството** (remove; you can add it again with its code) and **Изход** (sign out).
