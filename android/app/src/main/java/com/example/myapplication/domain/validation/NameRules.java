package tues.sipy.app.domain.validation;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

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
