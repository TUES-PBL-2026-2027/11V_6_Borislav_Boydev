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
import com.google.android.material.snackbar.Snackbar;

public final class SettingsActivity extends AppCompatActivity implements SettingsView {

    @Nullable private SettingsPresenter presenter;
    private ErrorMessages messages;
    private ScrollView root;
    private TextView email;
    private View deviceCard;
    private TextView deviceName;
    private TextView deviceCodename;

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
        SettingsPresenter shown = PresenterHolder.get(this, SettingsPresenter.class,
                () -> AppContainer.from(this).newSettingsPresenter());
        presenter = shown;
        findViewById(R.id.back_button).setOnClickListener(v -> finish());
        signOut.setOnClickListener(DebouncedClickListener.wrap(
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
    public void showMessage(@NonNull DataError error) {
        Snackbar.make(root, messages.of(error), Snackbar.LENGTH_LONG).show();
    }

    @Override
    public void goToLogin() {
        startActivity(LoginActivity.fresh(this));
        finish();
    }
}
