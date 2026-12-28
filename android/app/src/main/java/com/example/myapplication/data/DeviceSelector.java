package tues.sipy.app.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.domain.device.Device;

import java.util.Collections;
import java.util.List;

public final class DeviceSelector {

    private final DeviceSource devices;
    private final SelectedDeviceStore store;

    public DeviceSelector(@NonNull DeviceSource devices, @NonNull SelectedDeviceStore store) {
        this.devices = devices;
        this.store = store;
    }

    public void load(@NonNull DataCallback<DeviceSelection> callback) {
        devices.getDevices(new DataCallback<List<Device>>() {
            @Override
            public void onSuccess(@Nullable List<Device> value) {
                List<Device> found = value == null ? Collections.emptyList() : value;
                callback.onSuccess(DeviceSelection.of(found, store.selectedDeviceId()));
            }

            @Override
            public void onError(@NonNull DataError error) {
                callback.onError(error);
            }
        });
    }

    public void claim(@NonNull String code, @NonNull DataCallback<Device> callback) {
        devices.claimDevice(code, new DataCallback<Device>() {
            @Override
            public void onSuccess(@Nullable Device device) {
                if (device != null) {
                    store.select(device.id());
                }
                callback.onSuccess(device);
            }

            @Override
            public void onError(@NonNull DataError error) {
                callback.onError(error);
            }
        });
    }

    public void remove(@NonNull String deviceId, @NonNull DataCallback<Void> callback) {
        devices.removeDevice(deviceId, new DataCallback<Void>() {
            @Override
            public void onSuccess(@Nullable Void nothing) {
                if (isSelected(deviceId)) {
                    store.select(null);
                }
                callback.onSuccess(null);
            }

            @Override
            public void onError(@NonNull DataError error) {
                callback.onError(error);
            }
        });
    }

    public void select(@Nullable String deviceId) {
        store.select(deviceId);
    }

    public boolean isSelected(@NonNull String deviceId) {
        return deviceId.equals(store.selectedDeviceId());
    }
}
