package com.example.myapplication.core;

import androidx.annotation.NonNull;

import java.util.TimeZone;

/** The device's wall clock and default time zone. */
public final class SystemClock implements Clock {

    @Override
    public long nowMillis() {
        return System.currentTimeMillis();
    }

    @NonNull
    @Override
    public TimeZone timeZone() {
        return TimeZone.getDefault();
    }
}
