#pragma once

#include <Preferences.h>
#include <vector>
#include "Config.h"
#include "Types.h"

class ScheduleStore {
 public:
  explicit ScheduleStore(const char* storageNamespace) : namespace_(storageNamespace) {}

  void begin() {
    prefs_.begin(namespace_, false);
    schedules_.clear();
    if (prefs_.isKey(KEY_SCHEDULES)) {
      size_t count = prefs_.getBytesLength(KEY_SCHEDULES) / sizeof(Schedule);
      schedules_.resize(count);
      prefs_.getBytes(KEY_SCHEDULES, schedules_.data(), count * sizeof(Schedule));
    }
  }

  const std::vector<Schedule>& schedules() const { return schedules_; }

  void saveSchedules(const std::vector<Schedule>& list) {
    schedules_.assign(list.begin(), list.begin() + min<size_t>(list.size(), config::MAX_SCHEDULES));
    if (schedules_.empty()) {
      prefs_.remove(KEY_SCHEDULES);
    } else {
      prefs_.putBytes(KEY_SCHEDULES, schedules_.data(), schedules_.size() * sizeof(Schedule));
    }
  }

  uint64_t latestSkipToken() { return prefs_.getULong64(KEY_LATEST_SKIP, 0); }

  void saveLatestSkipToken(uint64_t token) { prefs_.putULong64(KEY_LATEST_SKIP, token); }

  uint64_t usedSkipToken() { return prefs_.getULong64(KEY_USED_SKIP, 0); }

  void saveUsedSkipToken(uint64_t token) { prefs_.putULong64(KEY_USED_SKIP, token); }

 private:
  static constexpr const char* KEY_SCHEDULES = "schedules";
  static constexpr const char* KEY_LATEST_SKIP = "skip_latest";
  static constexpr const char* KEY_USED_SKIP = "skip_used";

  const char* namespace_;
  Preferences prefs_;
  std::vector<Schedule> schedules_;
};
