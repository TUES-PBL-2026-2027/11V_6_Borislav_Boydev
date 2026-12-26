package tues.sipy.app.testing;

import androidx.annotation.NonNull;

import tues.sipy.app.core.ResultDispatcher;
import tues.sipy.app.data.ClimateSource;
import tues.sipy.app.data.DataCallback;
import tues.sipy.app.domain.climate.ClimateHistory;

import java.util.Collections;

public final class FakeClimateSource implements ClimateSource {

    private final ResultDispatcher dispatcher;
    private ClimateHistory history = new ClimateHistory(Collections.emptyList(), null, null);

    public FakeClimateSource(@NonNull ResultDispatcher dispatcher) {
        this.dispatcher = dispatcher;
    }

    public void setHistory(@NonNull ClimateHistory history) {
        this.history = history;
    }

    @Override
    public void getLastDay(@NonNull String deviceId, @NonNull DataCallback<ClimateHistory> callback) {
        ClimateHistory shown = history;
        dispatcher.dispatch(() -> callback.onSuccess(shown));
    }
}
