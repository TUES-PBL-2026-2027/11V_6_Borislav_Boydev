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

static void buildsReadingWithTime() {
  CHECK(CloudJson::reading({4.2f, 61.0f, true}, 1798095600) ==
        R"({"type":"reading","measured_at":"2026-12-24T07:00:00Z","temperature_c":4.2,"humidity_pct":61})");
}

static void buildsReadingWithoutTime() {
  CHECK(CloudJson::reading({18.44f, 60.6f, true}, CloudJson::UNKNOWN_TIME) ==
        R"({"type":"reading","temperature_c":18.4,"humidity_pct":61})");
}

static void buildsWateringEvents() {
  CHECK(CloudJson::watering({1, 1798095600, 5, WateringStatus::Done}) ==
        R"({"type":"watering","schedule_id":1,"started_at":"2026-12-24T07:00:00Z","duration_min":5,"status":"done"})");
  CHECK(CloudJson::watering({2, 1798095600, 10, WateringStatus::Skipped}) ==
        R"({"type":"watering","schedule_id":2,"started_at":"2026-12-24T07:00:00Z","duration_min":10,)"
        R"("status":"skipped"})");
}

static void buildsReportedState() {
  std::vector<Schedule> schedules = {{1, 7, 0, 24, 5, 0}, {2, 19, 30, 48, 10, 1798095600}};
  CHECK(CloudJson::reported(schedules, 1766400000000ULL) ==
        R"({"state":{"reported":{"schedules":[{"id":1,"start_time":"07:00","interval_hours":24,"duration_min":5},)"
        R"({"id":2,"start_time":"19:30","interval_hours":48,"duration_min":10}],"skip_token":1766400000000}}})");
  CHECK(CloudJson::reported({}, 0) == R"({"state":{"reported":{"schedules":[]}}})");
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
  buildsReadingWithTime();
  buildsReadingWithoutTime();
  buildsWateringEvents();
  buildsReportedState();
  printf("%d checks, %d failed\n", checks, failures);
  return failures == 0 ? 0 : 1;
}
