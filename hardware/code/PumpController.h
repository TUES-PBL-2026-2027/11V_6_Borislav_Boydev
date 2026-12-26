#pragma once

#include <Arduino.h>
#include <driver/gpio.h>
#include "Config.h"

class PumpController {
 public:
  explicit PumpController(uint8_t pin) : pin_(pin) {}

  ~PumpController() { off(); }

  void begin() {
    digitalWrite(pin_, LOW);
    pinMode(pin_, OUTPUT);
    gpio_hold_dis(static_cast<gpio_num_t>(pin_));
    off();
  }

  void off() { digitalWrite(pin_, LOW); }

  void runFor(uint8_t minutes) {
    uint32_t limited = min<uint32_t>(minutes, config::MAX_DURATION_MIN);
    uint32_t runMs = limited * 60UL * 1000UL;
    LOG("Pump on for %lu min\n", static_cast<unsigned long>(limited));
    uint32_t start = millis();
    digitalWrite(pin_, HIGH);
    while (millis() - start < runMs) {
      delay(100);
    }
    off();
    LOG("Pump off\n");
  }

  void holdOffDuringSleep() {
    off();
    gpio_hold_en(static_cast<gpio_num_t>(pin_));
    gpio_deep_sleep_hold_en();
  }

 private:
  uint8_t pin_;
};
