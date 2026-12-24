package tues.sipy.app.domain.climate;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ClimateHistory {

    private final List<ClimateReading> readings;

    public ClimateHistory(@NonNull List<ClimateReading> readings) {
        this.readings = Collections.unmodifiableList(new ArrayList<>(readings));
    }

    @NonNull
    public List<ClimateReading> readings() {
        return readings;
    }

    @Nullable
    public ClimateReading latest() {
        return readings.isEmpty() ? null : readings.get(readings.size() - 1);
    }
}
