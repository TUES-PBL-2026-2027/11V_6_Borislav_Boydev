package tues.sipy.app.data.remote.dto;

import androidx.annotation.NonNull;

import org.json.JSONException;
import org.json.JSONObject;

public final class WateringDto {

    public final String scheduleId;
    public final String startedAt;
    public final String status;

    public WateringDto(@NonNull String scheduleId, @NonNull String startedAt, @NonNull String status) {
        this.scheduleId = scheduleId;
        this.startedAt = startedAt;
        this.status = status;
    }

    @NonNull
    public static WateringDto from(@NonNull JSONObject json) throws JSONException {
        return new WateringDto(json.get("schedule_id").toString(), json.getString("started_at"),
                json.optString("status"));
    }
}
