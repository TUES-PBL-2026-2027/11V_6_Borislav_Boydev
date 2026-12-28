package tues.sipy.app.auth;

import androidx.annotation.Nullable;

import java.io.IOException;

public interface TokenRefresher {

    @Nullable
    String refreshIdToken() throws IOException;
}
