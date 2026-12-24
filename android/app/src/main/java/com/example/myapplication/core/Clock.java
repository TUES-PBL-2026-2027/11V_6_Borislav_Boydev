package tues.sipy.app.core;

import androidx.annotation.NonNull;

import java.util.TimeZone;

public interface Clock {

    long nowMillis();

    @NonNull
    TimeZone timeZone();
}
