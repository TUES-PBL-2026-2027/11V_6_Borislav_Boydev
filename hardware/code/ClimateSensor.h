#pragma once

#include "Types.h"

class ClimateSensor {
 public:
  virtual ~ClimateSensor() = default;
  virtual ClimateReading read() = 0;
};
