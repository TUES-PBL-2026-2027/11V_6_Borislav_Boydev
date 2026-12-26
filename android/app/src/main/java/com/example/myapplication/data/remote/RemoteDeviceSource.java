package tues.sipy.app.data.remote;

import androidx.annotation.NonNull;

import tues.sipy.app.data.DataCallback;
import tues.sipy.app.data.DeviceSource;
import tues.sipy.app.data.remote.dto.DeviceDto;
import tues.sipy.app.data.remote.dto.Json;
import tues.sipy.app.domain.device.Device;

import java.util.ArrayList;
import java.util.List;

public final class RemoteDeviceSource implements DeviceSource {

    private final SipyApi api;

    public RemoteDeviceSource(@NonNull SipyApi api) {
        this.api = api;
    }

    @Override
    public void getDevices(@NonNull DataCallback<List<Device>> callback) {
        api.get(api.url("devices").build(), json -> {
            List<Device> devices = new ArrayList<>();
            for (DeviceDto dto : Json.list(json, "devices", DeviceDto::from)) {
                devices.add(DtoMapper.toDevice(dto));
            }
            return devices;
        }, callback);
    }
}
