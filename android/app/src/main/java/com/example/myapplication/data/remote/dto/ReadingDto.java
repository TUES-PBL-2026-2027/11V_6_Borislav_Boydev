package tues.sipy.app.data.remote.dto;

import androidx.annotation.NonNull;

import org.json.JSONException;
import org.json.JSONObject;

public final class ReadingDto {

    public final String measuredAt;
    public final double temperatureC;
    public final double humidityPct;

    public ReadingDto(@NonNull String measuredAt, double temperatureC, double humidityPct) {
        this.measuredAt = measuredAt;
        this.temperatureC = temperatureC;
        this.humidityPct = humidityPct;
    }

    @NonNull
    public static ReadingDto from(@NonNull JSONObject json) throws JSONException {
        return new ReadingDto(json.getString("measured_at"), json.getDouble("temperature_c"),
                json.getDouble("humidity_pct"));
    }
}
