package tues.sipy.app.ui.device;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.util.Consumer;

import tues.sipy.app.R;
import tues.sipy.app.data.DeviceSelection;
import tues.sipy.app.domain.device.Device;
import com.google.android.material.bottomsheet.BottomSheetDialog;

final class DeviceSheet {

    private DeviceSheet() {
    }

    static void show(@NonNull Context context, @NonNull DeviceSelection selection,
                     @NonNull Consumer<String> onChosen, @NonNull Runnable onAddDevice) {
        BottomSheetDialog sheet = new BottomSheetDialog(context);
        sheet.setContentView(R.layout.sheet_devices);
        ViewGroup list = sheet.findViewById(R.id.device_list);
        if (list == null) {
            return;
        }
        for (Device device : selection.devices()) {
            View row = LayoutInflater.from(context).inflate(R.layout.item_device, list, false);
            ((TextView) row.findViewById(R.id.device_name)).setText(device.name());
            ((TextView) row.findViewById(R.id.device_id)).setText(device.codename());
            row.setSelected(device == selection.selected());
            row.setOnClickListener(v -> {
                sheet.dismiss();
                onChosen.accept(device.id());
            });
            list.addView(row);
        }
        View add = sheet.findViewById(R.id.add_device_button);
        if (add != null) {
            add.setOnClickListener(v -> {
                sheet.dismiss();
                onAddDevice.run();
            });
        }
        sheet.show();
    }
}
