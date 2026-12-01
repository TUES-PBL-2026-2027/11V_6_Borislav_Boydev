package com.example.myapplication.ui.login;

import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.myapplication.R;
import com.example.myapplication.SipyApplication;
import com.example.myapplication.auth.AuthFailure;
import com.example.myapplication.auth.validation.EmailPasswordValidator;
import com.example.myapplication.auth.validation.ValidationError;
import com.example.myapplication.auth.validation.ValidationResult;
import com.example.myapplication.ui.button.Loadable;
import com.example.myapplication.ui.click.DebouncedClickListener;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public final class LoginActivity extends AppCompatActivity implements LoginContract.View {
    private LoginContract.Presenter presenter;
    private View root;
    private TextInputLayout emailLayout;
    private TextInputLayout passwordLayout;
    private TextInputLayout confirmLayout;
    private TextInputEditText emailInput;
    private TextInputEditText passwordInput;
    private TextInputEditText confirmInput;
    private Loadable submitLoading;
    private TextView submitButton;
    private TextView switchModeHint;
    private TextView switchModeButton;
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);
        bindViews();
        applySystemBarInsets();
        presenter = ((SipyApplication) getApplication()).container().newLoginPresenter();
        submitButton.setOnClickListener(DebouncedClickListener.wrap(v -> submit()));
        switchModeButton.setOnClickListener(v -> presenter.onSwitchModeClicked());
        passwordInput.setOnEditorActionListener((v, actionId, event) -> submitFromKeyboard());
        confirmInput.setOnEditorActionListener((v, actionId, event) -> submitFromKeyboard());
        presenter.attach(this);
    }
    @Override
    protected void onDestroy() {
        presenter.detach();
        super.onDestroy();
    }
    private void bindViews() {
        root = findViewById(R.id.login_root);
        emailLayout = findViewById(R.id.email_layout);
        passwordLayout = findViewById(R.id.password_layout);
        confirmLayout = findViewById(R.id.confirm_layout);
        emailInput = findViewById(R.id.email_input);
        passwordInput = findViewById(R.id.password_input);
        confirmInput = findViewById(R.id.confirm_input);
        submitButton = findViewById(R.id.submit_button);
        submitLoading = (Loadable) submitButton; // same view, seen only through its Loadable role
        switchModeHint = findViewById(R.id.switch_mode_hint);
        switchModeButton = findViewById(R.id.switch_mode_button);
    }
    private void applySystemBarInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
    }
    private boolean submitFromKeyboard() {
        if (!submitLoading.isLoading()) {
            submit();
        }
        return true;
    }
    private void submit() {
        presenter.onSubmitClicked(textOf(emailInput), textOf(passwordInput), textOf(confirmInput));
    }
    @NonNull
    private static String textOf(@NonNull TextInputEditText input) {
        CharSequence text = input.getText();
        return text == null ? "" : text.toString();
    }
    @Override
    public void renderMode(@NonNull AuthMode mode) {
        boolean signUp = mode == AuthMode.SIGN_UP;
        confirmLayout.setVisibility(signUp ? View.VISIBLE : View.GONE);
        passwordInput.setImeOptions(signUp ? EditorInfo.IME_ACTION_NEXT : EditorInfo.IME_ACTION_DONE);
        submitButton.setText(signUp ? R.string.login_action_sign_up : R.string.login_action_sign_in);
        switchModeHint.setText(signUp ? R.string.login_hint_has_account : R.string.login_hint_no_account);
        switchModeButton.setText(signUp ? R.string.login_action_sign_in : R.string.login_action_sign_up);
    }
    @Override
    public void showFieldErrors(@NonNull ValidationResult result) {
        emailLayout.setError(messageFor(result.email()));
        passwordLayout.setError(messageFor(result.password()));
        confirmLayout.setError(messageFor(result.confirmation()));
    }
    @Override
    public void clearFieldErrors() {
        emailLayout.setError(null);
        passwordLayout.setError(null);
        confirmLayout.setError(null);
    }
    @Override
    public void setLoading(boolean loading) {
        submitLoading.setLoading(loading);
        emailLayout.setEnabled(!loading);
        passwordLayout.setEnabled(!loading);
        confirmLayout.setEnabled(!loading);
        switchModeButton.setEnabled(!loading);
    }
    @Override
    public void showAuthFailure(@NonNull AuthFailure failure) {
        Snackbar.make(root, messageFor(failure), Snackbar.LENGTH_LONG).show();
    }
    @Override
    public void navigateAfterAuth(@NonNull AuthMode completedMode) {
        @StringRes int screen = completedMode == AuthMode.SIGN_IN ? R.string.screen_home : R.string.screen_add_device;
        Snackbar.make(root, getString(R.string.todo_screen_not_ready, getString(screen)), Snackbar.LENGTH_LONG).show();
    }
    @Nullable
    private String messageFor(@Nullable ValidationError error) {
        if (error == null) {
            return null;
        }
        switch (error) {
            case REQUIRED:
                return getString(R.string.error_required);
            case INVALID_EMAIL:
                return getString(R.string.error_invalid_email);
            case PASSWORD_TOO_SHORT:
                return getString(R.string.error_password_too_short, EmailPasswordValidator.MIN_PASSWORD_LENGTH);
            case PASSWORDS_DONT_MATCH:
                return getString(R.string.error_passwords_mismatch);
            default:
                throw new IllegalArgumentException("Unhandled " + error);
        }
    }
    @StringRes
    private static int messageFor(@NonNull AuthFailure failure) {
        switch (failure) {
            case INVALID_CREDENTIALS:
                return R.string.auth_error_invalid_credentials;
            case ACCOUNT_EXISTS:
                return R.string.auth_error_account_exists;
            case NETWORK:
                return R.string.auth_error_network;
            default:
                return R.string.auth_error_unknown;
        }
    }
}
