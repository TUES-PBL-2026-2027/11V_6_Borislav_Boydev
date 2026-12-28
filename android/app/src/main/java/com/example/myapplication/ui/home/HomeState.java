package tues.sipy.app.ui.home;

import androidx.annotation.Nullable;

import tues.sipy.app.domain.climate.ClimateReading;
import tues.sipy.app.domain.schedule.ScheduleTimes;
import tues.sipy.app.domain.schedule.UpcomingRun;

public final class HomeState {

    private final boolean online;
    private final long wateringUntil;
    @Nullable private final UpcomingRun next;
    private final boolean nextSkipped;
    private final boolean skipUndoable;
    @Nullable private final ClimateReading latest;
    private final boolean changing;

    public HomeState(boolean online, long wateringUntil, @Nullable UpcomingRun next, boolean nextSkipped,
                     boolean skipUndoable, @Nullable ClimateReading latest, boolean changing) {
        this.online = online;
        this.wateringUntil = wateringUntil;
        this.next = next;
        this.nextSkipped = nextSkipped;
        this.skipUndoable = skipUndoable;
        this.latest = latest;
        this.changing = changing;
    }

    public boolean online() {
        return online;
    }

    public boolean watering() {
        return wateringUntil != ScheduleTimes.NEVER;
    }

    public long wateringUntil() {
        return wateringUntil;
    }

    @Nullable
    public UpcomingRun next() {
        return next;
    }

    public boolean nextSkipped() {
        return nextSkipped;
    }

    public boolean skipUndoable() {
        return skipUndoable;
    }

    @Nullable
    public ClimateReading latest() {
        return latest;
    }

    public boolean changing() {
        return changing;
    }
}
