package tues.sipy.app.testing;

import androidx.annotation.Nullable;

import tues.sipy.app.data.SelectedDeviceStore;

public final class InMemorySelectedDevice implements SelectedDeviceStore {

    private String id;

    @Nullable
    @Override
    public String selectedDeviceId() {
        return id;
    }

    @Override
    public void select(@Nullable String deviceId) {
        id = deviceId;
    }
}
