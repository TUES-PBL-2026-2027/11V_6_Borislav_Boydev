package com.example.myapplication.auth;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Holds the session for the life of the process. Cognito will keep its own tokens instead. */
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
