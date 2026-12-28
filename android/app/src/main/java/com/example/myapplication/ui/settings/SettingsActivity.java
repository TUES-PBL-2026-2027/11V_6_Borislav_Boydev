package tues.sipy.app.ui.settings;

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
import tues.sipy.app.ui.click.DebouncedClickListener;
import tues.sipy.app.ui.common.ErrorMessages;
import tues.sipy.app.ui.common.KeyboardAvoidance;
import tues.sipy.app.ui.common.PresenterHolder;
import tues.sipy.app.ui.common.SignedIn;
import tues.sipy.app.ui.common.WindowInsets;
import tues.sipy.app.ui.login.LoginActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

public final class SettingsActivity extends AppCompatActivity implements SettingsView {

    @Nullable private SettingsPresenter presenter;
    private ErrorMessages messages;
    private ScrollView root;
    private TextView email;
    private View deviceCard;
    private TextView deviceName;
    private TextView deviceCodename;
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
        View signOut = findViewById(R.id.sign_out_button);
        KeyboardAvoidance.install(root, signOut);
        messages = new ErrorMessages(this);
        email = findViewById(R.id.account_email);
        deviceCard = findViewById(R.id.device_card);
        deviceName = findViewById(R.id.device_name);
        deviceCodename = findViewById(R.id.device_id);
        removeButton = findViewById(R.id.remove_device_button);
        SettingsPresenter shown = PresenterHolder.get(this, SettingsPresenter.class,
                () -> AppContainer.from(this).newSettingsPresenter());
        presenter = shown;
        findViewById(R.id.back_button).setOnClickListener(v -> finish());
        signOut.setOnClickListener(DebouncedClickListener.wrap(
                v -> shown.onSignOutClicked()));
        removeButton.setOnClickListener(DebouncedClickListener.wrap(v -> shown.onRemoveClicked()));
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
    public void showAccount(@NonNull String address) {
        email.setText(address);
    }

    @Override
    public void showDevice(@Nullable Device device) {
        deviceCard.setVisibility(device == null ? View.GONE : View.VISIBLE);
        if (device != null) {
            deviceName.setText(device.name());
            deviceCodename.setText(device.codename());
        }
    }

    @Override
    public void confirmRemove(@NonNull Device device) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.remove_device_question, device.name()))
                .setMessage(R.string.remove_device_explanation)
                .setNegativeButton(R.string.action_back, null)
                .setPositiveButton(R.string.remove_device_action, (dialog, which) -> {
                    if (presenter != null) {
                        presenter.onRemoveConfirmed();
                    }
                })
                .show();
    }

    @Override
    public void setRemoving(boolean removing) {
        removeButton.setEnabled(!removing);
    }

    @Override
    public void showDeviceRemoved(@NonNull Device device) {
        Snackbar.make(root, getString(R.string.remove_device_done, device.name()), Snackbar.LENGTH_LONG).show();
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
