package tues.sipy.app.data.remote.dto;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ScheduleDto {

    @Nullable public final String id;
    public final String name;
    public final String startTime;
    public final int intervalHours;
    public final int durationMin;
    public final boolean enabled;
    public final List<String> skippedRuns;

    public ScheduleDto(@Nullable String id, @NonNull String name, @NonNull String startTime, int intervalHours,
                       int durationMin, boolean enabled, @NonNull List<String> skippedRuns) {
        this.id = id;
        this.name = name;
        this.startTime = startTime;
        this.intervalHours = intervalHours;
        this.durationMin = durationMin;
        this.enabled = enabled;
        this.skippedRuns = Collections.unmodifiableList(new ArrayList<>(skippedRuns));
    }

    @NonNull
    public static ScheduleDto from(@NonNull JSONObject json) throws JSONException {
        return new ScheduleDto(json.get("id").toString(), json.getString("name"), json.getString("start_time"),
                json.getInt("interval_hours"), json.getInt("duration_min"), json.optBoolean("enabled", true),
                texts(json.optJSONArray("skipped_runs")));
    }

    private static List<String> texts(@Nullable JSONArray array) {
        List<String> texts = new ArrayList<>();
        for (int i = 0; array != null && i < array.length(); i++) {
            String text = array.optString(i, "");
            if (!text.isEmpty()) {
                texts.add(text);
            }
        }
        return texts;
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
