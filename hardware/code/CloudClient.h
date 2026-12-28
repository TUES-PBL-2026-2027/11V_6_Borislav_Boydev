#pragma once

#include <stdint.h>
#include <vector>
#include "Types.h"

class CloudClient {
 public:
  virtual ~CloudClient() = default;
  virtual bool publishReading(const ClimateReading& r) = 0;
  virtual CloudUpdate syncShadow() = 0;
  virtual bool publishWatering(const WateringEvent& e) = 0;
  virtual CloudUpdate takeDelta() = 0;
  virtual bool reportState(const std::vector<Schedule>& schedules, uint64_t skipToken,
                           const std::vector<SkippedRun>& skippedRuns) = 0;
  virtual void disconnect() = 0;
};
