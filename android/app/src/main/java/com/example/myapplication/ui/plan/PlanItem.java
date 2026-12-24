package tues.sipy.app.ui.plan;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.domain.schedule.Schedule;
import tues.sipy.app.domain.schedule.UpcomingRun;

public final class PlanItem {

    private final Schedule schedule;
    @Nullable private final UpcomingRun next;

    public PlanItem(@NonNull Schedule schedule, @Nullable UpcomingRun next) {
        this.schedule = schedule;
        this.next = next;
    }

    @NonNull
    public Schedule schedule() {
        return schedule;
    }

    @Nullable
    public UpcomingRun next() {
        return next;
    }
}
