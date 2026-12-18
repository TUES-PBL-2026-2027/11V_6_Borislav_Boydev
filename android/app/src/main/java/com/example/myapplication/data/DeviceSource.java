package com.example.myapplication.data;

import androidx.annotation.NonNull;

import com.example.myapplication.domain.device.Device;

import java.util.List;

/** Reads the signed-in user's devices ({@code GET /devices}). */
public interface DeviceSource {

    void getDevices(@NonNull DataCallback<List<Device>> callback);

    void getDevice(@NonNull String deviceId, @NonNull DataCallback<Device> callback);
}
