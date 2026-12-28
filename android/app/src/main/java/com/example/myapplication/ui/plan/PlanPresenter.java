package tues.sipy.app.ui.plan;

import androidx.annotation.NonNull;

import tues.sipy.app.core.Clock;
import tues.sipy.app.data.DataCallback;
import tues.sipy.app.data.DeviceSelector;
import tues.sipy.app.data.ScheduleEditing;
import tues.sipy.app.data.ScheduleSource;
import tues.sipy.app.domain.device.Device;
import tues.sipy.app.domain.schedule.Schedule;
import tues.sipy.app.domain.schedule.ScheduleTimes;
import tues.sipy.app.domain.schedule.UpcomingRun;
import tues.sipy.app.ui.device.DeviceTabPresenter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public final class PlanPresenter extends DeviceTabPresenter<PlanView, List<Schedule>> {

    static final int UPCOMING_RUNS_SHOWN = 3;

    private final ScheduleSource schedules;
    private final ScheduleEditing editing;
    private final Clock clock;
    private boolean changing;

    public PlanPresenter(@NonNull DeviceSelector selector, @NonNull ScheduleSource schedules,
                         @NonNull ScheduleEditing editing, @NonNull Clock clock) {
        super(selector);
        this.schedules = schedules;
        this.editing = editing;
        this.clock = clock;
    }

    @Override
    protected void loadContent(@NonNull Device device, @NonNull DataCallback<List<Schedule>> callback) {
        schedules.getSchedules(device.id(), callback);
    }

    @Override
    protected void showContent(@NonNull PlanView view, @NonNull Device device, @NonNull List<Schedule> content) {
        List<Schedule> sorted = new ArrayList<>(content);
        Collections.sort(sorted, Comparator.comparingInt(Schedule::startMinute));
        ScheduleTimes times = new ScheduleTimes(clock.timeZone());
        long now = clock.nowMillis();
        List<PlanItem> items = new ArrayList<>();
        for (Schedule schedule : sorted) {
            UpcomingRun next = UpcomingRun.earliest(Collections.singletonList(schedule), times, now);
            items.add(new PlanItem(schedule, next, skippableRuns(schedule, times, now)));
        }
        view.showPlan(device.id(), items, changing);
    }

    public void onEnabledChanged(@NonNull Schedule schedule, boolean enabled) {
        editing.setEnabled(schedule, enabled, afterChange(() -> { }));
    }

    public void onSkipRunClicked(@NonNull UpcomingRun run) {
        if (changing || run.schedule().isSkipped(run.startsAt())) {
            return;
        }
        startChange();
        editing.skipRun(run.schedule(), run.startsAt(), afterChange(() -> changing = false));
    }

    public void onUndoSkipClicked(@NonNull UpcomingRun run) {
        if (changing || !run.schedule().isSkipped(run.startsAt())) {
            return;
        }
        startChange();
        editing.undoSkipRun(run.schedule(), run.startsAt(), afterChange(() -> changing = false));
    }

    private void startChange() {
        changing = true;
        render();
    }

    private static List<UpcomingRun> skippableRuns(Schedule schedule, ScheduleTimes times, long now) {
        List<UpcomingRun> runs = new ArrayList<>();
        if (!schedule.interval().allowsSingleRunSkip()) {
            return runs;
        }
        for (long run : times.nextRuns(schedule, now, UPCOMING_RUNS_SHOWN)) {
            runs.add(new UpcomingRun(schedule, run));
        }
        return runs;
    }
}
