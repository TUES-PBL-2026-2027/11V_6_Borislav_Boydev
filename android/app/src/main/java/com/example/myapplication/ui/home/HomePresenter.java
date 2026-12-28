package tues.sipy.app.ui.home;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.core.Clock;
import tues.sipy.app.data.ClimateSource;
import tues.sipy.app.data.DataCallback;
import tues.sipy.app.data.DataError;
import tues.sipy.app.data.DeviceSelector;
import tues.sipy.app.data.ScheduleEditing;
import tues.sipy.app.data.ScheduleSource;
import tues.sipy.app.domain.climate.ClimateHistory;
import tues.sipy.app.domain.climate.ClimateReading;
import tues.sipy.app.domain.device.Device;
import tues.sipy.app.domain.schedule.Schedule;
import tues.sipy.app.domain.schedule.ScheduleTimes;
import tues.sipy.app.domain.schedule.UpcomingRun;
import tues.sipy.app.ui.device.DeviceTabPresenter;

import java.util.List;

public final class HomePresenter extends DeviceTabPresenter<HomeView, HomePresenter.Content> {

    static final class Content {
        final List<Schedule> schedules;
        final ClimateHistory climate;

        Content(List<Schedule> schedules, ClimateHistory climate) {
            this.schedules = schedules;
            this.climate = climate;
        }
    }

    private final ScheduleSource schedules;
    private final ScheduleEditing editing;
    private final ClimateSource climate;
    private final Clock clock;
    private boolean changing;
    private long skippedRun = ScheduleTimes.NEVER;

    public HomePresenter(@NonNull DeviceSelector selector, @NonNull ScheduleSource schedules,
                         @NonNull ScheduleEditing editing, @NonNull ClimateSource climate, @NonNull Clock clock) {
        super(selector);
        this.schedules = schedules;
        this.editing = editing;
        this.climate = climate;
        this.clock = clock;
    }

    @Override
    protected void loadContent(@NonNull Device device, @NonNull DataCallback<Content> callback) {
        schedules.getSchedules(device.id(), new DataCallback<List<Schedule>>() {
            @Override
            public void onSuccess(@Nullable List<Schedule> loaded) {
                climate.getLastDay(device.id(), new DataCallback<ClimateHistory>() {
                    @Override
                    public void onSuccess(@Nullable ClimateHistory history) {
                        callback.onSuccess(new Content(loaded, history));
                    }

                    @Override
                    public void onError(@NonNull DataError error) {
                        callback.onError(error);
                    }
                });
            }

            @Override
            public void onError(@NonNull DataError error) {
                callback.onError(error);
            }
        });
    }

    @Override
    protected void showContent(@NonNull HomeView view, @NonNull Device device, @NonNull Content content) {
        long now = clock.nowMillis();
        ScheduleTimes times = new ScheduleTimes(clock.timeZone());
        long wateringUntil = ScheduleTimes.NEVER;
        for (Schedule schedule : content.schedules) {
            long run = times.currentRun(schedule, now);
            if (run != ScheduleTimes.NEVER) {
                wateringUntil = Math.max(wateringUntil, ScheduleTimes.endOf(schedule, run));
            }
        }
        UpcomingRun next = UpcomingRun.earliest(content.schedules, times, now);
        boolean skippedInPlan = next != null && next.schedule().isSkipped(next.startsAt());
        boolean nextSkipped = skippedInPlan || (next != null && next.startsAt() == skippedRun);
        view.showHome(new HomeState(device.isOnline(now), wateringUntil, next, nextSkipped, skippedInPlan,
                latestReading(device, content.climate), changing));
    }

    @Nullable
    private static ClimateReading latestReading(Device device, ClimateHistory climate) {
        ClimateReading fromHistory = climate.latest();
        return fromHistory != null ? fromHistory : device.latest();
    }

    public void onSkipClicked(@NonNull UpcomingRun run) {
        Device device = selectedDevice();
        if (changing || device == null || run.startsAt() == skippedRun) {
            return;
        }
        Schedule schedule = run.schedule();
        changing = true;
        render();
        DataCallback<Void> finish = afterChange(() -> changing = false);
        if (schedule.isSkipped(run.startsAt())) {
            editing.undoSkipRun(schedule, run.startsAt(), finish);
            return;
        }
        if (schedule.interval().allowsSingleRunSkip()) {
            editing.skipRun(schedule, run.startsAt(), finish);
            return;
        }
        editing.skipNextWatering(device.id(), new DataCallback<Void>() {
            @Override
            public void onSuccess(@Nullable Void nothing) {
                skippedRun = run.startsAt();
                finish.onSuccess(nothing);
            }

            @Override
            public void onError(@NonNull DataError error) {
                finish.onError(error);
            }
        });
    }
}
