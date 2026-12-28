#pragma once

#include <Arduino.h>
#include <DHT.h>
#include <math.h>
#include "ClimateSensor.h"
#include "Config.h"
#include "Types.h"

class DhtClimateSensor : public ClimateSensor {
 public:
  explicit DhtClimateSensor(uint8_t pin) : dht_(pin, DHT11) {}

  ClimateReading read() override {
    dht_.begin();
    waitUntilWarm();
    ClimateReading reading = attempt();
    if (!reading.valid) {
      delay(RETRY_DELAY_MS);
      reading = attempt();
    }
    if (reading.valid) {
      LOG("DHT11: %.1f C, %.0f %%\n", reading.temperatureC, reading.humidityPct);
    } else {
      LOG("DHT11 reading failed\n");
    }
    return reading;
  }

 private:
  static constexpr uint32_t WARM_UP_MS = 2000;
  static constexpr uint32_t RETRY_DELAY_MS = 1500;

  static void waitUntilWarm() {
    uint32_t sinceBoot = millis();
    if (sinceBoot < WARM_UP_MS) {
      delay(WARM_UP_MS - sinceBoot);
    }
  }

  ClimateReading attempt() {
    float temperature = dht_.readTemperature(false, true);
    float humidity = dht_.readHumidity();
    return {temperature, humidity, !isnan(temperature) && !isnan(humidity)};
  }

  DHT dht_;
};
