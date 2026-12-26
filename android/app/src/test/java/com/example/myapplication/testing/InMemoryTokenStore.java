package tues.sipy.app.testing;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.auth.TokenStore;

public final class InMemoryTokenStore implements TokenStore {

    @Nullable private String email;
    @Nullable private String idToken;

    @Nullable
    @Override
    public String idToken() {
        return idToken;
    }

    @Nullable
    @Override
    public String email() {
        return email;
    }

    @Override
    public void save(@NonNull String newEmail, @NonNull String newIdToken) {
        email = newEmail;
        idToken = newIdToken;
    }

    @Override
    public void clear() {
        email = null;
        idToken = null;
    }
}
