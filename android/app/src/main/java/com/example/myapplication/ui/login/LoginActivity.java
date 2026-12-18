package com.example.myapplication.ui.login;

import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.AppContainer;
import com.example.myapplication.R;
import com.example.myapplication.auth.AuthFailure;
import com.example.myapplication.auth.validation.ValidationResult;
import com.example.myapplication.ui.button.Loadable;
import com.example.myapplication.ui.click.DebouncedClickListener;
import com.example.myapplication.ui.common.ErrorMessages;
import com.example.myapplication.ui.common.Texts;
import com.example.myapplication.ui.common.WindowInsets;
import com.example.myapplication.ui.main.MainActivity;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Screen 1 · Вход. */
public final class LoginActivity extends AppCompatActivity implements LoginContract.View {

    private LoginContract.Presenter presenter;
    private ErrorMessages messages;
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
        WindowInsets.padForSystemBars(root);
        messages = new ErrorMessages(this);
        presenter = AppContainer.from(this).newLoginPresenter();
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

    private boolean submitFromKeyboard() {
        if (!submitLoading.isLoading()) {
            submit();
        }
        return true;
    }

    private void submit() {
        presenter.onSubmitClicked(Texts.of(emailInput), Texts.of(passwordInput), Texts.of(confirmInput));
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
        emailLayout.setError(messages.of(result.email()));
        passwordLayout.setError(messages.of(result.password()));
        confirmLayout.setError(messages.of(result.confirmation()));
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
        Snackbar.make(root, messages.of(failure), Snackbar.LENGTH_LONG).show();
    }

    @Override
    public void navigateAfterAuth(@NonNull AuthMode completedMode) {
        startActivity(MainActivity.fresh(this));
        finish();
    }
}
