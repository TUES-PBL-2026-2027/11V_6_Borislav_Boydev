#pragma once

#include <stdint.h>
#include <time.h>
#include <vector>

struct Schedule {
  uint32_t id;
  uint8_t startHour;
  uint8_t startMinute;
  uint16_t intervalHours;
  uint8_t durationMin;
  time_t anchor;
};

struct ClimateReading {
  float temperatureC;
  float humidityPct;
  bool valid;
};

enum class WateringStatus { Done, Skipped };

struct WateringEvent {
  uint32_t scheduleId;
  time_t startedAt;
  uint8_t durationMin;
  WateringStatus status;
};

struct SkippedRun {
  uint32_t scheduleId;
  time_t runAt;
};

struct CloudUpdate {
  bool hasSchedules = false;
  std::vector<Schedule> schedules;
  bool hasSkipToken = false;
  uint64_t skipToken = 0;
  bool hasSkippedRuns = false;
  std::vector<SkippedRun> skippedRuns;
};
