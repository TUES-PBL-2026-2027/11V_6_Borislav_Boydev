package tues.sipy.app.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.domain.device.Device;

import java.util.List;

public final class DeviceSelection {

    private final List<Device> devices;
    @Nullable private final Device selected;

    private DeviceSelection(List<Device> devices, @Nullable Device selected) {
        this.devices = devices;
        this.selected = selected;
    }

    @NonNull
    public static DeviceSelection of(@NonNull List<Device> devices, @Nullable String selectedId) {
        for (Device device : devices) {
            if (device.id().equals(selectedId)) {
                return new DeviceSelection(devices, device);
            }
        }
        return new DeviceSelection(devices, devices.isEmpty() ? null : devices.get(0));
    }

    @NonNull
    public List<Device> devices() {
        return devices;
    }

    @Nullable
    public Device selected() {
        return selected;
    }
}
