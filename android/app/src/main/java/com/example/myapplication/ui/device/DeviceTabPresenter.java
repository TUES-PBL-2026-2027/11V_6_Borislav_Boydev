package tues.sipy.app.ui.device;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.data.DataCallback;
import tues.sipy.app.data.DataError;
import tues.sipy.app.data.DeviceSelection;
import tues.sipy.app.data.DeviceSelector;
import tues.sipy.app.domain.device.Device;
import tues.sipy.app.ui.common.BasePresenter;

public abstract class DeviceTabPresenter<V extends DeviceTabView, C> extends BasePresenter<V> {

    private final DeviceSelector selector;
    @Nullable private DeviceSelection selection;
    @Nullable private C content;
    @Nullable private DataError loadError;
    private int latestRequest;

    protected DeviceTabPresenter(@NonNull DeviceSelector selector) {
        this.selector = selector;
    }

    protected abstract void loadContent(@NonNull Device device, @NonNull DataCallback<C> callback);

    protected abstract void showContent(@NonNull V view, @NonNull Device device, @NonNull C content);

    @Override
    protected void onAttach(@NonNull V view) {
        forgetOtherDevice();
        render();
    }

    public final void refresh() {
        forgetOtherDevice();
        if (loadError != null) {
            loadError = null;
            render();
        }
        int request = ++latestRequest;
        selector.load(new DataCallback<DeviceSelection>() {
            @Override
            public void onSuccess(@Nullable DeviceSelection loaded) {
                if (request != latestRequest || loaded == null) {
                    return;
                }
                Device device = loaded.selected();
                if (device == null) {
                    selection = loaded;
                    content = null;
                    render();
                    return;
                }
                selector.select(device.id());
                loadContentOf(loaded, device, request);
            }

            @Override
            public void onError(@NonNull DataError error) {
                onLoadFailed(request, error);
            }
        });
    }

    public final void onDeviceChosen(@NonNull String deviceId) {
        selector.select(deviceId);
        forgetOtherDevice();
        render();
        refresh();
    }

    @Nullable
    protected final Device selectedDevice() {
        return selection == null ? null : selection.selected();
    }

    protected final <T> DataCallback<T> afterChange(@NonNull Runnable whenDone) {
        latestRequest++;
        return new DataCallback<T>() {
            @Override
            public void onSuccess(@Nullable T value) {
                whenDone.run();
                refresh();
            }

            @Override
            public void onError(@NonNull DataError error) {
                whenDone.run();
                render();
                withView(view -> view.showMessage(error));
                refresh();
            }
        };
    }

    protected final void render() {
        withView(view -> {
            if (selection != null) {
                view.showSelection(selection);
            }
            Device device = selection == null ? null : selection.selected();
            if (device != null && content != null) {
                showContent(view, device, content);
            } else if (loadError != null) {
                view.showLoadError(loadError);
            } else if (selection != null && device == null) {
                view.showNoDevices();
            } else {
                view.showLoading();
            }
        });
    }

    private void loadContentOf(DeviceSelection loaded, Device device, int request) {
        loadContent(device, new DataCallback<C>() {
            @Override
            public void onSuccess(@Nullable C value) {
                if (request != latestRequest) {
                    return;
                }
                selection = loaded;
                content = value;
                render();
            }

            @Override
            public void onError(@NonNull DataError error) {
                onLoadFailed(request, error);
            }
        });
    }

    private void onLoadFailed(int request, DataError error) {
        if (request != latestRequest) {
            return;
        }
        if (content != null) {
            withView(view -> view.showMessage(error));
            return;
        }
        loadError = error;
        render();
    }

    private void forgetOtherDevice() {
        Device device = selection == null ? null : selection.selected();
        if (device != null && !selector.isSelected(device.id())) {
            selection = null;
            content = null;
        }
    }
}
