package tues.sipy.app.data;

import androidx.annotation.NonNull;

import tues.sipy.app.domain.device.Device;
import tues.sipy.app.domain.device.DeviceCode;

public interface DeviceRegistration {

    void claimDevice(@NonNull DeviceCode code, @NonNull String name, @NonNull DataCallback<Device> callback);
}
