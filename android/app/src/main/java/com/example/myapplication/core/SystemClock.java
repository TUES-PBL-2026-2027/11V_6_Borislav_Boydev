package tues.sipy.app.core;

import androidx.annotation.NonNull;

import java.util.TimeZone;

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
