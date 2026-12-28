# AWS setup from zero (manual provisioning)

This guide builds the whole Sipy backend by hand in the AWS console. Do the steps in order, because later steps need values from earlier ones. Keep a text file open, and copy each value into it as you go:

| Placeholder | What it is | Step |
|---|---|---|
| `<ACCOUNT_ID>` | Your 12-digit AWS account ID | 0 |
| `<DB_CLUSTER_ARN>` | ARN of the Aurora cluster `sipy-db` | 1 |
| `<DB_SECRET_ARN>` | ARN of the database secret in Secrets Manager | 1 |
| `<IOT_ENDPOINT>` | Device data endpoint, `xxxxxxxx-ats.iot.us-east-1.amazonaws.com` | 3 |
| `<USER_POOL_ID>` | Cognito user pool ID, `us-east-1_xxxxxxxxx` | 7 |
| `<CLIENT_ID>` | Cognito app client ID | 7 |
| `<PLATFORM_APP_ARN>` | SNS platform application `sipy-android` | 8 |
| `<API_URL>` | `https://<id>.execute-api.us-east-1.amazonaws.com/prod` | 9 |

The example device is `SIPY-47AC`, and its sticker code is `SIPY-47AC-7K3M`.

## 0. Account basics

1. **Use an account on the Paid plan.** On the Free plan, Aurora only offers the "express configuration". That has no Secrets Manager secret, and the RDS Data API needs one.
2. **Set a budget alert:** Billing and Cost Management → **Budgets** → **Create budget** → *Use a template* → **Monthly cost budget** → amount **$10** → your email → **Create budget**. You get an email before costs surprise you.
3. **Choose the region `us-east-1` (N. Virginia)** in the region menu at the top right, and **keep it for every step**. Most "it doesn't exist" problems come from a resource created in another region.
4. Note your account ID (top right menu) as `<ACCOUNT_ID>`.

## 1. Aurora Serverless v2 (the database)

Aurora holds users, devices, schedules and history. Serverless v2 means it grows and shrinks in capacity units (ACU) instead of running a fixed server.

1. **RDS** → **Databases** → **Create database**.
2. **Full configuration** (not "Easy create").
3. Engine: **Aurora (PostgreSQL Compatible)**.
4. Templates: **Dev/Test**.
5. Settings:
   - DB cluster identifier: **`sipy-db`**
   - Master username: **`postgres`**
   - Credentials management: **Managed in AWS Secrets Manager**. This creates the secret the Lambdas use, so nobody types the password.
6. Instance configuration → **Cluster scalability type: Serverless (v2)**. Capacity range: minimum **0.5 ACU**, maximum **1 ACU**.
   - *About 0 ACU and auto-pause:* if you set the minimum to **0**, Aurora pauses when nobody uses it and costs almost nothing. The trade-off is a cold start: the first request after a pause waits several seconds while the database wakes up, and a Lambda can time out on that first call. 0.5 ACU never pauses, so it answers at once but costs money all the time. See step 11.
7. Connectivity: **default VPC**, **Public access: No**. The Data API works over HTTPS without network access to the cluster.
8. **Enable the RDS Data API** (a check box under Connectivity / additional configuration).
9. Monitoring: **Database Insights – Standard**, **Enhanced Monitoring off**. Both extras cost money and aren't needed.
10. **Additional configuration**:
    - Initial database name: **`sipy`**. Without this, no database called `sipy` exists.
    - Backup retention: **1 day**
    - Deletion protection: **off**, so you can delete it at the end.
11. **Create database**, and wait until the status is *Available* (about 10 minutes).
12. Open the cluster `sipy-db` → **Configuration**: copy the **ARN** as `<DB_CLUSTER_ARN>`.
13. **Secrets Manager** → **Secrets** → the secret whose name starts with `rds!cluster-…` → copy its **Secret ARN** as `<DB_SECRET_ARN>`.

**Forgot the Data API?** Open **CloudShell** (the `>_` icon in the console's top bar) and run:

```bash
aws rds enable-http-endpoint --resource-arn <DB_CLUSTER_ARN>
```

## 2. Create the tables

1. **RDS** → **Query editor**.
2. Connect: database instance or cluster **`sipy-db`**, database username **Connect with a Secrets Manager ARN**, paste `<DB_SECRET_ARN>`, database name **`sipy`** → **Connect to database**.
3. Paste all of [cloud/db/schema.sql](../cloud/db/schema.sql) and **Run**.
   > ⚠️ `schema.sql` starts with `DROP TABLE … CASCADE`. Running it again **deletes all Sipy data**.
4. Choose the sticker secret: **4 characters, A–Z and 0–9**, for example `7K3M`. The full sticker code is then `SIPY-47AC-7K3M`. Write it on the device.
5. Open [cloud/db/seed.sql](../cloud/db/seed.sql), put your secret **in upper case** inside `convert_to('…', 'UTF8')`, paste it and **Run**. Only the SHA-256 hash of the secret is stored; see [database.md](database.md#devices).
6. Check: `SELECT codename, user_id FROM devices;` should show `SIPY-47AC` with an empty `user_id`.

Don't commit `seed.sql` with your real secret in it.

## 3. IoT Core (the device's MQTT connection)

### 3.1 Policy

The policy says what a device certificate may do. `${iot:Connection.Thing.ThingName}` is replaced by the name of the thing the certificate is attached to. So `SIPY-47AC` can only connect as `SIPY-47AC`, and only use its own topics.

1. **IoT Core** → **Security** → **Policies** → **Create policy**.
2. Name: **`SipyDevicePolicy`** → **JSON**.
3. Paste [cloud/iot/policy.json](../cloud/iot/policy.json), and replace `REGION` with `us-east-1` and `ACCOUNT_ID` with `<ACCOUNT_ID>` everywhere.
4. **Create**.

In the policy, a `topic/…` resource is for **Publish** and **Receive** (a real topic name). A `topicfilter/…` resource is for **Subscribe** (a filter that may contain `+` or `#`). That is why the shadow appears in both forms.

### 3.2 Thing and certificate

1. **IoT Core** → **Manage** → **All devices** → **Things** → **Create things** → **Create single thing**.
2. Thing name: **`SIPY-47AC`**. This must be the same as `DEVICE_ID` in `hardware/code/Config.h` and the `codename` in the database.
3. Device Shadow: **Unnamed shadow (classic)**.
4. Certificate: **Auto-generate a new certificate (recommended)**.
5. Attach policy: **`SipyDevicePolicy`** → **Create thing**.
6. **Download everything now:** the **device certificate**, the **private key** and **Amazon Root CA 1**. AWS shows the private key **only once**.
   > Never commit these files. They go only into `hardware/code/secrets.h`, which is git-ignored.

### 3.3 Endpoint

**IoT Core** → **Settings** → **Device data endpoint**, or in CloudShell:

```bash
aws iot describe-endpoint --endpoint-type iot:Data-ATS
```

Copy it as `<IOT_ENDPOINT>` (it ends in `-ats.iot.us-east-1.amazonaws.com`).

### 3.4 Quick test with the MQTT test client

**IoT Core** → **Test** → **MQTT test client**:

- **Subscribe** to `sipy/+/telemetry` and to `$aws/things/SIPY-47AC/shadow/#`.
- **Publish** to `sipy/SIPY-47AC/telemetry`:

  ```json
  {"type": "reading", "temperature_c": 18.4, "humidity_pct": 61}
  ```

  You see your own message. After step 6 it also lands in the database.

## 4. IAM role for the Lambdas

The Lambdas need permission to use the Data API, read the database secret, write the Device Shadow and send push messages.

1. **IAM** → **Roles** → **Create role**.
2. Trusted entity: **AWS service**, use case **Lambda**. Pick the normal "Lambda" use case, *not* a service-linked role.
3. Permissions: **`AWSLambdaBasicExecutionRole`** (lets the Lambda write logs to CloudWatch) → **Next**.
4. Role name: **`sipy-lambda-role`** → **Create role**.
5. Open the role → **Add permissions** → **Create inline policy** → **JSON**. Paste [cloud/iam/lambda-policy.json](../cloud/iam/lambda-policy.json) and replace:
   - `REGION` → `us-east-1`, `ACCOUNT_ID` → `<ACCOUNT_ID>`
   - `PASTE_DB_SECRET_ARN_HERE` → `<DB_SECRET_ARN>`
6. Name it `sipy-lambda-access` → **Create policy**.

| Statement | Allows | Used for |
|---|---|---|
| `Database` | `rds-data:ExecuteStatement` on `sipy-db` | all SQL |
| `DatabaseSecret` | `secretsmanager:GetSecretValue` on the DB secret | the Data API reads the password |
| `DeviceShadow` | `iot:UpdateThingShadow`, `iot:GetThingShadow` | `sipy-api` writes `desired` |
| `PushNotifications` | `sns:CreatePlatformEndpoint`, `sns:SetEndpointAttributes`, `sns:Publish` | push tokens and the freeze warning |

## 5. The two Lambdas

### 5.1 Build the package

On your computer, or in CloudShell after uploading the `cloud/lambda` folder:

```bash
cd cloud/lambda
zip -r ../sipy-lambda.zip handlers.py sipy -x '*/__pycache__/*'
```

The code needs only the Python standard library and boto3, which Lambda already has.

### 5.2 Create the functions

Do this twice, once for **`sipy-telemetry`** and once for **`sipy-api`**:

1. **Lambda** → **Create function** → **Author from scratch**.
2. Name: `sipy-telemetry` (second time: `sipy-api`). Runtime: **Python 3.12** or newer. Architecture: x86_64, or **arm64** (a little cheaper).
3. **Change default execution role** → **Use an existing role** → **`sipy-lambda-role`** → **Create function**.
4. **Code** → **Upload from** → **.zip file** → `sipy-lambda.zip`. Upload the same zip to both functions.
5. **Runtime settings** → **Edit** → Handler:

   | Function | Handler |
   |---|---|
   | `sipy-telemetry` | `handlers.telemetry_handler` |
   | `sipy-api` | `handlers.api_handler` |

6. **Configuration** → **General configuration** → **Edit** → Timeout **30 s**. The default is 3 s, which is too short when Aurora is waking up.
7. **Configuration** → **Environment variables** → **Edit**:

   | Key | Value |
   |---|---|
   | `DB_CLUSTER_ARN` | `<DB_CLUSTER_ARN>` |
   | `DB_SECRET_ARN` | `<DB_SECRET_ARN>` |
   | `DB_NAME` | `sipy` |
   | `IOT_ENDPOINT` | `https://<IOT_ENDPOINT>`, with `https://` in front |
   | `PUSH_PLATFORM_APP_ARN` | `<PLATFORM_APP_ARN>`; add it after step 8 |
   | `FREEZE_THRESHOLD_C` | optional, only on `sipy-telemetry`; default `1.0` |

   Until `PUSH_PLATFORM_APP_ARN` is set, push tokens are only stored, and freeze warnings only go to the log.

### 5.3 Test

On `sipy-telemetry` → **Test** → **Create new event**. Paste [cloud/test-events/telemetry-reading.json](../cloud/test-events/telemetry-reading.json) → **Test**. The result should be `{"result": "reading"}`, and the row appears in `sensor_readings`. Do the same with [telemetry-watering.json](../cloud/test-events/telemetry-watering.json). The console's Test button calls the function synchronously, so you see the result and log straight away.

## 6. IoT rule (telemetry into the Lambda)

1. **IoT Core** → **Message routing** → **Rules** → **Create rule**.
2. Name: **`sipy_telemetry`**. Rule names can't contain hyphens.
3. SQL version 2016-03-23, statement from [cloud/iot/rule.sql](../cloud/iot/rule.sql):

   ```sql
   SELECT *, topic(2) AS codename, timestamp() AS received_ms FROM 'sipy/+/telemetry'
   ```

   `topic(2)` is the second part of the topic, the codename. `received_ms` is the time the message arrived, used when the device doesn't know the time.
4. Action: **Lambda** → **`sipy-telemetry`** → **Create**. The console adds the permission for IoT to call the function.
5. Test: publish the reading from step 3.4 again, and check that `sensor_readings` has a new row.

## 7. Cognito (accounts)

1. **Cognito** → **User pools** → **Create user pool**.
2. Application type: **Mobile app**. Name it `sipy-android`.
3. Sign-in identifiers: **Email**. **Self-registration: on**. Required attributes: email.
4. Email verification: **on** (Cognito sends a 6-digit code; "Send email with Cognito" is fine for a school project).
5. **Create**. Then copy the **User pool ID** as `<USER_POOL_ID>`.
6. **App clients** → the client → **Edit**:
   - **Client secret: none.** A mobile app can't keep a secret.
   - Authentication flows: **`ALLOW_USER_PASSWORD_AUTH`** and **`ALLOW_REFRESH_TOKEN_AUTH`**. These are the only two flows the app and the test script use.
7. Copy the **Client ID** as `<CLIENT_ID>`.

**A user created by an admin** (in the console, instead of through the app) starts in `FORCE_CHANGE_PASSWORD`, and sign-in returns `NEW_PASSWORD_REQUIRED`. Give it a permanent password from CloudShell:

```bash
aws cognito-idp admin-set-user-password --user-pool-id <USER_POOL_ID> \
  --username you@example.com --password '<a strong password>' --permanent
```

Passwords follow Cognito's default policy: at least 8 characters, with upper- and lower-case letters, a digit and a symbol.

## 8. Push notifications (Firebase and SNS)

The freeze warning goes Lambda → SNS → Firebase Cloud Messaging → phone.

1. **Firebase console** (console.firebase.google.com) → **Add project** → name `sipy`. Google Analytics isn't needed: turn it off.
2. **Add app** → **Android** → package name **`tues.sipy.app`**. It must match `applicationId` in `android/app/build.gradle.kts`.
3. Download **`google-services.json`** and put it in **`android/app/`**. It identifies the Firebase project and isn't a secret in the usual sense. The build fails without it.
4. Project settings → **Service accounts** → **Generate new private key**. This JSON file **is a secret**: never commit it, and delete it after the next step.
5. **SNS** → **Mobile** → **Push notifications** → **Create platform application**:
   - Name **`sipy-android`**, platform **Firebase Cloud Messaging (FCM)**
   - Authentication: **Token** (FCM HTTP v1) → upload the service-account JSON
   - **Create**, then copy its ARN as `<PLATFORM_APP_ARN>`.
6. Put `<PLATFORM_APP_ARN>` into `PUSH_PLATFORM_APP_ARN` on **both** Lambdas (step 5.2). `sipy-api` needs it to create endpoints, and `sipy-telemetry` needs it to send.

**Test a push by hand.** Sign in on the phone, which sends the token. In SNS, open the `sipy-android` application, and an endpoint appears. Select it → **Publish message** → **Custom payload for each delivery protocol**, and paste:

```json
{
  "default": "Sipy test",
  "GCM": "{\"fcmV1Message\":{\"message\":{\"notification\":{\"title\":\"Sipy: risk of freezing\",\"body\":\"Градина: 0.6 °C. Waterings are skipped until it gets warmer.\"},\"data\":{\"type\":\"freeze\",\"device\":\"SIPY-47AC\",\"temperature_c\":\"0.6\"}}}}"
}
```

This is the same shape that `SnsPushGateway.send` uses. If you choose **Identical payload for all delivery protocols** instead, the text arrives as a *data-only* message. Android hands that to the app without showing anything, so it looks as if nothing arrived.

## 9. API Gateway (the REST API for the app)

1. **API Gateway** → **Create API** → **REST API** → **Build**. Name **`sipy-api`**, endpoint type **Regional** → **Create API**.
2. **Authorizers** → **Create authorizer**: name `sipy-cognito`, type **Cognito**, user pool `sipy-android`, **Token source: `Authorization`** → **Create**.
3. **Resources** → select `/` → **Create resource** → **Proxy resource** on, resource path `{proxy+}` → **Create**.
4. On `/{proxy+}`, the **ANY** method: integration type **Lambda function**, **Lambda proxy integration on**, function **`sipy-api`** → **Save**. Allow the permission prompt.
5. **ANY** → **Method request** → **Edit** → **Authorization: `sipy-cognito`** → **Save**. Without this, the Lambda answers "Missing Cognito claims".
6. **Deploy API** → new stage **`prod`** → **Deploy**. Copy the **Invoke URL** as `<API_URL>`.
   > Changes in API Gateway take effect only after you **Deploy API** again.
7. Test: `curl -i <API_URL>/devices` without a token must return **401**.

## 10. Check everything end to end

The script [cloud/scripts/fast-full-test.sh](../cloud/scripts/fast-full-test.sh) signs in through Cognito and calls the real API. Upload it to **CloudShell** and run:

```bash
API=<API_URL> CLIENT_ID=<CLIENT_ID> SIPY_USER=you@example.com SIPY_PASSWORD='...' \
  bash fast-full-test.sh
```

It calls, in order: `GET /devices`, `GET …/climate`, `POST` and `GET …/schedules`, `POST …/skip-next`, `GET …/waterings` and `POST /me/push-token`. It uses device ID 1; set `DEVICE_ID` for another one.

The script does **not** claim the device or skip a single run. The device must already be linked to the user, or the device calls answer 404. Do those two steps first, by hand, in the same shell:

```bash
TOKEN=$(aws cognito-idp initiate-auth --auth-flow USER_PASSWORD_AUTH --client-id <CLIENT_ID> \
  --auth-parameters "USERNAME=you@example.com,PASSWORD=..." \
  --query 'AuthenticationResult.IdToken' --output text)

curl -s -X POST -H "Authorization: $TOKEN" -d '{"code": "SIPY-47AC-7K3M"}' <API_URL>/devices/claim
curl -s -X POST -H "Authorization: $TOKEN" -d '{"run_at": "2026-12-29T05:00:00Z"}' \
  <API_URL>/devices/1/schedules/1/skips
```

A claim returns the device. The skip needs a schedule every 24 h or more often, and a run time in the future. Then check that the shadow has the new `desired` state: **IoT Core** → **Things** → `SIPY-47AC` → **Device Shadows** → **Classic Shadow**.

Note that the script registers the push token `smoke-test-token`. Sign in on the phone again afterwards, so the real token replaces it.

## 11. Costs and cleanup

| Service | Cost for Sipy |
|---|---|
| **Aurora Serverless v2** | The only real cost. At a minimum of 0.5 ACU it runs all the time: about **$44 a month** in us-east-1 (check the current price on the AWS pricing page). |
| Lambda, API Gateway, IoT Core, Cognito, SNS, Secrets Manager | A few cents a month at this volume (one secret costs about $0.40 a month) |

- **When you aren't using it:** RDS → `sipy-db` → **Modify** → minimum capacity **0 ACU**. Aurora then pauses and costs almost nothing, at the price of a slow first request (step 1).
- **Delete everything** (reverse order): the API Gateway API; the Cognito user pool; the SNS platform application; both Lambdas; the IoT rule; the thing, its certificate (deactivate it first) and the policy; the IAM role; the Aurora cluster (no final snapshot) and its secret; the CloudWatch log groups `/aws/lambda/sipy-*`; and the Firebase project.

## Troubleshooting

| Symptom | Cause | Fix |
|---|---|---|
| A resource "doesn't exist", or a list is empty | It was created in another region | Switch to **us-east-1** (top right) |
| `AccessDeniedException` in a Lambda log | The inline policy lacks a statement or has a wrong ARN | Compare with [cloud/iam/lambda-policy.json](../cloud/iam/lambda-policy.json) and step 4 |
| `Unable to import module 'handlers'` / `HandlerNotFound` | Wrong handler name, or the zip has a folder around the files | Handler `handlers.api_handler` / `handlers.telemetry_handler`; `handlers.py` must be at the top of the zip |
| `Task timed out after 3.00 seconds` | Default timeout, while Aurora is waking up | Timeout 30 s (step 5.2); try again after a few seconds |
| `{"message": "Unauthorized"}` (401) | Missing or expired ID token, or the authorizer was added but the API wasn't redeployed | Sign in again (ID tokens last 1 hour); **Deploy API** |
| `"Missing Cognito claims: is the authorizer attached?"` | The method has no authorizer | Step 9.5, then **Deploy API** |
| `NEW_PASSWORD_REQUIRED` on sign-in | The user was created by an admin | `admin-set-user-password … --permanent` (step 7) |
| Claim answers 404 "Device code not recognised" | Wrong secret, or `seed.sql` was run with a lower-case secret | Run `seed.sql` again with the secret in upper case |
| Push not shown | (1) Sent as an identical (data-only) payload; (2) another phone signed in last and owns the only endpoint; (3) notifications are turned off for Sipy | (1) Use the custom FCM v1 payload; (2) sign in again on this phone; (3) allow notifications in Android settings |
| Device logs `MQTT connect failed` | Wrong endpoint, certificate not active, or policy not attached | Check `<IOT_ENDPOINT>`, the certificate status and the policy on the certificate |
