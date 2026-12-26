#pragma once

#include <Arduino.h>
#include <esp_sntp.h>
#include <time.h>
#include "Config.h"

RTC_DATA_ATTR static bool clockSyncedSincePowerUp = false;

class Clock {
 public:
  Clock(const char* timeZone, const char* ntpServer) : timeZone_(timeZone), ntpServer_(ntpServer) {}

  void begin() {
    setenv("TZ", timeZone_, 1);
    tzset();
  }

  bool sync() {
    configTzTime(timeZone_, ntpServer_);
    uint32_t start = millis();
    while (sntp_get_sync_status() != SNTP_SYNC_STATUS_COMPLETED &&
           millis() - start < config::NTP_TIMEOUT_MS) {
      delay(100);
    }
    bool synced = sntp_get_sync_status() == SNTP_SYNC_STATUS_COMPLETED;
    if (synced) {
      clockSyncedSincePowerUp = true;
    }
    LOG("NTP sync %s\n", synced ? "ok" : "failed");
    return synced;
  }

  bool isSynced() const { return clockSyncedSincePowerUp && now() >= config::EARLIEST_VALID_TIME; }

  time_t now() const { return time(nullptr); }

 private:
  const char* timeZone_;
  const char* ntpServer_;
};
