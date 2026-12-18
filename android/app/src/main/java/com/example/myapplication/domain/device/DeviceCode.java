package com.example.myapplication.domain.device;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The code on the sticker under a Sipy, e.g. {@code SIPY-4F2A-7K3M}: the device's id
 * ({@code SIPY-4F2A}) plus a short secret ({@code 7K3M}) that proves the user holds the device.
 */
public final class DeviceCode {

    private static final Pattern FORMAT = Pattern.compile("^SIPY-?([A-Z0-9]{4})-?([A-Z0-9]{4})$");

    private final String id;
    private final String secret;

    private DeviceCode(String id, String secret) {
        this.id = id;
        this.secret = secret;
    }

    /**
     * Reads what the user typed. Case, spaces and missing dashes are forgiven.
     *
     * @return the code, or {@code null} if it does not have the sticker's format
     */
    @Nullable
    public static DeviceCode parse(@NonNull String raw) {
        String compact = raw.replaceAll("\\s", "").toUpperCase(Locale.ROOT);
        Matcher matcher = FORMAT.matcher(compact);
        if (!matcher.matches()) {
            return null;
        }
        return new DeviceCode("SIPY-" + matcher.group(1), matcher.group(2));
    }

    @NonNull
    public String deviceId() {
        return id;
    }

    @NonNull
    public String secret() {
        return secret;
    }

    @NonNull
    @Override
    public String toString() {
        return id + "-****";
    }
}
