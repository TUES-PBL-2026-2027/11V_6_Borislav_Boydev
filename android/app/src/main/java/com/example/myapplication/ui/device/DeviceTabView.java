package tues.sipy.app.ui.device;

import androidx.annotation.NonNull;

import tues.sipy.app.data.DataError;
import tues.sipy.app.data.DeviceSelection;

public interface DeviceTabView {

    void showLoading();

    void showNoDevices();

    void showLoadError(@NonNull DataError error);

    void showSelection(@NonNull DeviceSelection selection);

    void showMessage(@NonNull DataError error);
}
