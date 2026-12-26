package tues.sipy.app.ui.climate;

import androidx.annotation.NonNull;

import tues.sipy.app.domain.climate.ClimateHistory;
import tues.sipy.app.ui.device.DeviceTabView;

public interface ClimateView extends DeviceTabView {

    void showClimate(@NonNull ClimateHistory history);
}
