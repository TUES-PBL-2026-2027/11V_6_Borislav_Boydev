package com.example.myapplication.testing;

import androidx.annotation.NonNull;

import com.example.myapplication.core.Clock;

import java.util.TimeZone;

/** A clock that only moves when the test says so. */
public final class FixedClock implements Clock {

    private long now;

    public FixedClock(long now) {
        this.now = now;
    }

    public void set(long millis) {
        now = millis;
    }

    @Override
    public long nowMillis() {
        return now;
    }

    @NonNull
    @Override
    public TimeZone timeZone() {
        return TestTime.SOFIA;
    }
}
