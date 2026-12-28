package tues.sipy.app.ui.signup;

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
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public final class SignUpActivity extends AppCompatActivity implements SignUpContract.View {

    @Nullable private SignUpContract.Presenter presenter;
    private ErrorMessages messages;
    private ScrollView root;
    private TextInputLayout emailLayout;
    private TextInputLayout passwordLayout;
    private TextInputLayout repeatLayout;
    private TextInputEditText emailInput;
    private TextInputEditText passwordInput;
    private TextInputEditText repeatInput;
    private Loadable submitLoading;
    private TextView submitButton;

    @NonNull
    public static Intent intent(@NonNull Context context) {
        return new Intent(context, SignUpActivity.class);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowInsets.drawBehindSystemBars(this);
        setContentView(R.layout.activity_sign_up);
        bindViews();
        KeyboardAvoidance.install(root, submitButton);
        messages = new ErrorMessages(this);
        presenter = AppContainer.from(this).newSignUpPresenter();
        findViewById(R.id.back_button).setOnClickListener(v -> finish());
        findViewById(R.id.sign_in_link).setOnClickListener(v -> finish());
        submitButton.setOnClickListener(DebouncedClickListener.wrap(v -> submit()));
        repeatInput.setOnEditorActionListener((v, actionId, event) -> submitFromKeyboard());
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
        root = findViewById(R.id.sign_up_root);
        emailLayout = findViewById(R.id.email_layout);
        passwordLayout = findViewById(R.id.password_layout);
        repeatLayout = findViewById(R.id.repeat_layout);
        emailInput = findViewById(R.id.email_input);
        passwordInput = findViewById(R.id.password_input);
        repeatInput = findViewById(R.id.repeat_input);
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
        presenter.onSubmitClicked(Texts.of(emailInput), Texts.of(passwordInput), Texts.of(repeatInput));
    }

    @Override
    public void showFieldErrors(@NonNull ValidationResult result) {
        emailLayout.setError(messages.of(result.email()));
        passwordLayout.setError(messages.of(result.password()));
        repeatLayout.setError(messages.of(result.repeat()));
    }

    @Override
    public void clearFieldErrors() {
        emailLayout.setError(null);
        passwordLayout.setError(null);
        repeatLayout.setError(null);
    }

    @Override
    public void showEmailFailure(@NonNull AuthFailure failure) {
        emailLayout.setError(messages.of(failure));
    }

    @Override
    public void showPasswordFailure(@NonNull AuthFailure failure) {
        passwordLayout.setError(messages.of(failure));
    }

    @Override
    public void showAuthFailure(@NonNull AuthFailure failure) {
        Snackbar.make(root, messages.of(failure), Snackbar.LENGTH_LONG).show();
    }

    @Override
    public void setLoading(boolean loading) {
        submitLoading.setLoading(loading);
        emailLayout.setEnabled(!loading);
        passwordLayout.setEnabled(!loading);
        repeatLayout.setEnabled(!loading);
    }

    @Override
    public void navigateToConfirm(@NonNull String email) {
        startActivity(ConfirmSignUpActivity.intent(this, email));
    }

    @Override
    public void navigateAfterSignIn() {
        startActivity(MainActivity.fresh(this));
        finish();
    }
}
