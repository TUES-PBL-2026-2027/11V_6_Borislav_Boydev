package tues.sipy.app.auth.validation;

import androidx.annotation.Nullable;

public final class ValidationResult {

    @Nullable private final ValidationError email;
    @Nullable private final ValidationError password;
    @Nullable private final ValidationError repeat;

    public ValidationResult(@Nullable ValidationError email, @Nullable ValidationError password,
                            @Nullable ValidationError repeat) {
        this.email = email;
        this.password = password;
        this.repeat = repeat;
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
    public ValidationError repeat() {
        return repeat;
    }

    public boolean isValid() {
        return email == null && password == null && repeat == null;
    }
}
