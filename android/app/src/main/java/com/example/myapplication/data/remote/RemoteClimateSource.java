package tues.sipy.app.data.remote;

import androidx.annotation.NonNull;

import tues.sipy.app.data.ClimateSource;
import tues.sipy.app.data.DataCallback;
import tues.sipy.app.data.remote.dto.ClimateDto;
import tues.sipy.app.domain.climate.ClimateHistory;

public final class RemoteClimateSource implements ClimateSource {

    private static final String LAST_DAY_HOURS = "24";

    private final SipyApi api;

    public RemoteClimateSource(@NonNull SipyApi api) {
        this.api = api;
    }

    @Override
    public void getLastDay(@NonNull String deviceId, @NonNull DataCallback<ClimateHistory> callback) {
        api.get(api.url("devices", deviceId, "climate").addQueryParameter("hours", LAST_DAY_HOURS).build(),
                json -> DtoMapper.toHistory(ClimateDto.from(json)), callback);
    }
}
