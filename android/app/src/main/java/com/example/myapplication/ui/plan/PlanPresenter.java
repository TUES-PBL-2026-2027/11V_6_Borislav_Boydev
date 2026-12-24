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

    private final ScheduleSource schedules;
    private final ScheduleEditing editing;
    private final Clock clock;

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
        List<PlanItem> items = new ArrayList<>();
        for (Schedule schedule : sorted) {
            UpcomingRun next = UpcomingRun.earliest(
                    Collections.singletonList(schedule), times, clock.nowMillis());
            items.add(new PlanItem(schedule, next));
        }
        view.showPlan(device.id(), items);
    }

    public void onEnabledChanged(@NonNull Schedule schedule, boolean enabled) {
        editing.setEnabled(schedule.requireId(), enabled, afterChange(() -> { }));
    }
}
