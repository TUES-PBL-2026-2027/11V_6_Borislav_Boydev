package tues.sipy.app.ui.home;

import androidx.annotation.NonNull;

import tues.sipy.app.ui.device.DeviceTabView;

public interface HomeView extends DeviceTabView {

    void showHome(@NonNull HomeState state);
}
