package com.example.myapplication.data;

import androidx.annotation.NonNull;

import com.example.myapplication.domain.device.Device;
import com.example.myapplication.domain.device.DeviceCode;

/**
 * Adds a device to the user's profile ({@code POST /devices}). The backend checks the secret,
 * that the device has no owner yet, and that it has been online recently.
 */
public interface DeviceRegistration {

    void claimDevice(@NonNull DeviceCode code, @NonNull String name, @NonNull DataCallback<Device> callback);
}
