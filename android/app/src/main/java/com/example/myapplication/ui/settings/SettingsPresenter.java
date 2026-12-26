package tues.sipy.app.ui.settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.auth.Session;
import tues.sipy.app.data.DataCallback;
import tues.sipy.app.data.DataError;
import tues.sipy.app.data.DeviceSelection;
import tues.sipy.app.data.DeviceSelector;
import tues.sipy.app.domain.device.Device;
import tues.sipy.app.ui.common.BasePresenter;

public final class SettingsPresenter extends BasePresenter<SettingsView> {

    private final Session session;
    private final DeviceSelector selector;
    @Nullable private Device device;
    private boolean loading;

    public SettingsPresenter(@NonNull Session session, @NonNull DeviceSelector selector) {
        this.session = session;
        this.selector = selector;
    }

    @Override
    protected void onAttach(@NonNull SettingsView view) {
        String email = session.userId();
        if (email == null) {
            view.goToLogin();
            return;
        }
        view.showAccount(email);
        view.showDevice(device);
        if (device == null && !loading) {
            load();
        }
    }

    public void onSignOutClicked() {
        session.end();
        withView(SettingsView::goToLogin);
    }

    private void load() {
        loading = true;
        selector.load(new DataCallback<DeviceSelection>() {
            @Override
            public void onSuccess(@Nullable DeviceSelection selection) {
                loading = false;
                device = selection == null ? null : selection.selected();
                withView(view -> view.showDevice(device));
            }

            @Override
            public void onError(@NonNull DataError error) {
                loading = false;
                withView(view -> view.showMessage(error));
            }
        });
    }
}
