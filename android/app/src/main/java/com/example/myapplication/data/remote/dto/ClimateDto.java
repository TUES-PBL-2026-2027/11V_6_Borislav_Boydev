package tues.sipy.app.data.remote.dto;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.List;

public final class ClimateDto {

    public final List<ReadingDto> readings;
    @Nullable public final StatsDto temperature;
    @Nullable public final StatsDto humidity;

    public ClimateDto(@NonNull List<ReadingDto> readings, @Nullable StatsDto temperature,
                      @Nullable StatsDto humidity) {
        this.readings = readings;
        this.temperature = temperature;
        this.humidity = humidity;
    }

    @NonNull
    public static ClimateDto from(@NonNull JSONObject json) throws JSONException {
        return new ClimateDto(Json.list(json, "readings", ReadingDto::from), StatsDto.fromNullable(json.optJSONObject("temperature")),
                StatsDto.fromNullable(json.optJSONObject("humidity")));
    }
}
