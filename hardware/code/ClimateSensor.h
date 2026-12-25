#pragma once

#include <Arduino.h>
#include "Config.h"
#include "Types.h"

class ClimateSensor {
 public:
  virtual ~ClimateSensor() = default;
  virtual ClimateReading read() = 0;
};

class MockClimateSensor : public ClimateSensor {
 public:
  ClimateReading read() override {
#if SIPY_MOCK_TEMPERATURE
    ClimateReading reading{SIPY_MOCK_TEMPERATURE_C, MOCK_HUMIDITY_PCT, true};
#else
    ClimateReading reading{MOCK_TEMPERATURE_C, MOCK_HUMIDITY_PCT, true};
#endif
    LOG("Mock sensor: %.1f C, %.0f %%\n", reading.temperatureC, reading.humidityPct);
    return reading;
  }

 private:
  static constexpr float MOCK_TEMPERATURE_C = 18.4f;
  static constexpr float MOCK_HUMIDITY_PCT = 61.0f;
};
