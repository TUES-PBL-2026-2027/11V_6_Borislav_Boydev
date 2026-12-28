package tues.sipy.app.auth;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public final class PreferencesTokenStore implements TokenStore {

    private static final String FILE = "auth";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_ID_TOKEN = "id_token";
    private static final String KEY_REFRESH_TOKEN = "refresh_token";
    private static final String KEY_ID_TOKEN_EXPIRES_AT = "id_token_expires_at";

    private final SharedPreferences preferences;

    public PreferencesTokenStore(@NonNull Context context) {
        preferences = context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    @Nullable
    @Override
    public String idToken() {
        return preferences.getString(KEY_ID_TOKEN, null);
    }

    @Override
    public long idTokenExpiresAt() {
        return preferences.getLong(KEY_ID_TOKEN_EXPIRES_AT, UNKNOWN_EXPIRY);
    }

    @Nullable
    @Override
    public String refreshToken() {
        return preferences.getString(KEY_REFRESH_TOKEN, null);
    }

    @Nullable
    @Override
    public String email() {
        return preferences.getString(KEY_EMAIL, null);
    }

    @Override
    public void save(@NonNull String email, @NonNull String idToken, @NonNull String refreshToken,
                     long idTokenExpiresAt) {
        preferences.edit()
                .putString(KEY_EMAIL, email)
                .putString(KEY_ID_TOKEN, idToken)
                .putString(KEY_REFRESH_TOKEN, refreshToken)
                .putLong(KEY_ID_TOKEN_EXPIRES_AT, idTokenExpiresAt)
                .apply();
    }

    @Override
    public void replaceIdToken(@NonNull String idToken, long idTokenExpiresAt) {
        preferences.edit()
                .putString(KEY_ID_TOKEN, idToken)
                .putLong(KEY_ID_TOKEN_EXPIRES_AT, idTokenExpiresAt)
                .apply();
    }

    @Override
    public void clear() {
        preferences.edit().clear().apply();
    }
}
