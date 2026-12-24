#pragma once

#include <Arduino.h>
#include <WiFi.h>
#include <esp_sleep.h>
#include "Config.h"
#include "PumpController.h"

class SleepManager {
 public:
  SleepManager(PumpController& pump, gpio_num_t wakeButton) : pump_(pump), wakeButton_(wakeButton) {}

  [[noreturn]] void sleepFor(uint32_t seconds) {
    pump_.holdOffDuringSleep();
    WiFi.disconnect(true);
    WiFi.mode(WIFI_OFF);
    uint32_t sleepS = max(seconds, config::MIN_SLEEP_S);
    LOG("Sleeping for %lu s\n", static_cast<unsigned long>(sleepS));
#if SIPY_DEBUG
    Serial.flush();
#endif
    esp_sleep_enable_timer_wakeup(static_cast<uint64_t>(sleepS) * 1000000ULL);
    esp_sleep_enable_ext0_wakeup(wakeButton_, 0);
    esp_deep_sleep_start();
  }

 private:
  PumpController& pump_;
  gpio_num_t wakeButton_;
};
