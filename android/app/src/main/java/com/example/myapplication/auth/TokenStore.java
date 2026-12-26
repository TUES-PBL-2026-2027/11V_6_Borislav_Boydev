package tues.sipy.app.auth;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public interface TokenStore {

    @Nullable
    String idToken();

    @Nullable
    String email();

    void save(@NonNull String email, @NonNull String idToken);

    void clear();
}
