package tues.sipy.app.ui.device;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.data.DataCallback;
import tues.sipy.app.data.DataError;
import tues.sipy.app.data.DeviceRegistration;
import tues.sipy.app.data.DeviceSelector;
import tues.sipy.app.domain.device.Device;
import tues.sipy.app.domain.device.DeviceCode;
import tues.sipy.app.domain.validation.InputError;
import tues.sipy.app.domain.validation.NameRules;
import tues.sipy.app.ui.common.BasePresenter;

public final class AddDevicePresenter extends BasePresenter<AddDeviceView> {

    private final DeviceRegistration registration;
    private final DeviceSelector selector;
    private boolean inFlight;
    private boolean added;

    public AddDevicePresenter(@NonNull DeviceRegistration registration, @NonNull DeviceSelector selector) {
        this.registration = registration;
        this.selector = selector;
    }

    @Override
    protected void onAttach(@NonNull AddDeviceView view) {
        view.setLoading(inFlight);
        if (added) {
            view.close();
        }
    }

    public void onAddClicked(@NonNull String rawCode, @NonNull String name) {
        if (inFlight || added) {
            return;
        }
        DeviceCode code = DeviceCode.parse(rawCode);
        InputError codeError = rawCode.trim().isEmpty() ? InputError.REQUIRED
                : code == null ? InputError.INVALID_FORMAT : null;
        InputError nameError = NameRules.check(name);
        withView(view -> view.showFieldErrors(codeError, nameError));
        if (code == null || nameError != null) {
            return;
        }
        setInFlight(true);
        registration.claimDevice(code, name.trim(), new DataCallback<Device>() {
            @Override
            public void onSuccess(@Nullable Device device) {
                setInFlight(false);
                added = true;
                selector.select(code.deviceId());
                withView(AddDeviceView::close);
            }

            @Override
            public void onError(@NonNull DataError error) {
                setInFlight(false);
                boolean aboutCode = error == DataError.INVALID_DEVICE_CODE
                        || error == DataError.DEVICE_ALREADY_CLAIMED;
                withView(view -> {
                    if (aboutCode) {
                        view.showCodeRejected(error);
                    } else {
                        view.showMessage(error);
                    }
                });
            }
        });
    }

    private void setInFlight(boolean value) {
        inFlight = value;
        withView(view -> view.setLoading(value));
    }
}
