package tues.sipy.app.data.remote.dto;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONException;
import org.json.JSONObject;

public final class ScheduleDto {

    @Nullable public final String id;
    public final String name;
    public final String startTime;
    public final int intervalHours;
    public final int durationMin;
    public final boolean enabled;

    public ScheduleDto(@Nullable String id, @NonNull String name, @NonNull String startTime, int intervalHours,
                       int durationMin, boolean enabled) {
        this.id = id;
        this.name = name;
        this.startTime = startTime;
        this.intervalHours = intervalHours;
        this.durationMin = durationMin;
        this.enabled = enabled;
    }

    @NonNull
    public static ScheduleDto from(@NonNull JSONObject json) throws JSONException {
        return new ScheduleDto(json.get("id").toString(), json.getString("name"), json.getString("start_time"),
                json.getInt("interval_hours"), json.getInt("duration_min"), json.optBoolean("enabled", true));
    }

    @NonNull
    public JSONObject toJson() throws JSONException {
        return new JSONObject()
                .put("name", name)
                .put("start_time", startTime)
                .put("interval_hours", intervalHours)
                .put("duration_min", durationMin)
                .put("enabled", enabled);
    }
}
