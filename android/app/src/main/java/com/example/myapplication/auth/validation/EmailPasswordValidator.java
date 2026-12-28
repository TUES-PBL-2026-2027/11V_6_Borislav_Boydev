package tues.sipy.app.auth.validation;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.regex.Pattern;

public final class EmailPasswordValidator implements CredentialsValidator {

    public static final int MIN_PASSWORD_LENGTH = 8;
    public static final int CODE_LENGTH = 6;

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$");
    private static final Pattern UPPER = Pattern.compile("[A-Z]");
    private static final Pattern LOWER = Pattern.compile("[a-z]");
    private static final Pattern DIGIT = Pattern.compile("[0-9]");
    private static final Pattern SYMBOL = Pattern.compile("[^A-Za-z0-9\\s]");
    private static final Pattern CODE = Pattern.compile("^[0-9]{" + CODE_LENGTH + "}$");

    @NonNull
    @Override
    public ValidationResult validateSignIn(@NonNull String email, @NonNull String password) {
        return new ValidationResult(checkEmail(email), password.isEmpty() ? ValidationError.REQUIRED : null, null);
    }

    @NonNull
    @Override
    public ValidationResult validateSignUp(@NonNull String email, @NonNull String password, @NonNull String repeat) {
        return new ValidationResult(checkEmail(email), checkNewPassword(password), checkRepeat(password, repeat));
    }

    @Nullable
    @Override
    public ValidationError validateCode(@NonNull String code) {
        String trimmed = code.trim();
        if (trimmed.isEmpty()) {
            return ValidationError.REQUIRED;
        }
        return CODE.matcher(trimmed).matches() ? null : ValidationError.INVALID_CODE;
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
        boolean strong = password.length() >= MIN_PASSWORD_LENGTH
                && UPPER.matcher(password).find()
                && LOWER.matcher(password).find()
                && DIGIT.matcher(password).find()
                && SYMBOL.matcher(password).find();
        return strong ? null : ValidationError.WEAK_PASSWORD;
    }

    @Nullable
    private static ValidationError checkRepeat(String password, String repeat) {
        if (repeat.isEmpty()) {
            return ValidationError.REQUIRED;
        }
        return repeat.equals(password) ? null : ValidationError.PASSWORDS_MISMATCH;
    }
}
