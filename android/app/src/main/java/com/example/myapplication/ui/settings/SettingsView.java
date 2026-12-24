package tues.sipy.app.ui.settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.data.DataError;
import tues.sipy.app.domain.device.Device;
import tues.sipy.app.domain.validation.InputError;

public interface SettingsView {

    void showAccount(@NonNull String email);

    void showDevice(@Nullable Device device);

    void showNameError(@Nullable InputError error);

    void setBusy(boolean busy);

    void showRenamed();

    void showMessage(@NonNull DataError error);

    void goToLogin();
}
