package tues.sipy.app.domain.device;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.domain.climate.ClimateReading;

public final class Device {

    public static final long NEVER_SEEN = 0L;

    private static final long ONLINE_WINDOW_MS = 40 * 60_000L;

    private final String id;
    private final String codename;
    private final String name;
    private final long lastSeenAt;
    @Nullable private final ClimateReading latest;

    public Device(@NonNull String id, @NonNull String codename, @NonNull String name, long lastSeenAt,
                  @Nullable ClimateReading latest) {
        this.id = id;
        this.codename = codename;
        this.name = name;
        this.lastSeenAt = lastSeenAt;
        this.latest = latest;
    }

    @NonNull
    public String id() {
        return id;
    }

    @NonNull
    public String codename() {
        return codename;
    }

    @NonNull
    public String name() {
        return name;
    }

    public long lastSeenAt() {
        return lastSeenAt;
    }

    @Nullable
    public ClimateReading latest() {
        return latest;
    }

    public boolean isOnline(long now) {
        return lastSeenAt != NEVER_SEEN && now - lastSeenAt <= ONLINE_WINDOW_MS;
    }
}
