package tues.sipy.app.ui.common;

import android.annotation.SuppressLint;
import android.graphics.Rect;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ScrollView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsAnimationCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.textfield.TextInputLayout;

import java.util.List;

public final class KeyboardAvoidance {

    private static final int INSET_TYPES = WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime();
    private static final int MARGIN_DP = 12;

    private final ScrollView form;
    private final View mainButton;
    private final int margin;
    @Nullable private WindowInsetsAnimationCompat keyboardAnimation;
    private boolean keyboardVisible;
    private boolean revealAfterLayout;

    private KeyboardAvoidance(ScrollView form, View mainButton) {
        this.form = form;
        this.mainButton = mainButton;
        margin = Math.round(MARGIN_DP * form.getResources().getDisplayMetrics().density);
    }

    public static void install(@NonNull ScrollView form, @NonNull View mainButton) {
        form.setSmoothScrollingEnabled(false);
        KeyboardAvoidance avoidance = new KeyboardAvoidance(form, mainButton);
        avoidance.followInsets();
        avoidance.followFocus();
        avoidance.closeOnTapOutside();
    }

    public static void submitOnDone(@NonNull EditText field, @NonNull View button) {
        field.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_DONE) {
                return false;
            }
            if (button.isEnabled()) {
                button.performClick();
            }
            return true;
        });
    }

    public static void hideKeyboard(@NonNull View view) {
        InputMethodManager keyboard = view.getContext().getSystemService(InputMethodManager.class);
        keyboard.hideSoftInputFromWindow(view.getWindowToken(), 0);
    }

    private void followInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(form, (v, insets) -> {
            keyboardVisible = insets.isVisible(WindowInsetsCompat.Type.ime());
            if (keyboardAnimation == null) {
                shrink(insets);
            }
            return insets;
        });
        ViewCompat.setWindowInsetsAnimationCallback(form, new WindowInsetsAnimationCompat.Callback(
                WindowInsetsAnimationCompat.Callback.DISPATCH_MODE_STOP) {
            @Override
            public void onPrepare(@NonNull WindowInsetsAnimationCompat animation) {
                if ((animation.getTypeMask() & WindowInsetsCompat.Type.ime()) != 0) {
                    keyboardAnimation = animation;
                }
            }

            @NonNull
            @Override
            public WindowInsetsCompat onProgress(@NonNull WindowInsetsCompat insets,
                    @NonNull List<WindowInsetsAnimationCompat> running) {
                if (keyboardAnimation != null) {
                    shrink(insets);
                }
                return insets;
            }

            @Override
            public void onEnd(@NonNull WindowInsetsAnimationCompat animation) {
                if (animation == keyboardAnimation) {
                    keyboardAnimation = null;
                    ViewCompat.requestApplyInsets(form);
                }
            }
        });
        form.addOnLayoutChangeListener((v, l, t, r, b, oldL, oldT, oldR, oldB) -> {
            if (revealAfterLayout) {
                revealAfterLayout = false;
                reveal(false);
            }
        });
    }

    private void shrink(WindowInsetsCompat insets) {
        Insets taken = insets.getInsets(INSET_TYPES);
        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) form.getLayoutParams();
        if (taken.equals(Insets.of(params.leftMargin, params.topMargin, params.rightMargin, params.bottomMargin))) {
            return;
        }
        params.setMargins(taken.left, taken.top, taken.right, taken.bottom);
        revealAfterLayout = true;
        form.setLayoutParams(params);
    }

    private void followFocus() {
        View.OnAttachStateChangeListener whileAttached = new View.OnAttachStateChangeListener() {
            private final ViewTreeObserver.OnGlobalFocusChangeListener onFocus =
                    (before, now) -> form.post(() -> reveal(true));

            @Override
            public void onViewAttachedToWindow(@NonNull View v) {
                v.getViewTreeObserver().addOnGlobalFocusChangeListener(onFocus);
            }

            @Override
            public void onViewDetachedFromWindow(@NonNull View v) {
                v.getViewTreeObserver().removeOnGlobalFocusChangeListener(onFocus);
            }
        };
        form.addOnAttachStateChangeListener(whileAttached);
    }

    private void reveal(boolean smooth) {
        View focused = form.findFocus();
        if (!keyboardVisible || !(focused instanceof EditText)) {
            return;
        }
        Rect field = boundsInForm(withLabelAndError(focused));
        int visibleHeight = form.getHeight();
        int highest = field.top - margin;
        int lowest = field.bottom + margin - visibleHeight;
        if (mainButton.isShown()) {
            int withButton = boundsInForm(mainButton).bottom + margin - visibleHeight;
            if (withButton <= highest) {
                lowest = Math.max(lowest, withButton);
            }
        }
        int target = Math.max(0, Math.min(Math.max(form.getScrollY(), lowest), highest));
        if (target == form.getScrollY()) {
            return;
        }
        if (smooth) {
            form.smoothScrollTo(0, target);
        } else {
            form.scrollTo(0, target);
        }
    }

    private Rect boundsInForm(View view) {
        Rect bounds = new Rect(0, 0, view.getWidth(), view.getHeight());
        form.offsetDescendantRectToMyCoords(view, bounds);
        return bounds;
    }

    private static View withLabelAndError(View field) {
        for (ViewParent parent = field.getParent(); parent instanceof View; parent = parent.getParent()) {
            if (parent instanceof TextInputLayout) {
                return (View) parent;
            }
        }
        return field;
    }

    @SuppressLint("ClickableViewAccessibility")
    private void closeOnTapOutside() {
        GestureDetector taps = new GestureDetector(form.getContext(), new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onSingleTapUp(@NonNull MotionEvent event) {
                View focused = form.findFocus();
                if (focused instanceof EditText) {
                    hideKeyboard(focused);
                    focused.clearFocus();
                }
                return false;
            }
        });
        form.setOnTouchListener((v, event) -> {
            taps.onTouchEvent(event);
            return false;
        });
    }
}
