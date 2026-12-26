package tues.sipy.app.auth.validation;

import androidx.annotation.Nullable;

public final class ValidationResult {

    @Nullable private final ValidationError email;
    @Nullable private final ValidationError password;

    public ValidationResult(@Nullable ValidationError email, @Nullable ValidationError password) {
        this.email = email;
        this.password = password;
    }

    @Nullable
    public ValidationError email() {
        return email;
    }

    @Nullable
    public ValidationError password() {
        return password;
    }

    public boolean isValid() {
        return email == null && password == null;
    }
}
