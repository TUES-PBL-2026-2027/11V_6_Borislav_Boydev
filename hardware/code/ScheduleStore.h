#pragma once

#include <Preferences.h>
#include <algorithm>
#include <time.h>
#include <vector>
#include "Config.h"
#include "Types.h"

class ScheduleStore {
 public:
  explicit ScheduleStore(const char* storageNamespace) : namespace_(storageNamespace) {}

  void begin() {
    prefs_.begin(namespace_, false);
    load(KEY_SCHEDULES, schedules_);
    load(KEY_SKIPPED_RUNS, skippedRuns_);
  }

  const std::vector<Schedule>& schedules() const { return schedules_; }

  void saveSchedules(const std::vector<Schedule>& list) {
    schedules_.assign(list.begin(), list.begin() + min<size_t>(list.size(), config::MAX_SCHEDULES));
    store(KEY_SCHEDULES, schedules_);
  }

  const std::vector<SkippedRun>& skippedRuns() const { return skippedRuns_; }

  void saveSkippedRuns(std::vector<SkippedRun> list, time_t now) {
    time_t oldestKept = now - static_cast<time_t>(config::WATERING_WINDOW_S);
    list.erase(std::remove_if(list.begin(), list.end(),
                              [oldestKept](const SkippedRun& run) { return run.runAt < oldestKept; }),
               list.end());
    std::sort(list.begin(), list.end(), [](const SkippedRun& a, const SkippedRun& b) { return a.runAt < b.runAt; });
    if (list.size() > config::MAX_SKIPPED_RUNS) {
      list.resize(config::MAX_SKIPPED_RUNS);
    }
    skippedRuns_ = std::move(list);
    store(KEY_SKIPPED_RUNS, skippedRuns_);
  }

  uint64_t latestSkipToken() { return prefs_.getULong64(KEY_LATEST_SKIP, 0); }

  void saveLatestSkipToken(uint64_t token) { prefs_.putULong64(KEY_LATEST_SKIP, token); }

  uint64_t usedSkipToken() { return prefs_.getULong64(KEY_USED_SKIP, 0); }

  void saveUsedSkipToken(uint64_t token) { prefs_.putULong64(KEY_USED_SKIP, token); }

 private:
  static constexpr const char* KEY_SCHEDULES = "schedules";
  static constexpr const char* KEY_SKIPPED_RUNS = "skipped_runs";
  static constexpr const char* KEY_LATEST_SKIP = "skip_latest";
  static constexpr const char* KEY_USED_SKIP = "skip_used";

  template <typename T>
  void load(const char* key, std::vector<T>& out) {
    out.clear();
    if (prefs_.isKey(key)) {
      out.resize(prefs_.getBytesLength(key) / sizeof(T));
      prefs_.getBytes(key, out.data(), out.size() * sizeof(T));
    }
  }

  template <typename T>
  void store(const char* key, const std::vector<T>& list) {
    if (list.empty()) {
      prefs_.remove(key);
    } else {
      prefs_.putBytes(key, list.data(), list.size() * sizeof(T));
    }
  }

  const char* namespace_;
  Preferences prefs_;
  std::vector<Schedule> schedules_;
  std::vector<SkippedRun> skippedRuns_;
};
