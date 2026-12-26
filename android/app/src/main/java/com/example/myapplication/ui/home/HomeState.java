package tues.sipy.app.ui.home;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.domain.climate.ClimateHistory;
import tues.sipy.app.domain.schedule.ScheduleTimes;
import tues.sipy.app.domain.schedule.UpcomingRun;

public final class HomeState {

    private final boolean online;
    private final long wateringUntil;
    @Nullable private final UpcomingRun next;
    private final ClimateHistory climate;
    private final boolean changing;

    public HomeState(boolean online, long wateringUntil, @Nullable UpcomingRun next,
                     @NonNull ClimateHistory climate, boolean changing) {
        this.online = online;
        this.wateringUntil = wateringUntil;
        this.next = next;
        this.climate = climate;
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

    @NonNull
    public ClimateHistory climate() {
        return climate;
    }

    public boolean changing() {
        return changing;
    }
}
