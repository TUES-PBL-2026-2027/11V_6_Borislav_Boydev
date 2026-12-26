package tues.sipy.app.data.remote.dto;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONException;
import org.json.JSONObject;

public final class DeviceDto {

    public final String id;
    public final String codename;
    public final String name;
    @Nullable public final String lastSeenAt;
    @Nullable public final ReadingDto latest;

    public DeviceDto(@NonNull String id, @NonNull String codename, @NonNull String name,
                     @Nullable String lastSeenAt, @Nullable ReadingDto latest) {
        this.id = id;
        this.codename = codename;
        this.name = name;
        this.lastSeenAt = lastSeenAt;
        this.latest = latest;
    }

    @NonNull
    public static DeviceDto from(@NonNull JSONObject json) throws JSONException {
        JSONObject latest = json.optJSONObject("latest");
        return new DeviceDto(json.get("id").toString(), json.optString("codename"), json.optString("name"),
                Json.optText(json, "last_seen_at"), latest == null ? null : ReadingDto.from(latest));
    }
}
