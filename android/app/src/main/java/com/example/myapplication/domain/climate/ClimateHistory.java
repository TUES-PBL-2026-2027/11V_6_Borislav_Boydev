package tues.sipy.app.domain.climate;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ClimateHistory {

    private final List<ClimateReading> readings;
    @Nullable private final ClimateStats temperature;
    @Nullable private final ClimateStats humidity;

    public ClimateHistory(@NonNull List<ClimateReading> readings, @Nullable ClimateStats temperature,
                          @Nullable ClimateStats humidity) {
        this.readings = Collections.unmodifiableList(new ArrayList<>(readings));
        this.temperature = temperature;
        this.humidity = humidity;
    }

    @NonNull
    public List<ClimateReading> readings() {
        return readings;
    }

    @Nullable
    public ClimateReading latest() {
        return readings.isEmpty() ? null : readings.get(readings.size() - 1);
    }

    @Nullable
    public ClimateStats temperature() {
        return temperature;
    }

    @Nullable
    public ClimateStats humidity() {
        return humidity;
    }
}
