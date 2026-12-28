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
import tues.sipy.app.auth.validation.EmailPasswordValidator;
import tues.sipy.app.auth.validation.ValidationError;
import tues.sipy.app.ui.button.Loadable;
import tues.sipy.app.ui.click.DebouncedClickListener;
import tues.sipy.app.ui.common.ErrorMessages;
import tues.sipy.app.ui.common.KeyboardAvoidance;
import tues.sipy.app.ui.common.Texts;
import tues.sipy.app.ui.common.WindowInsets;
import tues.sipy.app.ui.login.LoginActivity;
import tues.sipy.app.ui.main.MainActivity;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public final class ConfirmSignUpActivity extends AppCompatActivity implements ConfirmSignUpContract.View {

    private static final String EXTRA_EMAIL = "email";

    @Nullable private ConfirmSignUpContract.Presenter presenter;
    private ErrorMessages messages;
    private ScrollView root;
    private TextView message;
    private TextInputLayout codeLayout;
    private TextInputEditText codeInput;
    private Loadable confirmLoading;
    private TextView confirmButton;
    private TextView resendButton;

    @NonNull
    public static Intent intent(@NonNull Context context, @NonNull String email) {
        return new Intent(context, ConfirmSignUpActivity.class).putExtra(EXTRA_EMAIL, email);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String email = getIntent().getStringExtra(EXTRA_EMAIL);
        if (email == null) {
            finish();
            return;
        }
        WindowInsets.drawBehindSystemBars(this);
        setContentView(R.layout.activity_confirm_sign_up);
        bindViews();
        KeyboardAvoidance.install(root, confirmButton);
        messages = new ErrorMessages(this);
        presenter = AppContainer.from(this).newConfirmSignUpPresenter(email);
        ConfirmSignUpContract.Presenter shown = presenter;
        findViewById(R.id.back_button).setOnClickListener(v -> finish());
        confirmButton.setOnClickListener(DebouncedClickListener.wrap(v -> confirm()));
        resendButton.setOnClickListener(DebouncedClickListener.wrap(v -> shown.onResendClicked()));
        codeInput.setOnEditorActionListener((v, actionId, event) -> confirmFromKeyboard());
        shown.attach(this);
    }

    @Override
    protected void onDestroy() {
        if (presenter != null) {
            presenter.detach();
        }
        super.onDestroy();
    }

    private void bindViews() {
        root = findViewById(R.id.confirm_root);
        message = findViewById(R.id.confirm_message);
        codeLayout = findViewById(R.id.code_layout);
        codeInput = findViewById(R.id.code_input);
        confirmButton = findViewById(R.id.confirm_button);
        confirmLoading = (Loadable) confirmButton;
        resendButton = findViewById(R.id.resend_button);
    }

    private boolean confirmFromKeyboard() {
        if (!confirmLoading.isLoading()) {
            confirm();
        }
        return true;
    }

    private void confirm() {
        KeyboardAvoidance.hideKeyboard(root);
        presenter.onConfirmClicked(Texts.of(codeInput));
    }

    @Override
    public void showEmail(@NonNull String email) {
        message.setText(getString(R.string.confirm_message, EmailPasswordValidator.CODE_LENGTH, email));
    }

    @Override
    public void showCodeError(@NonNull ValidationError error) {
        codeLayout.setError(messages.of(error));
    }

    @Override
    public void showCodeFailure(@NonNull AuthFailure failure) {
        codeLayout.setError(messages.of(failure));
    }

    @Override
    public void clearCodeError() {
        codeLayout.setError(null);
    }

    @Override
    public void setConfirmLoading(boolean loading) {
        confirmLoading.setLoading(loading);
        codeLayout.setEnabled(!loading);
    }

    @Override
    public void setResendLoading(boolean loading) {
        resendButton.setEnabled(!loading);
        resendButton.setText(loading ? R.string.confirm_resending : R.string.confirm_resend);
    }

    @Override
    public void showCodeResent() {
        Snackbar.make(root, R.string.confirm_code_resent, Snackbar.LENGTH_LONG).show();
    }

    @Override
    public void navigateAfterSignIn() {
        startActivity(MainActivity.fresh(this));
        finish();
    }

    @Override
    public void navigateToSignIn(@NonNull String email) {
        startActivity(LoginActivity.afterConfirmation(this, email));
        finish();
    }
}
