package tues.sipy.app.ui.climate;

import androidx.annotation.NonNull;

import tues.sipy.app.data.ClimateSource;
import tues.sipy.app.data.DataCallback;
import tues.sipy.app.data.DeviceSelector;
import tues.sipy.app.domain.climate.ClimateHistory;
import tues.sipy.app.domain.device.Device;
import tues.sipy.app.ui.device.DeviceTabPresenter;

public final class ClimatePresenter extends DeviceTabPresenter<ClimateView, ClimateHistory> {

    private final ClimateSource climate;

    public ClimatePresenter(@NonNull DeviceSelector selector, @NonNull ClimateSource climate) {
        super(selector);
        this.climate = climate;
    }

    @Override
    protected void loadContent(@NonNull Device device, @NonNull DataCallback<ClimateHistory> callback) {
        climate.getLastDay(device.id(), callback);
    }

    @Override
    protected void showContent(@NonNull ClimateView view, @NonNull Device device, @NonNull ClimateHistory content) {
        view.showClimate(content);
    }
}
