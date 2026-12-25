#include "Config.h"
#include "secrets.h"
#include "BootButton.h"
#include "ClimateSensor.h"
#include "Clock.h"
#include "CloudClient.h"
#include "Device.h"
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
MockClimateSensor sensor;
#if SIPY_MOCK_SCHEDULES
MockCloudClient cloud({{1, 0, 0, 1, 1, 0}});
#else
MockCloudClient cloud;
#endif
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
