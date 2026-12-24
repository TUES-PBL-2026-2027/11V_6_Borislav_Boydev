package tues.sipy.app.ui.login;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import tues.sipy.app.AppContainer;
import tues.sipy.app.R;
import tues.sipy.app.auth.AuthFailure;
import tues.sipy.app.auth.validation.ValidationResult;
import tues.sipy.app.ui.button.Loadable;
import tues.sipy.app.ui.click.DebouncedClickListener;
import tues.sipy.app.ui.common.ErrorMessages;
import tues.sipy.app.ui.common.KeyboardAvoidance;
import tues.sipy.app.ui.common.Texts;
import tues.sipy.app.ui.common.WindowInsets;
import tues.sipy.app.ui.device.AddDeviceActivity;
import tues.sipy.app.ui.main.MainActivity;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public final class LoginActivity extends AppCompatActivity implements LoginContract.View {

    @Nullable private LoginContract.Presenter presenter;
    private ErrorMessages messages;
    private ScrollView root;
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

    @NonNull
    public static Intent fresh(@NonNull Context context) {
        return new Intent(context, LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (AppContainer.from(this).currentUser().userId() != null) {
            startActivity(MainActivity.fresh(this));
            finish();
            return;
        }
        WindowInsets.drawBehindSystemBars(this);
        setContentView(R.layout.activity_login);
        bindViews();
        KeyboardAvoidance.install(root, submitButton);
        messages = new ErrorMessages(this);
        presenter = AppContainer.from(this).newLoginPresenter();
        submitButton.setOnClickListener(DebouncedClickListener.wrap(v -> submit()));
        switchModeButton.setOnClickListener(v -> presenter.onSwitchModeClicked());
        passwordInput.setOnEditorActionListener((v, actionId, event) ->
                actionId != EditorInfo.IME_ACTION_NEXT && submitFromKeyboard());
        confirmInput.setOnEditorActionListener((v, actionId, event) -> submitFromKeyboard());
        presenter.attach(this);
    }

    @Override
    protected void onDestroy() {
        if (presenter != null) {
            presenter.detach();
        }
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
        submitLoading = (Loadable) submitButton;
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
        KeyboardAvoidance.hideKeyboard(root);
        presenter.onSubmitClicked(Texts.of(emailInput), Texts.of(passwordInput), Texts.of(confirmInput));
    }

    @Override
    public void renderMode(@NonNull AuthMode mode) {
        boolean signUp = mode == AuthMode.SIGN_UP;
        confirmLayout.setVisibility(signUp ? View.VISIBLE : View.GONE);
        passwordInput.setImeOptions(signUp ? EditorInfo.IME_ACTION_NEXT : EditorInfo.IME_ACTION_DONE);
        getSystemService(InputMethodManager.class).restartInput(passwordInput);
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
        Intent main = MainActivity.fresh(this);
        if (completedMode == AuthMode.SIGN_UP) {
            startActivities(new Intent[]{main, new Intent(this, AddDeviceActivity.class)});
        } else {
            startActivity(main);
        }
        finish();
    }
}
