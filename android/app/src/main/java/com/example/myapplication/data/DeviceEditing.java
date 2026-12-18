package com.example.myapplication.data;

import androidx.annotation.NonNull;

import com.example.myapplication.domain.device.Device;

/** Renames a device or removes it from the profile ({@code PATCH} / {@code DELETE /devices/{id}}). */
public interface DeviceEditing {

    void renameDevice(@NonNull String deviceId, @NonNull String name, @NonNull DataCallback<Device> callback);

    /** Detaches the device from the profile and deletes its schedules. */
    void removeDevice(@NonNull String deviceId, @NonNull DataCallback<Void> callback);
}
