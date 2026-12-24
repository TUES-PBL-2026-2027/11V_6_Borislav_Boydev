package tues.sipy.app.auth.validation;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.regex.Pattern;

public final class EmailPasswordValidator implements CredentialsValidator {

    public static final int MIN_PASSWORD_LENGTH = 8;

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$");

    @NonNull
    @Override
    public ValidationResult validateSignIn(@NonNull String email, @NonNull String password) {
        return new ValidationResult(checkEmail(email), password.isEmpty() ? ValidationError.REQUIRED : null, null);
    }

    @NonNull
    @Override
    public ValidationResult validateSignUp(@NonNull String email, @NonNull String password,
                                           @NonNull String confirmation) {
        return new ValidationResult(checkEmail(email), checkNewPassword(password),
                checkConfirmation(password, confirmation));
    }

    @Nullable
    private static ValidationError checkEmail(String email) {
        String trimmed = email.trim();
        if (trimmed.isEmpty()) {
            return ValidationError.REQUIRED;
        }
        return EMAIL.matcher(trimmed).matches() ? null : ValidationError.INVALID_EMAIL;
    }

    @Nullable
    private static ValidationError checkNewPassword(String password) {
        if (password.isEmpty()) {
            return ValidationError.REQUIRED;
        }
        return password.length() < MIN_PASSWORD_LENGTH ? ValidationError.PASSWORD_TOO_SHORT : null;
    }

    @Nullable
    private static ValidationError checkConfirmation(String password, String confirmation) {
        if (confirmation.isEmpty()) {
            return ValidationError.REQUIRED;
        }
        return confirmation.equals(password) ? null : ValidationError.PASSWORDS_DONT_MATCH;
    }
}
