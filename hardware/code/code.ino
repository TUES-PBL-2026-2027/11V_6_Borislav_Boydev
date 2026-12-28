#include "Config.h"
#include "secrets.h"
#include "AwsCloudClient.h"
#include "BootButton.h"
#include "Clock.h"
#include "Device.h"
#include "DhtClimateSensor.h"
#include "PumpController.h"
#include "ScheduleStore.h"
#include "SleepManager.h"
#include "WateringPlanner.h"
#include "WifiProvisioner.h"

PumpController pump(config::PUMP_PIN);
BootButton bootButton(config::BOOT_BUTTON_PIN, config::BOOT_HOLD_MS);
Clock deviceClock(config::TIME_ZONE, config::NTP_SERVER);
ScheduleStore scheduleStore(config::STORAGE_NAMESPACE);
WateringPlanner planner;
WifiProvisioner wifi(config::SETUP_AP_NAME, SECRET_SETUP_AP_PASSWORD);
SleepManager sleepManager(pump, bootButton.wakePin());
DhtClimateSensor sensor(config::DHT_PIN);
AwsCloudClient cloud(config::DEVICE_ID, SECRET_AWS_IOT_ENDPOINT, SECRET_AWS_ROOT_CA, SECRET_DEVICE_CERT,
                     SECRET_DEVICE_PRIVATE_KEY, deviceClock);
Device device(pump, bootButton, deviceClock, scheduleStore, planner, wifi, sleepManager, sensor, cloud);

void setup() {
  pump.begin();
#if SIPY_DEBUG
  Serial.begin(config::SERIAL_BAUD);
#endif
  LOG("Sipy %s booting\n", config::DEVICE_ID);
  device.run();
}

void loop() {}
