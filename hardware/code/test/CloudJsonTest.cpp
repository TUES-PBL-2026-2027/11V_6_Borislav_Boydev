#include <stdio.h>
#include <string.h>
#include <string>
#include "../CloudJson.h"

static int failures = 0;
static int checks = 0;

#define CHECK(condition)                                         \
  do {                                                           \
    ++checks;                                                    \
    if (!(condition)) {                                          \
      ++failures;                                                \
      printf("FAIL %s:%d: %s\n", __FILE__, __LINE__, #condition); \
    }                                                            \
  } while (0)

static constexpr time_t DEC_24_0700_UTC = 1798095600;
static constexpr time_t DEC_29_0500_UTC = 1798520400;
static constexpr time_t DEC_29_1700_UTC = 1798563600;

static bool parseDocument(const std::string& json, CloudUpdate& update) {
  return CloudJson::parseShadowDocument(json.c_str(), json.size(), update);
}

static void parsesDesiredWithBothKeys() {
  CloudUpdate update;
  CHECK(parseDocument(R"({"state":{"desired":{"schedules":[{"id":1,"start_time":"07:00","interval_hours":24,)"
                      R"("duration_min":5},{"id":2,"start_time":"19:30","interval_hours":48,"duration_min":10}],)"
                      R"("skip_token":1766400000000},"reported":{}},"version":3})",
                      update));
  CHECK(update.hasSchedules);
  CHECK(update.schedules.size() == 2);
  CHECK(update.schedules[0].id == 1);
  CHECK(update.schedules[0].startHour == 7);
  CHECK(update.schedules[0].startMinute == 0);
  CHECK(update.schedules[0].intervalHours == 24);
  CHECK(update.schedules[0].durationMin == 5);
  CHECK(update.schedules[0].anchor == 0);
  CHECK(update.schedules[1].id == 2);
  CHECK(update.schedules[1].startHour == 19);
  CHECK(update.schedules[1].startMinute == 30);
  CHECK(update.schedules[1].intervalHours == 48);
  CHECK(update.schedules[1].durationMin == 10);
  CHECK(update.hasSkipToken);
  CHECK(update.skipToken == 1766400000000ULL);
  CHECK(!update.hasSkippedRuns);
}

static void parsesDesiredWithOnlySchedules() {
  CloudUpdate update;
  CHECK(parseDocument(
      R"({"state":{"desired":{"schedules":[{"id":4,"start_time":"06:15","interval_hours":6,"duration_min":2}]}}})",
      update));
  CHECK(update.hasSchedules);
  CHECK(update.schedules.size() == 1);
  CHECK(!update.hasSkipToken);
}

static void parsesDesiredWithOnlySkipToken() {
  CloudUpdate update;
  CHECK(parseDocument(R"({"state":{"desired":{"skip_token":1766400000123}}})", update));
  CHECK(!update.hasSchedules);
  CHECK(update.hasSkipToken);
  CHECK(update.skipToken == 1766400000123ULL);
}

static void parsesDesiredWithEmptyList() {
  CloudUpdate update;
  CHECK(parseDocument(R"({"state":{"desired":{"schedules":[]}}})", update));
  CHECK(update.hasSchedules);
  CHECK(update.schedules.empty());
  CHECK(!update.hasSkipToken);
}

static void treatsMissingDesiredAsNoUpdate() {
  CloudUpdate update;
  CHECK(parseDocument(R"({"state":{"reported":{"schedules":[]}},"version":1})", update));
  CHECK(!update.hasSchedules);
  CHECK(!update.hasSkipToken);
}

static void dropsSchedulesThatDoNotFit() {
  CloudUpdate update;
  CHECK(parseDocument(R"({"state":{"desired":{"schedules":[)"
                      R"({"id":1,"start_time":"25:00","interval_hours":24,"duration_min":5},)"
                      R"({"id":2,"start_time":"07:00","interval_hours":24,"duration_min":300},)"
                      R"({"id":3,"interval_hours":24,"duration_min":5},)"
                      R"({"id":4,"start_time":"08:05","interval_hours":12,"duration_min":1}]}}})",
                      update));
  CHECK(update.hasSchedules);
  CHECK(update.schedules.size() == 1);
  CHECK(update.schedules[0].id == 4);
}

static void rejectsMalformedJson() {
  CloudUpdate update;
  CHECK(!parseDocument("{\"state\":", update));
}

static void parsesDelta() {
  std::string json = R"({"version":7,"timestamp":1766400000,"state":{"skip_token":1766400000999},"metadata":{}})";
  CloudUpdate update;
  CHECK(CloudJson::parseDelta(json.c_str(), json.size(), update));
  CHECK(!update.hasSchedules);
  CHECK(update.hasSkipToken);
  CHECK(update.skipToken == 1766400000999ULL);
}

static void parsesSkippedRuns() {
  CloudUpdate update;
  CHECK(parseDocument(R"({"state":{"desired":{"skipped_runs":[{"schedule_id":1,"run_at":"2026-12-29T05:00:00Z"},)"
                      R"({"schedule_id":2,"run_at":"2026-12-29T17:00:00Z"}]}}})",
                      update));
  CHECK(!update.hasSchedules);
  CHECK(!update.hasSkipToken);
  CHECK(update.hasSkippedRuns);
  CHECK(update.skippedRuns.size() == 2);
  CHECK(update.skippedRuns[0].scheduleId == 1);
  CHECK(update.skippedRuns[0].runAt == DEC_29_0500_UTC);
  CHECK(update.skippedRuns[1].scheduleId == 2);
  CHECK(update.skippedRuns[1].runAt == DEC_29_1700_UTC);
}

static void parsesEmptySkippedRuns() {
  CloudUpdate update;
  CHECK(parseDocument(R"({"state":{"desired":{"skipped_runs":[]}}})", update));
  CHECK(update.hasSkippedRuns);
  CHECK(update.skippedRuns.empty());
}

static void dropsMalformedSkippedRuns() {
  CloudUpdate update;
  CHECK(parseDocument(R"({"state":{"desired":{"skipped_runs":[)"
                      R"({"run_at":"2026-12-29T05:00:00Z"},)"
                      R"({"schedule_id":"1","run_at":"2026-12-29T05:00:00Z"},)"
                      R"({"schedule_id":1},)"
                      R"({"schedule_id":1,"run_at":1798520400},)"
                      R"({"schedule_id":1,"run_at":"2026-12-29 05:00:00"},)"
                      R"({"schedule_id":1,"run_at":"2026-12-29T05:00:00"},)"
                      R"({"schedule_id":1,"run_at":"2026-02-30T05:00:00Z"},)"
                      R"({"schedule_id":1,"run_at":"2026-12-29T25:00:00Z"},)"
                      R"("2026-12-29T05:00:00Z",)"
                      R"({"schedule_id":3,"run_at":"2026-12-29T05:00:00Z"}]}}})",
                      update));
  CHECK(update.hasSkippedRuns);
  CHECK(update.skippedRuns.size() == 1);
  CHECK(update.skippedRuns[0].scheduleId == 3);
}

static void parsesSkippedRunsInDelta() {
  std::string json = R"({"version":8,"state":{"skipped_runs":[{"schedule_id":1,"run_at":"2026-12-29T05:00:00Z"}]}})";
  CloudUpdate update;
  CHECK(CloudJson::parseDelta(json.c_str(), json.size(), update));
  CHECK(update.hasSkippedRuns);
  CHECK(update.skippedRuns.size() == 1);
  CHECK(update.skippedRuns[0].runAt == DEC_29_0500_UTC);
}

static void parsesUtcTimes() {
  time_t at = 0;
  CHECK(CloudJson::parseIsoUtc("1970-01-01T00:00:00Z", at) && at == 0);
  CHECK(CloudJson::parseIsoUtc("2026-12-24T07:00:00Z", at) && at == DEC_24_0700_UTC);
  CHECK(CloudJson::parseIsoUtc("2028-02-29T00:00:00Z", at));
  CHECK(!CloudJson::parseIsoUtc("2027-02-29T00:00:00Z", at));
  CHECK(!CloudJson::parseIsoUtc("", at));
}

static void buildsReadingWithTime() {
  CHECK(CloudJson::reading({4.2f, 61.0f, true}, DEC_24_0700_UTC) ==
        R"({"type":"reading","measured_at":"2026-12-24T07:00:00Z","temperature_c":4.2,"humidity_pct":61})");
}

static void buildsReadingWithoutTime() {
  CHECK(CloudJson::reading({18.44f, 60.6f, true}, CloudJson::UNKNOWN_TIME) ==
        R"({"type":"reading","temperature_c":18.4,"humidity_pct":61})");
}

static void buildsWateringEvents() {
  CHECK(CloudJson::watering({1, DEC_24_0700_UTC, 5, WateringStatus::Done}) ==
        R"({"type":"watering","schedule_id":1,"started_at":"2026-12-24T07:00:00Z","duration_min":5,"status":"done"})");
  CHECK(CloudJson::watering({2, DEC_24_0700_UTC, 10, WateringStatus::Skipped}) ==
        R"({"type":"watering","schedule_id":2,"started_at":"2026-12-24T07:00:00Z","duration_min":10,)"
        R"("status":"skipped"})");
}

static void buildsReportedState() {
  std::vector<Schedule> schedules = {{1, 7, 0, 24, 5, 0}, {2, 19, 30, 48, 10, DEC_24_0700_UTC}};
  std::vector<SkippedRun> skippedRuns = {{1, DEC_29_0500_UTC}, {2, DEC_29_1700_UTC}};
  CHECK(CloudJson::reported(schedules, 1766400000000ULL, skippedRuns) ==
        R"({"state":{"reported":{"schedules":[{"id":1,"start_time":"07:00","interval_hours":24,"duration_min":5},)"
        R"({"id":2,"start_time":"19:30","interval_hours":48,"duration_min":10}],)"
        R"("skipped_runs":[{"schedule_id":1,"run_at":"2026-12-29T05:00:00Z"},)"
        R"({"schedule_id":2,"run_at":"2026-12-29T17:00:00Z"}],"skip_token":1766400000000}}})");
  CHECK(CloudJson::reported({}, 0, {}) == R"({"state":{"reported":{"schedules":[],"skipped_runs":[]}}})");
}

int main() {
  parsesDesiredWithBothKeys();
  parsesDesiredWithOnlySchedules();
  parsesDesiredWithOnlySkipToken();
  parsesDesiredWithEmptyList();
  treatsMissingDesiredAsNoUpdate();
  dropsSchedulesThatDoNotFit();
  rejectsMalformedJson();
  parsesDelta();
  parsesSkippedRuns();
  parsesEmptySkippedRuns();
  dropsMalformedSkippedRuns();
  parsesSkippedRunsInDelta();
  parsesUtcTimes();
  buildsReadingWithTime();
  buildsReadingWithoutTime();
  buildsWateringEvents();
  buildsReportedState();
  printf("%d checks, %d failed\n", checks, failures);
  return failures == 0 ? 0 : 1;
}
