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

  static std::string reported(const std::vector<Schedule>& schedules, uint64_t skipToken,
                              const std::vector<SkippedRun>& skippedRuns) {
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
    JsonArray runs = reported["skipped_runs"].to<JsonArray>();
    for (const SkippedRun& run : skippedRuns) {
      JsonObject item = runs.add<JsonObject>();
      item["schedule_id"] = run.scheduleId;
      item["run_at"] = isoUtc(run.runAt);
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

  static bool parseIsoUtc(const char* value, time_t& out) {
    int year = 0;
    unsigned month = 0;
    unsigned day = 0;
    unsigned hour = 0;
    unsigned minute = 0;
    unsigned second = 0;
    if (sscanf(value, "%4d-%2u-%2uT%2u:%2u:%2u", &year, &month, &day, &hour, &minute, &second) != 6 ||
        month < 1 || month > MONTHS_PER_YEAR || day < 1 || day > MAX_DAYS_PER_MONTH) {
      return false;
    }
    time_t at = daysFromCivil(year, month, day) * SECONDS_PER_DAY + hour * SECONDS_PER_HOUR +
                minute * SECONDS_PER_MINUTE + second;
    if (isoUtc(at) != value) {
      return false;
    }
    out = at;
    return true;
  }

 private:
  static constexpr unsigned MONTHS_PER_YEAR = 12;
  static constexpr unsigned MAX_DAYS_PER_MONTH = 31;
  static constexpr time_t SECONDS_PER_MINUTE = 60;
  static constexpr time_t SECONDS_PER_HOUR = 60 * SECONDS_PER_MINUTE;
  static constexpr time_t SECONDS_PER_DAY = 24 * SECONDS_PER_HOUR;
  static constexpr int YEARS_PER_ERA = 400;
  static constexpr int DAYS_PER_ERA = 146097;
  static constexpr unsigned DAYS_PER_COMMON_YEAR = 365;
  static constexpr unsigned YEARS_PER_LEAP_CYCLE = 4;
  static constexpr unsigned YEARS_PER_CENTURY = 100;
  static constexpr int DAYS_FROM_YEAR_ZERO_MARCH_TO_EPOCH = 719468;

  static time_t daysFromCivil(int year, unsigned month, unsigned day) {
    year -= month <= 2 ? 1 : 0;
    int era = (year >= 0 ? year : year - (YEARS_PER_ERA - 1)) / YEARS_PER_ERA;
    unsigned yearOfEra = static_cast<unsigned>(year - era * YEARS_PER_ERA);
    unsigned dayOfYear = (153 * (month > 2 ? month - 3 : month + 9) + 2) / 5 + day - 1;
    unsigned dayOfEra = yearOfEra * DAYS_PER_COMMON_YEAR + yearOfEra / YEARS_PER_LEAP_CYCLE -
                        yearOfEra / YEARS_PER_CENTURY + dayOfYear;
    return static_cast<time_t>(era) * DAYS_PER_ERA + static_cast<time_t>(dayOfEra) -
           DAYS_FROM_YEAR_ZERO_MARCH_TO_EPOCH;
  }

  static CloudUpdate readState(JsonVariantConst state) {
    CloudUpdate update;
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
    if (state["skipped_runs"].is<JsonArrayConst>()) {
      update.hasSkippedRuns = true;
      for (JsonVariantConst item : state["skipped_runs"].as<JsonArrayConst>()) {
        SkippedRun run;
        if (readSkippedRun(item, run)) {
          update.skippedRuns.push_back(run);
        }
      }
    }
    return update;
  }

  static bool readSkippedRun(JsonVariantConst item, SkippedRun& run) {
    time_t runAt = 0;
    if (!item["schedule_id"].is<uint32_t>() || !parseIsoUtc(item["run_at"] | "", runAt)) {
      return false;
    }
    run = SkippedRun{item["schedule_id"].as<uint32_t>(), runAt};
    return true;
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
