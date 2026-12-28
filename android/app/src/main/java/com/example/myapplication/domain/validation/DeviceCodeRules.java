package tues.sipy.app.domain.validation;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Locale;
import java.util.regex.Pattern;

public final class DeviceCodeRules {

    public static final String FORMAT = "SIPY-XXXX-XXXX";

    private static final Pattern CODE = Pattern.compile("^SIPY-[A-Z0-9]{4}-[A-Z0-9]{4}$");

    private DeviceCodeRules() {
    }

    @NonNull
    public static String normalize(@NonNull String input) {
        return input.trim().toUpperCase(Locale.ROOT);
    }

    @Nullable
    public static InputError check(@NonNull String normalizedCode) {
        if (normalizedCode.isEmpty()) {
            return InputError.REQUIRED;
        }
        return CODE.matcher(normalizedCode).matches() ? null : InputError.INVALID_FORMAT;
    }
}
