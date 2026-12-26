package tues.sipy.app.ui.settings;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import tues.sipy.app.AppContainer;
import tues.sipy.app.R;
import tues.sipy.app.data.DataError;
import tues.sipy.app.domain.device.Device;
import tues.sipy.app.domain.validation.InputError;
import tues.sipy.app.ui.click.DebouncedClickListener;
import tues.sipy.app.ui.common.ErrorMessages;
import tues.sipy.app.ui.common.KeyboardAvoidance;
import tues.sipy.app.ui.common.PresenterHolder;
import tues.sipy.app.ui.common.SignedIn;
import tues.sipy.app.ui.common.Texts;
import tues.sipy.app.ui.common.WindowInsets;
import tues.sipy.app.ui.device.AddDeviceActivity;
import tues.sipy.app.ui.login.LoginActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public final class SettingsActivity extends AppCompatActivity implements SettingsView {

    @Nullable private SettingsPresenter presenter;
    private ErrorMessages messages;
    private ScrollView root;
    private TextView email;
    private View deviceCard;
    private TextView deviceId;
    private TextInputLayout nameLayout;
    private TextInputEditText nameInput;
    private View renameButton;
    private View removeButton;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!SignedIn.orGoToLogin(this)) {
            return;
        }
        WindowInsets.drawBehindSystemBars(this);
        setContentView(R.layout.activity_settings);
        root = findViewById(R.id.settings_root);
        messages = new ErrorMessages(this);
        email = findViewById(R.id.account_email);
        deviceCard = findViewById(R.id.device_card);
        deviceId = findViewById(R.id.device_id);
        nameLayout = findViewById(R.id.name_layout);
        nameInput = findViewById(R.id.name_input);
        renameButton = findViewById(R.id.rename_button);
        KeyboardAvoidance.install(root, renameButton);
        removeButton = findViewById(R.id.remove_button);
        SettingsPresenter shown = PresenterHolder.get(this, SettingsPresenter.class,
                () -> AppContainer.from(this).newSettingsPresenter());
        presenter = shown;
        findViewById(R.id.back_button).setOnClickListener(v -> finish());
        renameButton.setOnClickListener(DebouncedClickListener.wrap(v -> {
            KeyboardAvoidance.hideKeyboard(root);
            shown.onRenameClicked(Texts.of(nameInput));
        }));
        KeyboardAvoidance.submitOnDone(nameInput, renameButton);
        removeButton.setOnClickListener(DebouncedClickListener.wrap(v -> confirmRemove(shown)));
        findViewById(R.id.add_device_button).setOnClickListener(DebouncedClickListener.wrap(v -> {
            startActivity(new Intent(this, AddDeviceActivity.class));
            finish();
        }));
        findViewById(R.id.sign_out_button).setOnClickListener(DebouncedClickListener.wrap(
                v -> shown.onSignOutClicked()));
        shown.attach(this);
    }

    @Override
    protected void onDestroy() {
        if (presenter != null) {
            presenter.detach();
        }
        super.onDestroy();
    }

    private void confirmRemove(SettingsPresenter shown) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.device_remove_question)
                .setMessage(R.string.device_remove_explanation)
                .setNegativeButton(R.string.action_back, null)
                .setPositiveButton(R.string.action_remove, (dialog, which) -> shown.onRemoveConfirmed())
                .show();
    }

    @Override
    public void showAccount(@NonNull String address) {
        email.setText(address);
    }

    @Override
    public void showDevice(@Nullable Device device) {
        deviceCard.setVisibility(device == null ? View.GONE : View.VISIBLE);
        if (device != null) {
            deviceId.setText(device.id());
            nameInput.setText(device.name());
        }
    }

    @Override
    public void showNameError(@Nullable InputError error) {
        nameLayout.setError(messages.of(error));
    }

    @Override
    public void setBusy(boolean busy) {
        nameLayout.setEnabled(!busy);
        renameButton.setEnabled(!busy);
        removeButton.setEnabled(!busy);
    }

    @Override
    public void showRenamed() {
        Snackbar.make(root, R.string.device_renamed, Snackbar.LENGTH_SHORT).show();
    }

    @Override
    public void showMessage(@NonNull DataError error) {
        Snackbar.make(root, messages.of(error), Snackbar.LENGTH_LONG).show();
    }

    @Override
    public void goToLogin() {
        startActivity(LoginActivity.fresh(this));
        finish();
    }
}
