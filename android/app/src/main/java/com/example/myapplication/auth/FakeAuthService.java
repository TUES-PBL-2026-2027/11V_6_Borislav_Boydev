package com.example.myapplication.auth;

import android.os.Handler;

import androidx.annotation.NonNull;

/**
 * Stand-in for AWS Cognito until the backend exists. Every call succeeds after a short delay,
 * so the loading state on the button can be seen.
 */
public final class FakeAuthService implements AuthService {

    private static final long FAKE_LATENCY_MS = 900L;

    private final Handler mainHandler;

    public FakeAuthService(@NonNull Handler mainHandler) {
        this.mainHandler = mainHandler;
    }

    @Override
    public void signIn(@NonNull Credentials credentials, @NonNull AuthCallback callback) {
        mainHandler.postDelayed(callback::onSuccess, FAKE_LATENCY_MS);
    }

    @Override
    public void signUp(@NonNull Credentials credentials, @NonNull AuthCallback callback) {
        mainHandler.postDelayed(callback::onSuccess, FAKE_LATENCY_MS);
    }
}
