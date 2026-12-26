package tues.sipy.app.data.remote.dto;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONException;
import org.json.JSONObject;

public final class StatsDto {

    public final double min;
    public final double avg;
    public final double max;

    public StatsDto(double min, double avg, double max) {
        this.min = min;
        this.avg = avg;
        this.max = max;
    }

    @Nullable
    public static StatsDto fromNullable(@Nullable JSONObject json) throws JSONException {
        return json == null ? null : new StatsDto(json.getDouble("min"), json.getDouble("avg"), json.getDouble("max"));
    }
}
