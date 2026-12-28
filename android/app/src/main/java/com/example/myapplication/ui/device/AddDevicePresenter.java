package tues.sipy.app.ui.device;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.data.DataCallback;
import tues.sipy.app.data.DataError;
import tues.sipy.app.data.DeviceSelector;
import tues.sipy.app.domain.device.Device;
import tues.sipy.app.domain.validation.DeviceCodeRules;
import tues.sipy.app.domain.validation.InputError;
import tues.sipy.app.ui.common.BasePresenter;

public final class AddDevicePresenter extends BasePresenter<AddDeviceView> {

    private final DeviceSelector selector;
    private boolean claiming;
    private boolean added;
    @Nullable private DataError failure;

    public AddDevicePresenter(@NonNull DeviceSelector selector) {
        this.selector = selector;
    }

    @Override
    protected void onAttach(@NonNull AddDeviceView view) {
        if (added) {
            view.finishAdded();
            return;
        }
        view.setLoading(claiming);
        if (failure != null) {
            view.showClaimError(failure);
        }
    }

    public void onSubmitClicked(@NonNull String input) {
        if (claiming || added) {
            return;
        }
        String code = DeviceCodeRules.normalize(input);
        InputError error = DeviceCodeRules.check(code);
        failure = null;
        withView(view -> view.showCodeError(error));
        if (error != null) {
            return;
        }
        claiming = true;
        withView(view -> view.setLoading(true));
        selector.claim(code, new DataCallback<Device>() {
            @Override
            public void onSuccess(@Nullable Device device) {
                claiming = false;
                added = true;
                withView(AddDeviceView::finishAdded);
            }

            @Override
            public void onError(@NonNull DataError error) {
                claiming = false;
                failure = error;
                withView(view -> {
                    view.setLoading(false);
                    view.showClaimError(error);
                });
            }
        });
    }
}
