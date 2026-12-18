package com.example.myapplication.domain.validation;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Rules for the user-chosen names of devices and schedules: not blank, not too long. */
public final class NameRules {

    public static final int MAX_LENGTH = 30;

    private NameRules() {
    }

    @Nullable
    public static InputError check(@NonNull String name) {
        String trimmed = name.trim();
        if (trimmed.isEmpty()) {
            return InputError.REQUIRED;
        }
        return trimmed.length() > MAX_LENGTH ? InputError.TOO_LONG : null;
    }
}
