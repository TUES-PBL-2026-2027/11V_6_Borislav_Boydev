package tues.sipy.app.auth;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public interface TokenStore {

    long UNKNOWN_EXPIRY = 0L;

    @Nullable
    String idToken();

    long idTokenExpiresAt();

    @Nullable
    String refreshToken();

    @Nullable
    String email();

    void save(@NonNull String email, @NonNull String idToken, @NonNull String refreshToken, long idTokenExpiresAt);

    void replaceIdToken(@NonNull String idToken, long idTokenExpiresAt);

    void clear();
}
