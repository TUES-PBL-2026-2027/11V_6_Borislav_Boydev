#pragma once

#include <Arduino.h>
#include <driver/rtc_io.h>

class BootButton {
 public:
  BootButton(uint8_t pin, uint32_t holdMs) : pin_(pin), holdMs_(holdMs) {}

  void begin() {
    rtc_gpio_deinit(static_cast<gpio_num_t>(pin_));
    pinMode(pin_, INPUT_PULLUP);
  }

  bool isPressed() const { return digitalRead(pin_) == LOW; }

  bool wasHeld() const {
    uint32_t start = millis();
    while (isPressed()) {
      if (millis() - start >= holdMs_) {
        return true;
      }
      delay(10);
    }
    return false;
  }

  gpio_num_t wakePin() const { return static_cast<gpio_num_t>(pin_); }

 private:
  uint8_t pin_;
  uint32_t holdMs_;
};
