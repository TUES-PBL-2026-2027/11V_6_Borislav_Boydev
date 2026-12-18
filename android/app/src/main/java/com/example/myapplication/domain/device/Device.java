package com.example.myapplication.domain.device;

import androidx.annotation.NonNull;

/** A Sipy controller that belongs to the signed-in user. Immutable. */
public final class Device {

    private final String id;
    private final String name;
    private final long lastSeenAt;

    /**
     * @param id         the public part of the sticker code, e.g. {@code SIPY-4F2A}
     * @param lastSeenAt when the device last reported to the cloud, epoch millis
     */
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

    @NonNull
    public Device withName(@NonNull String newName) {
        return new Device(id, newName, lastSeenAt);
    }
}
