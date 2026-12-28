#pragma once

#include <memory>
#include <time.h>
#include <vector>
#include "Config.h"
#include "ScheduleStore.h"
#include "Types.h"
#include "WateringPlanner.h"

class ShadowCommand {
 public:
  virtual ~ShadowCommand() = default;
  virtual void apply(ScheduleStore& store) = 0;
};

class ReplaceSchedulesCommand : public ShadowCommand {
 public:
  ReplaceSchedulesCommand(std::vector<Schedule> schedules, const WateringPlanner& planner, time_t receivedAt)
      : schedules_(std::move(schedules)), planner_(planner), receivedAt_(receivedAt) {}

  void apply(ScheduleStore& store) override {
    store.saveSchedules(planner_.prepare(schedules_, store.schedules(), receivedAt_));
    LOG("Saved %u schedules\n", static_cast<unsigned>(store.schedules().size()));
  }

 private:
  std::vector<Schedule> schedules_;
  const WateringPlanner& planner_;
  time_t receivedAt_;
};

class SkipNextWateringCommand : public ShadowCommand {
 public:
  explicit SkipNextWateringCommand(uint64_t token) : token_(token) {}

  void apply(ScheduleStore& store) override {
    if (token_ <= store.latestSkipToken()) {
      return;
    }
    store.saveLatestSkipToken(token_);
    LOG("New skip token saved\n");
  }

 private:
  uint64_t token_;
};

class SkipRunsCommand : public ShadowCommand {
 public:
  SkipRunsCommand(std::vector<SkippedRun> runs, time_t receivedAt) : runs_(std::move(runs)), receivedAt_(receivedAt) {}

  void apply(ScheduleStore& store) override {
    store.saveSkippedRuns(runs_, receivedAt_);
    LOG("Saved %u skipped runs\n", static_cast<unsigned>(store.skippedRuns().size()));
  }

 private:
  std::vector<SkippedRun> runs_;
  time_t receivedAt_;
};

inline std::vector<std::unique_ptr<ShadowCommand>> shadowCommandsFor(const CloudUpdate& update,
                                                                     const WateringPlanner& planner, time_t now) {
  std::vector<std::unique_ptr<ShadowCommand>> commands;
  if (update.hasSchedules) {
    commands.emplace_back(new ReplaceSchedulesCommand(update.schedules, planner, now));
  }
  if (update.hasSkipToken) {
    commands.emplace_back(new SkipNextWateringCommand(update.skipToken));
  }
  if (update.hasSkippedRuns) {
    commands.emplace_back(new SkipRunsCommand(update.skippedRuns, now));
  }
  return commands;
}
