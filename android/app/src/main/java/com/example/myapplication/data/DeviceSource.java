package tues.sipy.app.data;

import androidx.annotation.NonNull;

import tues.sipy.app.domain.device.Device;

import java.util.List;

public interface DeviceSource {

    void getDevices(@NonNull DataCallback<List<Device>> callback);

    void claimDevice(@NonNull String code, @NonNull DataCallback<Device> callback);

    void removeDevice(@NonNull String deviceId, @NonNull DataCallback<Void> callback);
}
