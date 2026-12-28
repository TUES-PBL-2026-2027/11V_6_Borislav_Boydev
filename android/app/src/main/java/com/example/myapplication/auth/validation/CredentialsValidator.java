package tues.sipy.app.auth.validation;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public interface CredentialsValidator {

    @NonNull
    ValidationResult validateSignIn(@NonNull String email, @NonNull String password);

    @NonNull
    ValidationResult validateSignUp(@NonNull String email, @NonNull String password, @NonNull String repeat);

    @Nullable
    ValidationError validateCode(@NonNull String code);
}
