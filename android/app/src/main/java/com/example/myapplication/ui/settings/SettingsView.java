package tues.sipy.app.ui.settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.data.DataError;
import tues.sipy.app.domain.device.Device;

public interface SettingsView {

    void showAccount(@NonNull String email);

    void showDevice(@Nullable Device device);

    void confirmRemove(@NonNull Device device);

    void setRemoving(boolean removing);

    void showDeviceRemoved(@NonNull Device device);

    void showMessage(@NonNull DataError error);

    void goToLogin();
}
