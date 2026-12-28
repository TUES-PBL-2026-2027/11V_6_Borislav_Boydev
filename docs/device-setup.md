# Device setup from zero

The device is a 3D-printed sphere with an ESP32, a 12 V pump switched by a relay module, and a DHT11 sensor, running from a 12 V battery. The firmware is in [`hardware/code/`](../hardware/code/). [hardware/README.md](../hardware/README.md) has the developer details: topics, shadow flow and code structure. This page covers building and setting up a device.

> ⚠️ **The hardware is still experimental.** The parts, the wiring and the schematic are a working prototype, not the final product. They may still change, and the full test with all the hardware together hasn't been done yet.

You need the AWS IoT part first ([aws-setup.md, step 3](aws-setup.md#3-iot-core-the-devices-mqtt-connection)): the thing, its certificate files and `<IOT_ENDPOINT>`.

## 1. Parts

The parts and their values come from the schematic (reference designators in brackets).

| Part | Value / notes |
|---|---|
| ESP32 DevKit V1 (U1) | DOIT ESP32 DevKit V1: the controller (Wi-Fi, TLS, deep sleep) |
| Relay module (K1) | 1 channel, 5 V coil, 10 A contacts, **switches on with HIGH** on IN |
| Pump (M1) | 12 V DC, 11 L/min, about 3 A |
| Flyback diode (D1) | 1N5822 (Schottky), across the pump |
| DHT11 module (U3) | Temperature and humidity; the module already has its pull-up on DATA. Range 0–50 °C. |
| Battery (BT1) | 12 V, 3S Li-ion **with BMS** (about 11.1 V nominal, 12.6 V full) |
| Fuse (F1) | 5 A, right after the battery + |
| Capacitor (C1) | 1000 µF / 25 V electrolytic on the 12 V rail |
| Buck converter (U2) | LM2596 module, 12 V → 5 V |
| Wires and the 3D-printed sphere | |

## 2. Wiring

The schematic: [PDF to read](../hardware/schematic/sipy-schematic.pdf), [KiCad project to edit](../hardware/schematic/SIPY.kicad_pro).

![Sipy device schematic](../hardware/schematic/sipy-schematic.svg)

Open the project with **KiCad 10.0 or newer**: the schematic file is format version `20260306`, written by KiCad 10.0. The ESP32 DevKit V1, the relay module and the buck module are custom symbols in [`sipy.kicad_sym`](../hardware/schematic/sipy.kicad_sym). They are registered as the project library `sipy` through [`sym-lib-table`](../hardware/schematic/sym-lib-table), so KiCad finds them without any setup. The battery (BT1), fuse (F1), capacitor (C1) and buck converter (U2) are separate parts in the schematic.

| Net | Connects |
|---|---|
| `PUMP_CTRL` | ESP32 **D25** (GPIO 25, `config::PUMP_PIN`) → relay **IN** |
| `DHT_DATA` | ESP32 **D4** (GPIO 4, `config::DHT_PIN`) → DHT11 **DATA** |
| `+3V3` | ESP32 **3V3** → DHT11 **VDD** |
| `+5V` | Buck **OUT+** → ESP32 **VIN** and relay **VCC** |
| `+12V` | Fuse output → buck **IN+**, relay **COM**, C1 + |
| battery + | Battery **+** → fuse F1 |
| pump + | Relay **NO** → pump **+** and D1 **cathode** |
| `GND` | Battery −, buck **IN−** and **OUT−**, ESP32 **GND** (both pins), relay **GND**, pump **−**, D1 **anode**, C1 −, DHT11 **GND** |

Not connected: the relay's **NC** contact, the DHT11's NC pin, and all other ESP32 pins. The BOOT button (GPIO 0, `config::BOOT_BUTTON_PIN`) is the one on the DevKit board; there is no external button.

The relay switches the **+12 V side** of the pump: COM is on +12 V, NO goes to the pump +, and the pump − goes to GND. When GPIO 25 is HIGH, the relay closes and the pump runs. The firmware drives it HIGH for the watering time and LOW otherwise.

```mermaid
flowchart LR
    bat["BT1 battery<br/>12 V 3S Li-ion + BMS"]
    fuse["F1 fuse 5 A"]
    cap["C1 1000 µF"]
    buck["U2 buck LM2596<br/>12 V → 5.0 V"]
    esp["U1 ESP32 DevKit V1"]
    relay["K1 relay module 5 V<br/>VCC / IN / COM / NO"]
    pump["M1 pump 12 V"]
    diode["D1 1N5822"]
    dht["U3 DHT11"]
    gnd(("GND<br/>(common)"))

    bat -- "+" --> fuse
    fuse -- "+12V" --> buck
    fuse -- "+12V" --> cap
    fuse -- "+12V → COM" --> relay
    buck -- "+5V → VIN" --> esp
    buck -- "+5V → VCC" --> relay
    esp -- "D25 → IN (PUMP_CTRL)" --> relay
    relay -- "NO → pump +" --> pump
    diode -. "cathode at pump +, anode at GND" .- pump
    esp -- "3V3 → VDD" --> dht
    dht -- "DATA → D4 (DHT_DATA)" --> esp
    pump -- "pump −" --> gnd
    bat -- "−" --> gnd
    buck --> gnd
    esp --> gnd
    relay --> gnd
    dht --> gnd
    cap --> gnd
```

### Safety notes

- **Fuse first.** F1 (5 A) sits right after the battery +. A short anywhere on the 12 V side then blows the fuse instead of the battery or the wires. The battery's BMS protects the cells themselves.
- **Flyback diode.** A pump is a motor, an inductive load. When the relay opens, the coil produces a voltage spike that makes the contacts arc. D1 (cathode to the pump +, anode to GND) gives that current a path.
- **Use NO, not NC.** On NO the pump is off unless the relay is switched on. On NC it would run whenever the ESP32 is off or asleep.
- **Use a relay module that switches on with HIGH.** The firmware sets GPIO 25 HIGH for "pump on" and LOW for "off", and holds it LOW during deep sleep (`PumpController::holdOffDuringSleep`). With an active-LOW module, the pump would run while the device sleeps.
- **C1 on the 12 V rail** smooths the dip when the pump (about 3 A) starts, so the buck converter, and with it the ESP32, doesn't brown out.
- **Common ground.** The battery, the buck converter, the relay module, the pump and the ESP32 must share GND.
- **Never put 12 V into VIN or 3V3.** The ESP32 board takes 5 V on VIN, and 3V3 is its own regulated output. **Never feed 3V3 and VIN at the same time.**
- **Set the buck converter to 5.0 V before connecting the ESP32.** Connect only the battery (through the fuse) to the converter, measure the output with a multimeter, turn the trim screw until it reads 5.0 V, and only then connect VIN and the relay's VCC.
- Keep water and wiring apart inside the sphere.

## 3. Arduino IDE

1. Install **Arduino IDE 2**.
2. **Boards Manager** → install **esp32 by Espressif Systems** (version 3.x; the firmware was built with 3.3.8).
3. **Library Manager** → install:

   | Library | Author | Used for |
   |---|---|---|
   | WiFiManager | tzapu | the Wi-Fi setup hotspot |
   | PubSubClient | Nick O'Leary | MQTT |
   | ArduinoJson (version 7) | Benoit Blanchon | shadow and telemetry JSON |
   | DHT sensor library | Adafruit | the DHT11 |
   | Adafruit Unified Sensor | Adafruit | needed by the DHT library |

4. **Tools → Board → esp32 → ESP32 Dev Module.** Choose the board from the "esp32" (Espressif) group, not "Arduino ESP32 Boards".
5. **Tools → Partition Scheme → Huge APP (3MB No OTA/1MB SPIFFS).**
   - *What it does:* the ESP32's 4 MB flash is split into partitions. The default gives the program 1.25 MB, plus a second app slot for over-the-air updates. With TLS, MQTT and Wi-Fi setup, Sipy doesn't fit in 1.25 MB, and the IDE stops with "Sketch too big". Huge APP gives the program one 3 MB slot.
   - *The cost:* there is no second slot, so **over-the-air (OTA) firmware updates are not possible**. Sipy doesn't use them; you flash it over USB.

## 4. `secrets.h`

1. Copy `hardware/code/secrets.example.h` to **`hardware/code/secrets.h`**. It is git-ignored: never commit it, print it or log it.
2. Fill in:

   | Define | Value |
   |---|---|
   | `SECRET_SETUP_AP_PASSWORD` | the password of the Wi-Fi setup hotspot (at least 8 characters) |
   | `SECRET_AWS_IOT_ENDPOINT` | `<IOT_ENDPOINT>`, *without* `https://` |
   | `SECRET_AWS_ROOT_CA` | the contents of Amazon Root CA 1 |
   | `SECRET_DEVICE_CERT` | the contents of the device certificate (`…-certificate.pem.crt`) |
   | `SECRET_DEVICE_PRIVATE_KEY` | the contents of the private key (`…-private.pem.key`) |

   Paste each PEM file between the `R"EOF(` and `)EOF"` lines, including the `-----BEGIN …-----` and `-----END …-----` lines.

3. **Another device?** The ID is set in [`hardware/code/Config.h`](../hardware/code/Config.h): `DEVICE_ID` (`SIPY-47AC`, must equal the IoT thing name) and `SETUP_AP_NAME` (`Sipy-47AC`). Change both for a second device.

## 5. Flash

1. Connect the ESP32 by USB and choose its port under **Tools → Port**.
2. Open `hardware/code/code.ino` → **Upload**.
3. **Tools → Serial Monitor** at **115200 baud**.

From the command line instead:

```
arduino-cli compile --fqbn esp32:esp32:esp32:PartitionScheme=huge_app hardware/code
```

## 6. First boot and Wi-Fi setup

With no saved Wi-Fi, the device opens a setup hotspot:

1. The log shows `Setup portal "Sipy-47AC" open for 300 s`.
2. On your phone, connect to the Wi-Fi network **`Sipy-47AC`** with the password `SECRET_SETUP_AP_PASSWORD`.
3. A page titled **Sipy** opens. If it doesn't, browse to `192.168.4.1`. Tap **Configure WiFi**, pick your network, enter its password and **Save**.
4. The log shows `Setup portal saved Wi-Fi`, and the device carries on with its first sync.

The portal stays open for at most 5 minutes. If a watering is due sooner, it closes earlier. If the watering is less than a minute away, the portal waits until after it (`Setup portal postponed, watering is due soon`).

**Setting up Wi-Fi again** (new router, new password): press and **hold BOOT for 5 seconds**. Pressing BOOT also wakes a sleeping device. The log shows `Wi-Fi credentials erased`, and the hotspot opens again. The device also opens the hotspot by itself after 3 wakes in a row without a Wi-Fi connection.

## 7. What a normal wake looks like in the log

```
Sipy SIPY-47AC booting
Wake cause 4, 1 schedules stored
DHT11: 4.2 C, 61 %
State: Syncing
Wi-Fi connected (failed wakes: 0)
NTP sync ok
MQTT connected
MQTT sent sipy/SIPY-47AC/telemetry {"type":"reading",...}
MQTT sent $aws/things/SIPY-47AC/shadow/get
Saved 1 schedules
MQTT sent $aws/things/SIPY-47AC/shadow/update {"state":{"reported":{...}}}
State: Watering
State: Sleeping
MQTT disconnected
Next watering: schedule 1 in 72000 s
Sleeping for 1780 s
```

- `Wake cause 4` is the timer, and `2` is the BOOT button. `0` means power-on or reset.
- When a schedule is due you also see `Pump on for 5 min`, `Pump off`, `Watering 1 done`, and a watering event on the telemetry topic.
- A skipped run shows `Watering 1 skipped:` followed by `this run was skipped`, `skip token`, or the temperature (≤ 1 °C).
- Without Wi-Fi you see `Wi-Fi not connected`, and the device waters from the schedules stored in flash.
- If the clock has never synced, you see `Clock never synced, no watering`, and it tries again in 10 minutes.

The device wakes at every half hour (:00 and :30) and 30 s before each watering, whichever comes first.

## 8. Testing without hardware

The AWS **MQTT test client** (IoT Core → Test) can play the device:

1. **Subscribe** to `sipy/SIPY-47AC/telemetry` and `$aws/things/SIPY-47AC/shadow/#`.
2. **Send a reading** as the device: publish to `sipy/SIPY-47AC/telemetry`:

   ```json
   {"type": "reading", "measured_at": "2026-12-24T07:00:00Z", "temperature_c": 4.2, "humidity_pct": 61}
   ```

   It appears in the app's Климат tab. With `"temperature_c": 0.6` after a warmer reading, the phone gets the freeze warning.
3. **Read what the device would get:** publish an empty message to `$aws/things/SIPY-47AC/shadow/get`, and look at the answer on `…/shadow/get/accepted` (`state.desired`). Create a schedule in the app first to see it there.
4. **Report like the device** (this clears the delta): publish to `$aws/things/SIPY-47AC/shadow/update`:

   ```json
   {"state": {"reported": {"schedules": [{"id": 1, "start_time": "07:00", "interval_hours": 24, "duration_min": 5}], "skipped_runs": [], "skip_token": 0}}}
   ```

5. **Send a watering event:**

   ```json
   {"type": "watering", "schedule_id": 1, "started_at": "2026-12-24T07:00:00Z", "duration_min": 5, "status": "done"}
   ```

The parsing and building of these messages in the firmware is also covered by the host tests; see [hardware/README.md → Tests](../hardware/README.md#tests).
