package tues.sipy.app.testing;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.auth.TokenStore;

public final class InMemoryTokenStore implements TokenStore {

    @Nullable private String email;
    @Nullable private String idToken;
    @Nullable private String refreshToken;
    private long idTokenExpiresAt = UNKNOWN_EXPIRY;

    @Nullable
    @Override
    public synchronized String idToken() {
        return idToken;
    }

    @Override
    public synchronized long idTokenExpiresAt() {
        return idTokenExpiresAt;
    }

    @Nullable
    @Override
    public synchronized String refreshToken() {
        return refreshToken;
    }

    @Nullable
    @Override
    public synchronized String email() {
        return email;
    }

    @Override
    public synchronized void save(@NonNull String newEmail, @NonNull String newIdToken,
                                  @NonNull String newRefreshToken, long newExpiresAt) {
        email = newEmail;
        idToken = newIdToken;
        refreshToken = newRefreshToken;
        idTokenExpiresAt = newExpiresAt;
    }

    @Override
    public synchronized void replaceIdToken(@NonNull String newIdToken, long newExpiresAt) {
        idToken = newIdToken;
        idTokenExpiresAt = newExpiresAt;
    }

    @Override
    public synchronized void clear() {
        email = null;
        idToken = null;
        refreshToken = null;
        idTokenExpiresAt = UNKNOWN_EXPIRY;
    }
}
