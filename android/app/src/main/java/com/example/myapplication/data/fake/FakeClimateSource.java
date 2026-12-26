package tues.sipy.app.data.fake;

import androidx.annotation.NonNull;

import tues.sipy.app.core.Clock;
import tues.sipy.app.core.ResultDispatcher;
import tues.sipy.app.data.ClimateSource;
import tues.sipy.app.data.DataCallback;
import tues.sipy.app.domain.climate.ClimateHistory;
import tues.sipy.app.domain.climate.ClimateReading;

import java.util.ArrayList;
import java.util.List;

public final class FakeClimateSource implements ClimateSource {

    private static final long STEP_MS = 30 * 60_000L;
    private static final int STEPS_PER_DAY = 48;
    private static final double WARMEST_HOUR = 15.0;

    private final Clock clock;
    private final ResultDispatcher dispatcher;

    public FakeClimateSource(@NonNull Clock clock, @NonNull ResultDispatcher dispatcher) {
        this.clock = clock;
        this.dispatcher = dispatcher;
    }

    @Override
    public void getLastDay(@NonNull String deviceId, @NonNull DataCallback<ClimateHistory> callback) {
        long latest = clock.nowMillis() / STEP_MS * STEP_MS;
        double deviceOffset = Math.floorMod(deviceId.hashCode(), 30) / 10.0;
        List<ClimateReading> readings = new ArrayList<>();
        for (int i = STEPS_PER_DAY; i >= 0; i--) {
            readings.add(readingAt(latest - i * STEP_MS, deviceOffset));
        }
        ClimateHistory history = new ClimateHistory(readings);
        dispatcher.dispatch(() -> callback.onSuccess(history));
    }

    private ClimateReading readingAt(long time, double deviceOffset) {
        double hour = (time + clock.timeZone().getOffset(time)) / 3_600_000.0 % 24;
        double warmth = Math.cos((hour - WARMEST_HOUR) / 24 * 2 * Math.PI);
        double wobble = Math.sin(time / (double) STEP_MS * 1.7) * 0.3;
        return new ClimateReading(time, 21 + deviceOffset + 4 * warmth + wobble, 58 - 12 * warmth - wobble * 2);
    }
}
