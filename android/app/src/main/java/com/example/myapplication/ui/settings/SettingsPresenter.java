package tues.sipy.app.ui.settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.auth.Session;
import tues.sipy.app.data.DataCallback;
import tues.sipy.app.data.DataError;
import tues.sipy.app.data.DeviceEditing;
import tues.sipy.app.data.DeviceSelection;
import tues.sipy.app.data.DeviceSelector;
import tues.sipy.app.domain.device.Device;
import tues.sipy.app.domain.validation.InputError;
import tues.sipy.app.domain.validation.NameRules;
import tues.sipy.app.ui.common.BasePresenter;

public final class SettingsPresenter extends BasePresenter<SettingsView> {

    private final Session session;
    private final DeviceSelector selector;
    private final DeviceEditing editing;
    @Nullable private Device device;
    private boolean busy;

    public SettingsPresenter(@NonNull Session session, @NonNull DeviceSelector selector,
                             @NonNull DeviceEditing editing) {
        this.session = session;
        this.selector = selector;
        this.editing = editing;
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
        view.setBusy(busy);
        if (device == null && !busy) {
            load();
        }
    }

    public void onRenameClicked(@NonNull String name) {
        if (busy || device == null) {
            return;
        }
        InputError error = NameRules.check(name);
        withView(view -> view.showNameError(error));
        if (error != null) {
            return;
        }
        setBusy(true);
        editing.renameDevice(device.id(), name.trim(), new DataCallback<Device>() {
            @Override
            public void onSuccess(@Nullable Device renamed) {
                showDevice(renamed);
                withView(SettingsView::showRenamed);
            }

            @Override
            public void onError(@NonNull DataError dataError) {
                fail(dataError);
            }
        });
    }

    public void onRemoveConfirmed() {
        if (busy || device == null) {
            return;
        }
        setBusy(true);
        editing.removeDevice(device.id(), new DataCallback<Void>() {
            @Override
            public void onSuccess(@Nullable Void nothing) {
                selector.select(null);
                showDevice(null);
                load();
            }

            @Override
            public void onError(@NonNull DataError error) {
                fail(error);
            }
        });
    }

    public void onSignOutClicked() {
        session.end();
        withView(SettingsView::goToLogin);
    }

    private void load() {
        setBusy(true);
        selector.load(new DataCallback<DeviceSelection>() {
            @Override
            public void onSuccess(@Nullable DeviceSelection selection) {
                showDevice(selection == null ? null : selection.selected());
            }

            @Override
            public void onError(@NonNull DataError error) {
                fail(error);
            }
        });
    }

    private void showDevice(@Nullable Device shown) {
        device = shown;
        withView(view -> view.showDevice(shown));
        setBusy(false);
    }

    private void fail(DataError error) {
        setBusy(false);
        withView(view -> view.showMessage(error));
    }

    private void setBusy(boolean value) {
        busy = value;
        withView(view -> view.setBusy(value));
    }
}
