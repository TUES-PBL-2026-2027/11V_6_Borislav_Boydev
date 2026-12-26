package tues.sipy.app.auth.validation;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.regex.Pattern;

public final class EmailPasswordValidator implements CredentialsValidator {

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$");

    @NonNull
    @Override
    public ValidationResult validateSignIn(@NonNull String email, @NonNull String password) {
        return new ValidationResult(checkEmail(email), password.isEmpty() ? ValidationError.REQUIRED : null);
    }

    @Nullable
    private static ValidationError checkEmail(String email) {
        String trimmed = email.trim();
        if (trimmed.isEmpty()) {
            return ValidationError.REQUIRED;
        }
        return EMAIL.matcher(trimmed).matches() ? null : ValidationError.INVALID_EMAIL;
    }
}
