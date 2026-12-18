package com.example.myapplication.data;

import androidx.annotation.Nullable;

/** Remembers which device the user is looking at, across screens and app restarts. */
public interface SelectedDeviceStore {

    @Nullable
    String selectedDeviceId();

    void select(@Nullable String deviceId);
}
