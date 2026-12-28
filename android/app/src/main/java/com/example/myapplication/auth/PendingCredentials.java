package tues.sipy.app.auth;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public final class PendingCredentials {

    @Nullable private Credentials credentials;

    public synchronized void remember(@NonNull Credentials credentials) {
        this.credentials = credentials;
    }

    @Nullable
    public synchronized Credentials forEmail(@NonNull String email) {
        return credentials != null && credentials.email().equalsIgnoreCase(email) ? credentials : null;
    }

    public synchronized void clear() {
        credentials = null;
    }
}
