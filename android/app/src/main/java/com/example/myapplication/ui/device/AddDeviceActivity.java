package tues.sipy.app.ui.device;

import android.os.Bundle;
import android.widget.ScrollView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import tues.sipy.app.AppContainer;
import tues.sipy.app.R;
import tues.sipy.app.data.DataError;
import tues.sipy.app.domain.validation.InputError;
import tues.sipy.app.ui.button.SipyPrimaryButton;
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
    private TextInputLayout nameLayout;
    private SipyPrimaryButton addButton;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!SignedIn.orGoToLogin(this)) {
            return;
        }
        WindowInsets.drawBehindSystemBars(this);
        setContentView(R.layout.activity_add_device);
        root = findViewById(R.id.add_device_root);
        messages = new ErrorMessages(this);
        codeLayout = findViewById(R.id.code_layout);
        nameLayout = findViewById(R.id.name_layout);
        addButton = findViewById(R.id.add_button);
        KeyboardAvoidance.install(root, addButton);
        TextInputEditText codeInput = findViewById(R.id.code_input);
        TextInputEditText nameInput = findViewById(R.id.name_input);
        AddDevicePresenter shown = PresenterHolder.get(this, AddDevicePresenter.class,
                () -> AppContainer.from(this).newAddDevicePresenter());
        presenter = shown;
        findViewById(R.id.back_button).setOnClickListener(v -> finish());
        addButton.setOnClickListener(DebouncedClickListener.wrap(v -> {
            KeyboardAvoidance.hideKeyboard(root);
            shown.onAddClicked(Texts.of(codeInput), Texts.of(nameInput));
        }));
        KeyboardAvoidance.submitOnDone(nameInput, addButton);
        shown.attach(this);
    }

    @Override
    protected void onDestroy() {
        if (presenter != null) {
            presenter.detach();
        }
        super.onDestroy();
    }

    @Override
    public void showFieldErrors(@Nullable InputError code, @Nullable InputError name) {
        codeLayout.setError(messages.of(code));
        nameLayout.setError(messages.of(name));
    }

    @Override
    public void showCodeRejected(@NonNull DataError error) {
        codeLayout.setError(messages.of(error));
    }

    @Override
    public void setLoading(boolean loading) {
        addButton.setLoading(loading);
        codeLayout.setEnabled(!loading);
        nameLayout.setEnabled(!loading);
    }

    @Override
    public void showMessage(@NonNull DataError error) {
        Snackbar.make(root, messages.of(error), Snackbar.LENGTH_LONG).show();
    }

    @Override
    public void close() {
        finish();
    }
}
