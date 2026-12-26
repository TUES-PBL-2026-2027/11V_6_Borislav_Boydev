package tues.sipy.app.data;

import androidx.annotation.NonNull;

import tues.sipy.app.domain.climate.ClimateHistory;

public interface ClimateSource {

    void getLastDay(@NonNull String deviceId, @NonNull DataCallback<ClimateHistory> callback);
}
