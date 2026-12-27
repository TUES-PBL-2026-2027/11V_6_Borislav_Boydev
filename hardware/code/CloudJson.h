#pragma once

#include <ArduinoJson.h>
#include <math.h>
#include <stdint.h>
#include <stdio.h>
#include <string>
#include <time.h>
#include <vector>
#include "Types.h"

class CloudJson {
 public:
  static constexpr time_t UNKNOWN_TIME = 0;

  static bool parseShadowDocument(const char* payload, size_t length, CloudUpdate& update) {
    JsonDocument doc;
    if (deserializeJson(doc, payload, length)) {
      return false;
    }
    update = readState(doc["state"]["desired"]);
    return true;
  }

  static bool parseDelta(const char* payload, size_t length, CloudUpdate& update) {
    JsonDocument doc;
    if (deserializeJson(doc, payload, length)) {
      return false;
    }
    update = readState(doc["state"]);
    return true;
  }

  static std::string reading(const ClimateReading& r, time_t measuredAt) {
    JsonDocument doc;
    doc["type"] = "reading";
    if (measuredAt != UNKNOWN_TIME) {
      doc["measured_at"] = isoUtc(measuredAt);
    }
    doc["temperature_c"] = round(r.temperatureC * 10.0) / 10.0;
    doc["humidity_pct"] = lround(r.humidityPct);
    return text(doc);
  }

  static std::string watering(const WateringEvent& e) {
    JsonDocument doc;
    doc["type"] = "watering";
    doc["schedule_id"] = e.scheduleId;
    doc["started_at"] = isoUtc(e.startedAt);
    doc["duration_min"] = static_cast<unsigned>(e.durationMin);
    doc["status"] = e.status == WateringStatus::Done ? "done" : "skipped";
    return text(doc);
  }

  static std::string reported(const std::vector<Schedule>& schedules, uint64_t skipToken) {
    JsonDocument doc;
    JsonObject reported = doc["state"]["reported"].to<JsonObject>();
    JsonArray list = reported["schedules"].to<JsonArray>();
    for (const Schedule& s : schedules) {
      JsonObject item = list.add<JsonObject>();
      item["id"] = s.id;
      item["start_time"] = startTime(s);
      item["interval_hours"] = s.intervalHours;
      item["duration_min"] = static_cast<unsigned>(s.durationMin);
    }
    if (skipToken != 0) {
      reported["skip_token"] = skipToken;
    }
    return text(doc);
  }

  static std::string isoUtc(time_t t) {
    tm utc;
    gmtime_r(&t, &utc);
    char out[sizeof("2026-01-01T00:00:00Z")];
    strftime(out, sizeof(out), "%Y-%m-%dT%H:%M:%SZ", &utc);
    return out;
  }

 private:
  static CloudUpdate readState(JsonVariantConst state) {
    CloudUpdate update{false, {}, false, 0};
    if (state["schedules"].is<JsonArrayConst>()) {
      update.hasSchedules = true;
      for (JsonObjectConst item : state["schedules"].as<JsonArrayConst>()) {
        Schedule s;
        if (readSchedule(item, s)) {
          update.schedules.push_back(s);
        }
      }
    }
    if (state["skip_token"].is<uint64_t>()) {
      update.hasSkipToken = true;
      update.skipToken = state["skip_token"].as<uint64_t>();
    }
    return update;
  }

  static bool readSchedule(JsonObjectConst item, Schedule& s) {
    if (!item["id"].is<uint32_t>() || !item["interval_hours"].is<uint16_t>() || !item["duration_min"].is<uint8_t>()) {
      return false;
    }
    uint8_t hour = 0;
    uint8_t minute = 0;
    if (!parseStartTime(item["start_time"] | "", hour, minute)) {
      return false;
    }
    s = Schedule{item["id"].as<uint32_t>(), hour, minute, item["interval_hours"].as<uint16_t>(),
                 item["duration_min"].as<uint8_t>(), 0};
    return true;
  }

  static bool parseStartTime(const char* value, uint8_t& hour, uint8_t& minute) {
    unsigned h = 0;
    unsigned m = 0;
    char extra = 0;
    if (sscanf(value, "%2u:%2u%c", &h, &m, &extra) != 2 || h > 23 || m > 59) {
      return false;
    }
    hour = static_cast<uint8_t>(h);
    minute = static_cast<uint8_t>(m);
    return true;
  }

  static std::string startTime(const Schedule& s) {
    char out[sizeof("000:000")];
    snprintf(out, sizeof(out), "%02u:%02u", static_cast<unsigned>(s.startHour), static_cast<unsigned>(s.startMinute));
    return out;
  }

  static std::string text(const JsonDocument& doc) {
    std::string out;
    serializeJson(doc, out);
    return out;
  }
};
