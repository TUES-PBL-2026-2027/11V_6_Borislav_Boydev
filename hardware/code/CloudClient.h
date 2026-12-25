#pragma once

#include <Arduino.h>
#include <time.h>
#include <vector>
#include "Config.h"
#include "Types.h"

class CloudClient {
 public:
  virtual ~CloudClient() = default;
  virtual bool publishReading(const ClimateReading& r) = 0;
  virtual CloudUpdate syncShadow() = 0;
  virtual bool publishWatering(const WateringEvent& e) = 0;
};

class MockCloudClient : public CloudClient {
 public:
  explicit MockCloudClient(std::vector<Schedule> mockSchedules = {}) : mockSchedules_(std::move(mockSchedules)) {}

  bool publishReading(const ClimateReading& r) override {
    LOG("Mock cloud would publish to sipy/%s/telemetry: "
        "{\"type\":\"reading\",\"measured_at\":\"%s\",\"temperature_c\":%.1f,\"humidity_pct\":%.0f}\n",
        config::DEVICE_ID, isoUtc(time(nullptr)).c_str(), r.temperatureC, r.humidityPct);
    return true;
  }

  CloudUpdate syncShadow() override {
    CloudUpdate update{!mockSchedules_.empty(), mockSchedules_, false, 0};
    LOG("Mock cloud shadow sync: %s\n", update.hasSchedules ? "mock schedules" : "no update");
    return update;
  }

  bool publishWatering(const WateringEvent& e) override {
    LOG("Mock cloud would publish to sipy/%s/telemetry: "
        "{\"type\":\"watering\",\"schedule_id\":%lu,\"started_at\":\"%s\",\"duration_min\":%u,\"status\":\"%s\"}\n",
        config::DEVICE_ID, static_cast<unsigned long>(e.scheduleId), isoUtc(e.startedAt).c_str(), e.durationMin,
        e.status == WateringStatus::Done ? "done" : "skipped");
    return true;
  }

 private:
  static String isoUtc(time_t t) {
    tm utc;
    gmtime_r(&t, &utc);
    char text[sizeof("2026-01-01T00:00:00Z")];
    strftime(text, sizeof(text), "%Y-%m-%dT%H:%M:%SZ", &utc);
    return String(text);
  }

  std::vector<Schedule> mockSchedules_;
};
