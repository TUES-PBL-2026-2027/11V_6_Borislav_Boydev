#pragma once

#include <Arduino.h>
#include <esp_sleep.h>
#include <algorithm>
#include "BootButton.h"
#include "ClimateSensor.h"
#include "Clock.h"
#include "CloudClient.h"
#include "Config.h"
#include "PumpController.h"
#include "ScheduleStore.h"
#include "ShadowCommands.h"
#include "SleepManager.h"
#include "Types.h"
#include "WateringPlanner.h"
#include "WifiProvisioner.h"

RTC_DATA_ATTR static time_t lastHandledAt = 0;
RTC_DATA_ATTR static uint32_t lastHandledId = 0;

class Device;

class DeviceState {
 public:
  virtual ~DeviceState() = default;
  virtual const char* name() const = 0;
  virtual DeviceState* run(Device& device) = 0;
};

class ProvisioningState : public DeviceState {
 public:
  const char* name() const override { return "Provisioning"; }
  DeviceState* run(Device& device) override;
};

class SyncingState : public DeviceState {
 public:
  const char* name() const override { return "Syncing"; }
  DeviceState* run(Device& device) override;
};

class WateringState : public DeviceState {
 public:
  const char* name() const override { return "Watering"; }
  DeviceState* run(Device& device) override;

 private:
  static bool alreadyHandled(const Occurrence& o);
  static void markHandled(const Occurrence& o);
  static bool takeSkippedRun(Device& device, const Occurrence& o);
  WateringStatus water(Device& device, const Occurrence& occurrence);
};

class SleepingState : public DeviceState {
 public:
  const char* name() const override { return "Sleeping"; }
  DeviceState* run(Device& device) override;
};

class Device {
 public:
  Device(PumpController& pump, BootButton& button, Clock& clock, ScheduleStore& store, WateringPlanner& planner,
         WifiProvisioner& wifi, SleepManager& sleeper, ClimateSensor& sensor, CloudClient& cloud)
      : pump_(pump),
        button_(button),
        clock_(clock),
        store_(store),
        planner_(planner),
        wifi_(wifi),
        sleeper_(sleeper),
        sensor_(sensor),
        cloud_(cloud) {}

  void run() {
    button_.begin();
    clock_.begin();
    store_.begin();
    wifi_.begin();
    LOG("Wake cause %d, %u schedules stored\n", static_cast<int>(esp_sleep_get_wakeup_cause()),
        static_cast<unsigned>(store_.schedules().size()));

    DeviceState* state = resetRequested() ? static_cast<DeviceState*>(&provisioning_) : nullptr;
    reading_ = sensor_.read();
    if (state == nullptr) {
      state = wifi_.needsPortal() ? static_cast<DeviceState*>(&provisioning_) : &syncing_;
    }
    while (state != nullptr) {
      LOG("State: %s\n", state->name());
      state = state->run(*this);
    }
    pump_.off();
  }

 private:
  friend class ProvisioningState;
  friend class SyncingState;
  friend class WateringState;
  friend class SleepingState;

  void applyCloudUpdate(const CloudUpdate& update) {
    if (!update.hasSchedules && !update.hasSkipToken && !update.hasSkippedRuns) {
      return;
    }
    for (const std::unique_ptr<ShadowCommand>& command : shadowCommandsFor(update, planner_, clock_.now())) {
      command->apply(store_);
    }
    cloud_.reportState(store_.schedules(), store_.latestSkipToken(), store_.skippedRuns());
  }

  bool resetRequested() {
    if (!button_.wasHeld()) {
      return false;
    }
    wifi_.forgetCredentials();
    return true;
  }

  uint32_t portalTimeout() {
    if (!clock_.isSynced()) {
      return config::PORTAL_TIMEOUT_S;
    }
    time_t now = clock_.now();
    time_t next = planner_.nextAfter(store_.schedules(), now).at;
    if (next == WateringPlanner::NEVER) {
      return config::PORTAL_TIMEOUT_S;
    }
    time_t untilWatering = next - now - static_cast<time_t>(config::WAKE_BEFORE_WATERING_S);
    return untilWatering <= 0 ? 0 : min<uint32_t>(config::PORTAL_TIMEOUT_S, untilWatering);
  }

  PumpController& pump_;
  BootButton& button_;
  Clock& clock_;
  ScheduleStore& store_;
  WateringPlanner& planner_;
  WifiProvisioner& wifi_;
  SleepManager& sleeper_;
  ClimateSensor& sensor_;
  CloudClient& cloud_;

  ProvisioningState provisioning_;
  SyncingState syncing_;
  WateringState watering_;
  SleepingState sleeping_;

  ClimateReading reading_{0, 0, false};
};

inline DeviceState* ProvisioningState::run(Device& device) {
  uint32_t timeoutS = device.portalTimeout();
  if (timeoutS < config::MIN_PORTAL_S) {
    LOG("Setup portal postponed, watering is due soon\n");
    return &device.watering_;
  }
  return device.wifi_.runPortal(timeoutS) ? static_cast<DeviceState*>(&device.syncing_) : &device.watering_;
}

inline DeviceState* SyncingState::run(Device& device) {
  if (!device.wifi_.isConnected() && !device.wifi_.connect()) {
    return &device.watering_;
  }
  if (!device.clock_.sync() && !device.clock_.isSynced()) {
    return &device.watering_;
  }
  if (device.reading_.valid) {
    device.cloud_.publishReading(device.reading_);
  }
  device.applyCloudUpdate(device.cloud_.syncShadow());
  return &device.watering_;
}

inline bool WateringState::alreadyHandled(const Occurrence& o) {
  return o.at < lastHandledAt || (o.at == lastHandledAt && o.schedule->id <= lastHandledId);
}

inline void WateringState::markHandled(const Occurrence& o) {
  lastHandledAt = o.at;
  lastHandledId = o.schedule->id;
}

inline bool WateringState::takeSkippedRun(Device& device, const Occurrence& o) {
  std::vector<SkippedRun> runs = device.store_.skippedRuns();
  time_t window = static_cast<time_t>(config::WATERING_WINDOW_S);
  auto match = std::find_if(runs.begin(), runs.end(), [&o, window](const SkippedRun& run) {
    return run.scheduleId == o.schedule->id && run.runAt >= o.at - window && run.runAt <= o.at + window;
  });
  if (match == runs.end()) {
    return false;
  }
  runs.erase(match);
  device.store_.saveSkippedRuns(runs, device.clock_.now());
  return true;
}

inline WateringStatus WateringState::water(Device& device, const Occurrence& occurrence) {
  const Schedule& schedule = *occurrence.schedule;
  if (takeSkippedRun(device, occurrence)) {
    LOG("Watering %lu skipped: this run was skipped\n", static_cast<unsigned long>(schedule.id));
    return WateringStatus::Skipped;
  }
  uint64_t latestToken = device.store_.latestSkipToken();
  if (latestToken > device.store_.usedSkipToken()) {
    device.store_.saveUsedSkipToken(latestToken);
    LOG("Watering %lu skipped: skip token\n", static_cast<unsigned long>(schedule.id));
    return WateringStatus::Skipped;
  }
  if (device.reading_.valid && device.reading_.temperatureC <= config::FROST_LIMIT_C) {
    LOG("Watering %lu skipped: %.1f C\n", static_cast<unsigned long>(schedule.id), device.reading_.temperatureC);
    return WateringStatus::Skipped;
  }
  device.pump_.runFor(schedule.durationMin);
  LOG("Watering %lu done\n", static_cast<unsigned long>(schedule.id));
  return WateringStatus::Done;
}

inline DeviceState* WateringState::run(Device& device) {
  if (!device.clock_.isSynced()) {
    LOG("Clock never synced, no watering\n");
    return &device.sleeping_;
  }
  std::vector<Occurrence> due =
      device.planner_.dueAround(device.store_.schedules(), device.clock_.now(), config::WATERING_WINDOW_S);
  for (const Occurrence& occurrence : due) {
    if (alreadyHandled(occurrence)) {
      continue;
    }
    while (device.clock_.now() < occurrence.at) {
      delay(200);
    }
    time_t startedAt = device.clock_.now();
    WateringStatus status = water(device, occurrence);
    markHandled(occurrence);
    device.cloud_.publishWatering({occurrence.schedule->id, startedAt, occurrence.schedule->durationMin, status});
  }
  return &device.sleeping_;
}

inline DeviceState* SleepingState::run(Device& device) {
  device.applyCloudUpdate(device.cloud_.takeDelta());
  device.cloud_.disconnect();
  if (device.resetRequested()) {
    return &device.provisioning_;
  }
  if (!device.clock_.isSynced()) {
    device.sleeper_.sleepFor(config::UNSYNCED_RETRY_S);
  }
  time_t now = device.clock_.now();
  time_t wakeAt = WateringPlanner::nextSlotAfter(now, config::TELEMETRY_PERIOD_S);
  Occurrence next = device.planner_.nextAfter(device.store_.schedules(), now);
  if (next.at != WateringPlanner::NEVER) {
    LOG("Next watering: schedule %lu in %ld s\n", static_cast<unsigned long>(next.schedule->id),
        static_cast<long>(next.at - now));
    wakeAt = min(wakeAt, next.at - static_cast<time_t>(config::WAKE_BEFORE_WATERING_S));
  }
  device.sleeper_.sleepFor(wakeAt > now ? static_cast<uint32_t>(wakeAt - now) : 0);
}
