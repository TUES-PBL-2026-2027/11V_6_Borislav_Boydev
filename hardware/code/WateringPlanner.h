#pragma once

#include <algorithm>
#include <limits>
#include <time.h>
#include <vector>
#include "Config.h"
#include "Types.h"

struct Occurrence {
  const Schedule* schedule;
  time_t at;
};

class WateringPlanner {
 public:
  static constexpr time_t NEVER = std::numeric_limits<time_t>::max();

  static bool isValid(const Schedule& s) {
    static const uint16_t ALLOWED_INTERVALS[] = {1, 2, 3, 4, 6, 8, 12, 24, 48, 72, 168};
    if (s.startHour > 23 || s.startMinute > 59) {
      return false;
    }
    if (s.durationMin < 1 || s.durationMin > config::MAX_DURATION_MIN) {
      return false;
    }
    for (uint16_t allowed : ALLOWED_INTERVALS) {
      if (allowed == s.intervalHours) {
        return true;
      }
    }
    return false;
  }

  std::vector<Schedule> prepare(std::vector<Schedule> incoming, const std::vector<Schedule>& previous,
                                time_t receivedAt) const {
    incoming.erase(std::remove_if(incoming.begin(), incoming.end(), [](const Schedule& s) { return !isValid(s); }),
                   incoming.end());
    for (Schedule& s : incoming) {
      s.anchor = dividesDay(s) ? 0 : anchorFor(s, previous, receivedAt);
    }
    return incoming;
  }

  time_t nextAfter(const Schedule& s, time_t after) const {
    return dividesDay(s) ? nextDailyAfter(s, after) : nextAnchoredAfter(s, after);
  }

  Occurrence nextAfter(const std::vector<Schedule>& list, time_t after) const {
    Occurrence earliest{nullptr, NEVER};
    for (const Schedule& s : list) {
      time_t at = nextAfter(s, after);
      if (at < earliest.at) {
        earliest = {&s, at};
      }
    }
    return earliest;
  }

  std::vector<Occurrence> dueAround(const std::vector<Schedule>& list, time_t now, uint32_t windowS) const {
    std::vector<Occurrence> due;
    for (const Schedule& s : list) {
      time_t at = nextAfter(s, now - static_cast<time_t>(windowS) - 1);
      if (at <= now + static_cast<time_t>(windowS)) {
        due.push_back({&s, at});
      }
    }
    std::sort(due.begin(), due.end(), [](const Occurrence& a, const Occurrence& b) {
      return a.at != b.at ? a.at < b.at : a.schedule->id < b.schedule->id;
    });
    return due;
  }

  static time_t nextSlotAfter(time_t now, uint32_t periodS) {
    return (now / periodS + 1) * periodS;
  }

 private:
  static constexpr int HOURS_PER_DAY = 24;
  static constexpr int MINUTES_PER_DAY = 24 * 60;
  static constexpr long SECONDS_PER_DAY = 24L * 60 * 60;

  static bool dividesDay(const Schedule& s) { return HOURS_PER_DAY % s.intervalHours == 0; }

  static time_t localTimeOn(time_t base, long dayOffset, int hour, int minute) {
    tm t;
    localtime_r(&base, &t);
    t.tm_mday += dayOffset;
    t.tm_hour = hour;
    t.tm_min = minute;
    t.tm_sec = 0;
    t.tm_isdst = -1;
    return mktime(&t);
  }

  static time_t anchorFor(const Schedule& s, const std::vector<Schedule>& previous, time_t receivedAt) {
    for (const Schedule& p : previous) {
      if (p.id == s.id && p.anchor != 0 && p.startHour == s.startHour && p.startMinute == s.startMinute &&
          p.intervalHours == s.intervalHours) {
        return p.anchor;
      }
    }
    time_t today = localTimeOn(receivedAt, 0, s.startHour, s.startMinute);
    return today >= receivedAt ? today : localTimeOn(receivedAt, 1, s.startHour, s.startMinute);
  }

  static time_t nextDailyAfter(const Schedule& s, time_t after) {
    int startMinutes = s.startHour * 60 + s.startMinute;
    int perDay = HOURS_PER_DAY / s.intervalHours;
    time_t best = NEVER;
    for (long day = 0; day <= 1; ++day) {
      for (int k = 0; k < perDay; ++k) {
        int minutes = (startMinutes + k * s.intervalHours * 60) % MINUTES_PER_DAY;
        time_t at = localTimeOn(after, day, minutes / 60, minutes % 60);
        if (at > after && at < best) {
          best = at;
        }
      }
    }
    return best;
  }

  static time_t nextAnchoredAfter(const Schedule& s, time_t after) {
    if (s.anchor == 0) {
      return NEVER;
    }
    if (s.anchor > after) {
      return s.anchor;
    }
    long stepDays = s.intervalHours / HOURS_PER_DAY;
    long estimate = static_cast<long>((after - s.anchor) / (stepDays * SECONDS_PER_DAY));
    for (long n = std::max(0L, estimate - 1); n <= estimate + 2; ++n) {
      time_t at = localTimeOn(s.anchor, n * stepDays, s.startHour, s.startMinute);
      if (at > after) {
        return at;
      }
    }
    return NEVER;
  }
};
