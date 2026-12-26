package tues.sipy.app.auth;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public final class InMemorySession implements Session {

    @Nullable private String userId;

    @Nullable
    @Override
    public String userId() {
        return userId;
    }

    @Override
    public void start(@NonNull String userId) {
        this.userId = userId;
    }

    @Override
    public void end() {
        userId = null;
    }
}
