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
    private boolean removing;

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
        view.setRemoving(removing);
        if (device == null && !loading) {
            load();
        }
    }

    public void onSignOutClicked() {
        session.end();
        withView(SettingsView::goToLogin);
    }

    public void onRemoveClicked() {
        Device shown = device;
        if (shown != null && !removing) {
            withView(view -> view.confirmRemove(shown));
        }
    }

    public void onRemoveConfirmed() {
        Device removed = device;
        if (removed == null || removing) {
            return;
        }
        removing = true;
        withView(view -> view.setRemoving(true));
        selector.remove(removed.id(), new DataCallback<Void>() {
            @Override
            public void onSuccess(@Nullable Void nothing) {
                removing = false;
                device = null;
                withView(view -> {
                    view.setRemoving(false);
                    view.showDevice(null);
                    view.showDeviceRemoved(removed);
                });
                load();
            }

            @Override
            public void onError(@NonNull DataError error) {
                removing = false;
                withView(view -> {
                    view.setRemoving(false);
                    view.showMessage(error);
                });
            }
        });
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
