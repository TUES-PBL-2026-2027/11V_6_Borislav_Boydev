package tues.sipy.app.domain.schedule;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public final class Schedule {

    @Nullable private final String id;
    private final String deviceId;
    private final String name;
    private final int startMinute;
    private final RepeatInterval interval;
    private final int durationMinutes;
    private final boolean enabled;
    private final long anchorDay;
    private final Set<Long> skippedRuns;

    public Schedule(@Nullable String id, @NonNull String deviceId, @NonNull String name, int startMinute,
                    @NonNull RepeatInterval interval, int durationMinutes, boolean enabled, long anchorDay) {
        this(id, deviceId, name, startMinute, interval, durationMinutes, enabled, anchorDay,
                Collections.emptySet());
    }

    public Schedule(@Nullable String id, @NonNull String deviceId, @NonNull String name, int startMinute,
                    @NonNull RepeatInterval interval, int durationMinutes, boolean enabled, long anchorDay,
                    @NonNull Set<Long> skippedRuns) {
        this.id = id;
        this.deviceId = deviceId;
        this.name = name;
        this.startMinute = startMinute;
        this.interval = interval;
        this.durationMinutes = durationMinutes;
        this.enabled = enabled;
        this.anchorDay = anchorDay;
        this.skippedRuns = Collections.unmodifiableSet(new HashSet<>(skippedRuns));
    }

    @Nullable
    public String id() {
        return id;
    }

    @NonNull
    public String requireId() {
        if (id == null) {
            throw new IllegalStateException("Schedule is not saved yet");
        }
        return id;
    }

    @NonNull
    public String deviceId() {
        return deviceId;
    }

    @NonNull
    public String name() {
        return name;
    }

    public int startMinute() {
        return startMinute;
    }

    @NonNull
    public RepeatInterval interval() {
        return interval;
    }

    public int durationMinutes() {
        return durationMinutes;
    }

    public boolean enabled() {
        return enabled;
    }

    public long anchorDay() {
        return anchorDay;
    }

    @NonNull
    public Set<Long> skippedRuns() {
        return skippedRuns;
    }

    public boolean isSkipped(long runAt) {
        return skippedRuns.contains(runAt);
    }

    @NonNull
    public Schedule withId(@NonNull String newId) {
        return new Schedule(newId, deviceId, name, startMinute, interval, durationMinutes, enabled,
                anchorDay, skippedRuns);
    }

    @NonNull
    public Schedule withEnabled(boolean newEnabled) {
        return new Schedule(id, deviceId, name, startMinute, interval, durationMinutes, newEnabled,
                anchorDay, skippedRuns);
    }

}
