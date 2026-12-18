package com.example.myapplication.domain.schedule;

import androidx.annotation.NonNull;

/**
 * How often a schedule repeats. Only values that either divide a day or are whole days are
 * offered, so every schedule lands on the same clock times each day (or each N days).
 */
public enum RepeatInterval {
    HOURS_1(1),
    HOURS_2(2),
    HOURS_3(3),
    HOURS_4(4),
    HOURS_6(6),
    HOURS_8(8),
    HOURS_12(12),
    DAILY(24),
    EVERY_2_DAYS(48),
    EVERY_3_DAYS(72),
    WEEKLY(168);

    private final int hours;

    RepeatInterval(int hours) {
        this.hours = hours;
    }

    public int hours() {
        return hours;
    }

    /** True when the schedule runs several times a day. */
    public boolean isSubDaily() {
        return hours < 24;
    }

    /** Runs per day; only meaningful when {@link #isSubDaily()}. */
    public int timesPerDay() {
        return 24 / hours;
    }

    /** Days between runs; only meaningful when not {@link #isSubDaily()}. */
    public int everyDays() {
        return hours / 24;
    }

    @NonNull
    public RepeatInterval longer() {
        RepeatInterval[] all = values();
        return all[Math.min(ordinal() + 1, all.length - 1)];
    }

    @NonNull
    public RepeatInterval shorter() {
        return values()[Math.max(ordinal() - 1, 0)];
    }

    public boolean canBeLonger() {
        return this != WEEKLY;
    }

    public boolean canBeShorter() {
        return this != HOURS_1;
    }

    @NonNull
    public static RepeatInterval ofHours(int hours) {
        for (RepeatInterval interval : values()) {
            if (interval.hours == hours) {
                return interval;
            }
        }
        throw new IllegalArgumentException("Unsupported interval: " + hours + " h");
    }
}
