package tues.sipy.app.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public final class PreferencesSelectedDeviceStore implements SelectedDeviceStore {

    private static final String FILE = "selected_device";
    private static final String KEY_ID = "id";

    private final SharedPreferences preferences;

    public PreferencesSelectedDeviceStore(@NonNull Context context) {
        preferences = context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    @Nullable
    @Override
    public String selectedDeviceId() {
        return preferences.getString(KEY_ID, null);
    }

    @Override
    public void select(@Nullable String deviceId) {
        preferences.edit().putString(KEY_ID, deviceId).apply();
    }
}
