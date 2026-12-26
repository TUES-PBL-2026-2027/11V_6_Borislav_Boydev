package tues.sipy.app.domain.schedule;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;

public final class UpcomingRun {

    private final Schedule schedule;
    private final long startsAt;

    public UpcomingRun(@NonNull Schedule schedule, long startsAt) {
        this.schedule = schedule;
        this.startsAt = startsAt;
    }

    @Nullable
    public static UpcomingRun earliest(@NonNull List<Schedule> schedules, @NonNull ScheduleTimes times, long now) {
        UpcomingRun earliest = null;
        for (Schedule schedule : schedules) {
            long run = times.nextRun(schedule, now);
            if (run != ScheduleTimes.NEVER && (earliest == null || run < earliest.startsAt)) {
                earliest = new UpcomingRun(schedule, run);
            }
        }
        return earliest;
    }

    @NonNull
    public Schedule schedule() {
        return schedule;
    }

    public long startsAt() {
        return startsAt;
    }

    public boolean skipped() {
        return schedule.skippedOccurrence() == startsAt;
    }
}
