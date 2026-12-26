package tues.sipy.app.auth;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public final class PreferencesTokenStore implements TokenStore {

    private static final String FILE = "auth";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_ID_TOKEN = "id_token";

    private final SharedPreferences preferences;

    public PreferencesTokenStore(@NonNull Context context) {
        preferences = context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    @Nullable
    @Override
    public String idToken() {
        return preferences.getString(KEY_ID_TOKEN, null);
    }

    @Nullable
    @Override
    public String email() {
        return preferences.getString(KEY_EMAIL, null);
    }

    @Override
    public void save(@NonNull String email, @NonNull String idToken) {
        preferences.edit().putString(KEY_EMAIL, email).putString(KEY_ID_TOKEN, idToken).apply();
    }

    @Override
    public void clear() {
        preferences.edit().clear().apply();
    }
}
