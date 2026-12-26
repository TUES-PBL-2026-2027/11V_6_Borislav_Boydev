package tues.sipy.app.testing;

import androidx.annotation.NonNull;

import tues.sipy.app.core.Clock;

import java.util.TimeZone;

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
