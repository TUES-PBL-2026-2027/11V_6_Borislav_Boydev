package com.example.myapplication.ui.common;

import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/** Edge-to-edge helpers: keep content clear of the status bar, navigation bar and keyboard. */
public final class WindowInsets {

    private WindowInsets() {
    }

    /** Pads {@code root} by the system bars and the keyboard. */
    public static void padForSystemBars(@NonNull View root) {
        pad(root, WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
    }

    /** Pads {@code view} by the status bar only, for screens whose bottom bar handles the rest. */
    public static void padForStatusBar(@NonNull View view) {
        pad(view, WindowInsetsCompat.Type.statusBars());
    }

    private static void pad(View view, int types) {
        int left = view.getPaddingLeft();
        int top = view.getPaddingTop();
        int right = view.getPaddingRight();
        int bottom = view.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets bars = insets.getInsets(types);
            v.setPadding(left + bars.left, top + bars.top, right + bars.right, bottom + bars.bottom);
            return insets;
        });
    }
}
