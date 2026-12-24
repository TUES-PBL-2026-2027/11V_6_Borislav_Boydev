package tues.sipy.app.ui.common;

import androidx.annotation.NonNull;

import com.google.android.material.textfield.TextInputEditText;

import java.util.Locale;

public final class Texts {

    private Texts() {
    }

    @NonNull
    public static String of(@NonNull TextInputEditText input) {
        CharSequence text = input.getText();
        return text == null ? "" : text.toString();
    }

    @NonNull
    public static String decimal(double value, int digits) {
        return String.format(Locale.ROOT, "%." + digits + "f", value);
    }
}
