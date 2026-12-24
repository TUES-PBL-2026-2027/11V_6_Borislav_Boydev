package tues.sipy.app.data;

import androidx.annotation.NonNull;

import tues.sipy.app.domain.device.Device;

public interface DeviceEditing {

    void renameDevice(@NonNull String deviceId, @NonNull String name, @NonNull DataCallback<Device> callback);

    void removeDevice(@NonNull String deviceId, @NonNull DataCallback<Void> callback);
}
