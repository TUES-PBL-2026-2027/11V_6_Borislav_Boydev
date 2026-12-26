package tues.sipy.app.auth.validation;

import androidx.annotation.NonNull;

public interface CredentialsValidator {

    @NonNull
    ValidationResult validateSignIn(@NonNull String email, @NonNull String password);
}
