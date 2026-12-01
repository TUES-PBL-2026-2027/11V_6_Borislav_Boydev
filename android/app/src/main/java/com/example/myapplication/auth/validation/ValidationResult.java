package com.example.myapplication.auth.validation;

import androidx.annotation.Nullable;

/** Per-field errors of a login or registration form. A {@code null} field has no error. */
public final class ValidationResult {

    @Nullable private final ValidationError email;
    @Nullable private final ValidationError password;
    @Nullable private final ValidationError confirmation;

    public ValidationResult(@Nullable ValidationError email,
                            @Nullable ValidationError password,
                            @Nullable ValidationError confirmation) {
        this.email = email;
        this.password = password;
        this.confirmation = confirmation;
    }

    @Nullable
    public ValidationError email() {
        return email;
    }

    @Nullable
    public ValidationError password() {
        return password;
    }

    @Nullable
    public ValidationError confirmation() {
        return confirmation;
    }

    public boolean isValid() {
        return email == null && password == null && confirmation == null;
    }
}
