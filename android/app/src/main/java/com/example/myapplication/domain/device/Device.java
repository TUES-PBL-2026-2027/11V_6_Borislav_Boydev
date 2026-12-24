package tues.sipy.app.domain.device;

import androidx.annotation.NonNull;

public final class Device {

    private static final long ONLINE_WINDOW_MS = 10 * 60_000L;

    private final String id;
    private final String name;
    private final long lastSeenAt;

    public Device(@NonNull String id, @NonNull String name, long lastSeenAt) {
        this.id = id;
        this.name = name;
        this.lastSeenAt = lastSeenAt;
    }

    @NonNull
    public String id() {
        return id;
    }

    @NonNull
    public String name() {
        return name;
    }

    public long lastSeenAt() {
        return lastSeenAt;
    }

    public boolean isOnline(long now) {
        return now - lastSeenAt <= ONLINE_WINDOW_MS;
    }

    @NonNull
    public Device withName(@NonNull String newName) {
        return new Device(id, newName, lastSeenAt);
    }
}
