package tues.sipy.app.ui.plan;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.domain.schedule.Schedule;
import tues.sipy.app.domain.schedule.UpcomingRun;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class PlanItem {

    private final Schedule schedule;
    @Nullable private final UpcomingRun next;
    private final List<UpcomingRun> skippableRuns;

    public PlanItem(@NonNull Schedule schedule, @Nullable UpcomingRun next, @NonNull List<UpcomingRun> skippableRuns) {
        this.schedule = schedule;
        this.next = next;
        this.skippableRuns = Collections.unmodifiableList(new ArrayList<>(skippableRuns));
    }

    @NonNull
    public Schedule schedule() {
        return schedule;
    }

    @Nullable
    public UpcomingRun next() {
        return next;
    }

    @NonNull
    public List<UpcomingRun> skippableRuns() {
        return skippableRuns;
    }
}
