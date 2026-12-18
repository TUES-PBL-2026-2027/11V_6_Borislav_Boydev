package com.example.myapplication.core;

import androidx.annotation.NonNull;

import java.util.TimeZone;

/** Current time and the user's time zone. Injected so time-dependent logic can be tested. */
public interface Clock {

    long nowMillis();

    @NonNull
    TimeZone timeZone();
}
