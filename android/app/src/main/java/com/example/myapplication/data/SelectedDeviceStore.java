package tues.sipy.app.data;

import androidx.annotation.Nullable;

public interface SelectedDeviceStore {

    @Nullable
    String selectedDeviceId();

    void select(@Nullable String deviceId);
}
