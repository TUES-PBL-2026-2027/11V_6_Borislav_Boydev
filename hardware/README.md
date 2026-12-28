# Sipy firmware (ESP32)

Arduino sketch for the Sipy watering sphere. On every wake it reads the climate sensor, syncs with AWS IoT Core
(readings out, schedules in), runs the pump if a schedule is due and goes back to deep sleep. Watering keeps working
on the schedules stored in NVS when Wi-Fi or the cloud is down.

## Build and flash

1. Arduino IDE 2 with the **esp32 by Espressif** board package (3.x), board **ESP32 Dev Module**.
2. Libraries (Library Manager): **WiFiManager** (tzapu), **PubSubClient** (Nick O'Leary), **ArduinoJson** 7
   (Benoit Blanchon), **DHT sensor library** (Adafruit) and its dependency **Adafruit Unified Sensor**.
3. **Tools → Partition Scheme → Huge APP (3MB No OTA/1MB SPIFFS).** With the TLS and MQTT stack the sketch fills about
   92 % of the default 1.25 MB app partition; Huge APP gives it 3 MB (about 38 % used).
4. Copy `code/secrets.example.h` to `code/secrets.h` and fill in the setup-AP password, the IoT endpoint, Amazon Root
   CA 1, the device certificate and the private key. `secrets.h` is git-ignored: never commit, print or log it.
5. Open `code/code.ino`, upload, Serial Monitor at 115200 baud.

Command line:

```
arduino-cli compile --fqbn esp32:esp32:esp32:PartitionScheme=huge_app hardware/code
```

## Wiring

> ⚠️ **The hardware is still experimental.** The parts, the wiring and the schematic are a working prototype, not the final product. They may still change, and the full test with all the hardware together hasn't been done yet.

Schematic: [`schematic/sipy-schematic.pdf`](schematic/sipy-schematic.pdf) (KiCad project in [`schematic/`](schematic/)); wiring table and safety notes in [docs/device-setup.md](../docs/device-setup.md#2-wiring).

## Climate sensor

DHT11 module: DATA on GPIO 4 (`config::DHT_PIN`), VCC on 3V3, GND. The module has its own pull-up resistor.

- The DHT11 gives no valid data in its first moments after power-up, so the first read waits until 2 s after boot,
  then retries once 1.5 s later if the reading fails.
- The log shows `DHT11: 4.2 C, 61 %` or `DHT11 reading failed`.
- An invalid reading is not published, and the freeze skip is not applied on a missing value: the device waters
  normally.
- DHT11 range 0–50 °C; DHT22/SHT31 planned for better freeze detection.

## AWS IoT connection

- MQTT over TLS on port 8883, client ID and thing name `SIPY-47AC`, certificates from `secrets.h`.
- Connects only after the NTP sync (TLS needs the right time). Connect timeout about 10 s; if it fails, the wake
  continues offline with "no update" and does not retry until the next wake.
- PubSubClient buffer 2048 bytes (shadow documents are larger than the default 256).
- Disconnects cleanly before deep sleep.

### Topics

| Direction | Topic | Payload |
|---|---|---|
| publish | `sipy/SIPY-47AC/telemetry` | `{"type":"reading","measured_at":"2026-12-24T07:00:00Z","temperature_c":4.2,"humidity_pct":61}` (`measured_at` left out if the time is unknown) |
| publish | `sipy/SIPY-47AC/telemetry` | `{"type":"watering","schedule_id":1,"started_at":"2026-12-24T07:00:00Z","duration_min":5,"status":"done"}` (`done` or `skipped`) |
| publish | `$aws/things/SIPY-47AC/shadow/get` | empty |
| subscribe | `$aws/things/SIPY-47AC/shadow/get/accepted` | full shadow document |
| subscribe | `$aws/things/SIPY-47AC/shadow/get/rejected` | error |
| subscribe | `$aws/things/SIPY-47AC/shadow/update/delta` | changed desired keys |
| publish | `$aws/things/SIPY-47AC/shadow/update` | `{"state":{"reported":{"schedules":[...],"skipped_runs":[...],"skip_token":...}}}` |

### Shadow flow

1. Wake → Wi-Fi → NTP → connect → publish the reading.
2. Publish an empty message to `shadow/get` and wait up to 5 s for `get/accepted` (or `get/rejected`).
3. Read `state.desired`: `{"schedules":[{"id":1,"start_time":"07:00","interval_hours":24,"duration_min":5}],
   "skip_token":1766400000000,"skipped_runs":[{"schedule_id":1,"run_at":"2026-12-29T05:00:00Z"}]}`. Any key may be
   missing. `schedules` replaces the whole list; a `skip_token` newer than the stored one skips the next single
   watering; `skipped_runs` replaces the list of single runs to skip (UTC, malformed entries are ignored).
4. Each change becomes a command (`ReplaceSchedulesCommand`, `SkipNextWateringCommand`, `SkipRunsCommand`) applied
   to `ScheduleStore` (NVS). Then the device reports what it stored on `shadow/update`, which clears the delta.
5. Water if a schedule is due and publish the watering event. A due run is skipped, in this order, when:
   - it matches a `skipped_runs` entry (same schedule, run time within ±2 min); the entry is then removed;
   - a new `skip_token` is waiting (it is used up);
   - the reading is valid and at or below 1 °C.
6. Before sleeping, any `update/delta` that arrived while awake is applied and reported the same way, then the client
   disconnects.

## Code structure

| File | Role |
|---|---|
| `code.ino` | Composition root: creates every object and injects the dependencies |
| `Device.h` | State pattern: Provisioning → Syncing → Watering → Sleeping |
| `CloudClient.h` | Cloud interface (Strategy) |
| `AwsCloudClient.h` | MQTT/TLS implementation of `CloudClient` and the shadow topic handlers |
| `TopicDispatcher.h` | Observer: handlers register for topics, the MQTT callback routes messages to them |
| `ShadowCommands.h` | Command: one object per shadow change, applied to `ScheduleStore` |
| `CloudJson.h` | Pure JSON parsing and building (no networking, no Arduino) |
| `ClimateSensor.h` | Sensor interface |
| `DhtClimateSensor.h` | DHT11 implementation of `ClimateSensor` (Adafruit library) |
| `WateringPlanner.h` | Schedule maths: next watering, anchors for 48/72/168 h intervals |
| `ScheduleStore.h` | Schedules, skipped runs (at most 20, past ones dropped on save) and skip tokens in NVS |
| `PumpController.h`, `BootButton.h`, `Clock.h`, `SleepManager.h`, `WifiProvisioner.h` | Hardware and system helpers |

## Tests

Host tests for `CloudJson`: parse desired with both keys, one key, an empty list; parse `skipped_runs` (valid,
empty, malformed, in a delta) and UTC times; build reading, watering and reported payloads (with `skipped_runs`). They need only g++ and the installed ArduinoJson library. From `hardware/code/test`:

```
g++ -std=c++17 -D_POSIX_C_SOURCE=200809L -I"$HOME/Documents/Arduino/libraries/ArduinoJson/src" CloudJsonTest.cpp -o cloud_json_test && ./cloud_json_test
```

It prints `N checks, 0 failed` and exits with 0. The Arduino build ignores the `test` folder.

## Testing on the device

1. Flash and open the Serial Monitor. On wake you should see `MQTT connected` and `MQTT sent sipy/SIPY-47AC/telemetry`.
2. In the AWS IoT console (MQTT test client) subscribe to `sipy/SIPY-47AC/telemetry` and `$aws/things/SIPY-47AC/shadow/#`.
3. Create a schedule in the app: on the next wake the log shows `Saved N schedules` and a `shadow/update` with the
   reported list.
4. At the scheduled time the pump runs and a `watering` event with `done` (or `skipped` after "Skip next watering")
   is published.
5. Skip a single run in the app: on the next wake the log shows `Saved 1 skipped runs` and the reported state lists
   it. At that run the log shows `this run was skipped`, a `skipped` event is published and the pump stays off.
