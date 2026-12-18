package com.example.myapplication.ui.common;

import androidx.annotation.NonNull;

import com.google.android.material.textfield.TextInputEditText;

import java.util.Locale;

/** Small text helpers shared by the screens. */
public final class Texts {

    private Texts() {
    }

    @NonNull
    public static String of(@NonNull TextInputEditText input) {
        CharSequence text = input.getText();
        return text == null ? "" : text.toString();
    }

    /** "24.0" for temperatures, "62" for humidity, as the design shows them. */
    @NonNull
    public static String decimal(double value, int digits) {
        return String.format(Locale.ROOT, "%." + digits + "f", value);
    }
}
