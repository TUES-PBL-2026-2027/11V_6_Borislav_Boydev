package tues.sipy.app.ui.plan;

import androidx.annotation.NonNull;

import tues.sipy.app.ui.device.DeviceTabView;

import java.util.List;

public interface PlanView extends DeviceTabView {

    void showPlan(@NonNull String deviceId, @NonNull List<PlanItem> items, boolean changing);
}
