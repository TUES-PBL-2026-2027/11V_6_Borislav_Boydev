package tues.sipy.app.ui.device;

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
import tues.sipy.app.data.DataError;
import tues.sipy.app.domain.validation.DeviceCodeRules;
import tues.sipy.app.domain.validation.InputError;
import tues.sipy.app.ui.button.Loadable;
import tues.sipy.app.ui.click.DebouncedClickListener;
import tues.sipy.app.ui.common.ErrorMessages;
import tues.sipy.app.ui.common.KeyboardAvoidance;
import tues.sipy.app.ui.common.PresenterHolder;
import tues.sipy.app.ui.common.SignedIn;
import tues.sipy.app.ui.common.Texts;
import tues.sipy.app.ui.common.WindowInsets;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public final class AddDeviceActivity extends AppCompatActivity implements AddDeviceView {

    @Nullable private AddDevicePresenter presenter;
    private ErrorMessages messages;
    private ScrollView root;
    private TextInputLayout codeLayout;
    private TextInputEditText codeInput;
    private TextView submitButton;
    private Loadable submitLoading;

    @NonNull
    public static Intent intent(@NonNull Context context) {
        return new Intent(context, AddDeviceActivity.class);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!SignedIn.orGoToLogin(this)) {
            return;
        }
        WindowInsets.drawBehindSystemBars(this);
        setContentView(R.layout.activity_add_device);
        root = findViewById(R.id.add_device_root);
        codeLayout = findViewById(R.id.code_layout);
        codeInput = findViewById(R.id.code_input);
        submitButton = findViewById(R.id.add_button);
        submitLoading = (Loadable) submitButton;
        KeyboardAvoidance.install(root, submitButton);
        messages = new ErrorMessages(this);
        AddDevicePresenter shown = PresenterHolder.get(this, AddDevicePresenter.class,
                () -> AppContainer.from(this).newAddDevicePresenter());
        presenter = shown;
        findViewById(R.id.back_button).setOnClickListener(v -> finish());
        submitButton.setOnClickListener(DebouncedClickListener.wrap(v -> submit(shown)));
        codeInput.setOnEditorActionListener((v, actionId, event) -> {
            if (!submitLoading.isLoading()) {
                submit(shown);
            }
            return true;
        });
        shown.attach(this);
    }

    @Override
    protected void onDestroy() {
        if (presenter != null) {
            presenter.detach();
        }
        super.onDestroy();
    }

    private void submit(AddDevicePresenter shown) {
        KeyboardAvoidance.hideKeyboard(root);
        shown.onSubmitClicked(Texts.of(codeInput));
    }

    @Override
    public void showCodeError(@Nullable InputError error) {
        codeLayout.setError(error == InputError.INVALID_FORMAT
                ? getString(R.string.add_device_code_format, DeviceCodeRules.FORMAT)
                : messages.of(error));
    }

    @Override
    public void showClaimError(@NonNull DataError error) {
        if (error.kind() == DataError.Kind.NETWORK) {
            Snackbar.make(root, messages.of(error), Snackbar.LENGTH_LONG).show();
        } else {
            codeLayout.setError(messages.of(error));
        }
    }

    @Override
    public void setLoading(boolean loading) {
        submitLoading.setLoading(loading);
        codeLayout.setEnabled(!loading);
    }

    @Override
    public void finishAdded() {
        finish();
    }
}
