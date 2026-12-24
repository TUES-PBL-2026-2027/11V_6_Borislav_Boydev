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

struct CloudUpdate {
  bool hasSchedules;
  std::vector<Schedule> schedules;
  bool hasSkipToken;
  uint64_t skipToken;
};
