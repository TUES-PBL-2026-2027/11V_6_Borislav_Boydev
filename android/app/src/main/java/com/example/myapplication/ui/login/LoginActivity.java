package tues.sipy.app.ui.login;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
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
import tues.sipy.app.ui.main.MainActivity;
import tues.sipy.app.ui.signup.ConfirmSignUpActivity;
import tues.sipy.app.ui.signup.SignUpActivity;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public final class LoginActivity extends AppCompatActivity implements LoginContract.View {

    private static final String EXTRA_CONFIRMED_EMAIL = "confirmed_email";

    @Nullable private LoginContract.Presenter presenter;
    private ErrorMessages messages;
    private ScrollView root;
    private TextInputLayout emailLayout;
    private TextInputLayout passwordLayout;
    private TextInputEditText emailInput;
    private TextInputEditText passwordInput;
    private Loadable submitLoading;
    private TextView submitButton;

    @NonNull
    public static Intent fresh(@NonNull Context context) {
        return new Intent(context, LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
    }

    @NonNull
    public static Intent afterConfirmation(@NonNull Context context, @NonNull String email) {
        return fresh(context).putExtra(EXTRA_CONFIRMED_EMAIL, email);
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
        passwordInput.setOnEditorActionListener((v, actionId, event) -> submitFromKeyboard());
        findViewById(R.id.sign_up_link).setOnClickListener(v -> startActivity(SignUpActivity.intent(this)));
        presenter.attach(this);
        if (savedInstanceState == null) {
            showConfirmedAccount(getIntent().getStringExtra(EXTRA_CONFIRMED_EMAIL));
        }
    }

    private void showConfirmedAccount(@Nullable String email) {
        if (email == null) {
            return;
        }
        emailInput.setText(email);
        passwordInput.requestFocus();
        Snackbar.make(root, R.string.login_account_confirmed, Snackbar.LENGTH_LONG).show();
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
        emailInput = findViewById(R.id.email_input);
        passwordInput = findViewById(R.id.password_input);
        submitButton = findViewById(R.id.submit_button);
        submitLoading = (Loadable) submitButton;
    }

    private boolean submitFromKeyboard() {
        if (!submitLoading.isLoading()) {
            submit();
        }
        return true;
    }

    private void submit() {
        KeyboardAvoidance.hideKeyboard(root);
        presenter.onSubmitClicked(Texts.of(emailInput), Texts.of(passwordInput));
    }

    @Override
    public void showFieldErrors(@NonNull ValidationResult result) {
        emailLayout.setError(messages.of(result.email()));
        passwordLayout.setError(messages.of(result.password()));
    }

    @Override
    public void clearFieldErrors() {
        emailLayout.setError(null);
        passwordLayout.setError(null);
    }

    @Override
    public void setLoading(boolean loading) {
        submitLoading.setLoading(loading);
        emailLayout.setEnabled(!loading);
        passwordLayout.setEnabled(!loading);
    }

    @Override
    public void showAuthFailure(@NonNull AuthFailure failure) {
        Snackbar.make(root, messages.of(failure), Snackbar.LENGTH_LONG).show();
    }

    @Override
    public void navigateAfterSignIn() {
        startActivity(MainActivity.fresh(this));
        finish();
    }

    @Override
    public void navigateToConfirm(@NonNull String email) {
        startActivity(ConfirmSignUpActivity.intent(this, email));
    }
}
