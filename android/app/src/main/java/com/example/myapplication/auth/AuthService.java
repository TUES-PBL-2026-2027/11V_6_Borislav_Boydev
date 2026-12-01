package com.example.myapplication.auth;

import androidx.annotation.NonNull;

/**
 * Signs users in and up.
 *
 * <p>Dependency Inversion: the login screen depends on this interface, never on AWS Cognito
 * directly. Today {@link FakeAuthService} backs it; a {@code CognitoAuthService} can replace it
 * later by changing one line in {@code AppContainer}, with no change to the screen.
 */
public interface AuthService {

    void signIn(@NonNull Credentials credentials, @NonNull AuthCallback callback);

    void signUp(@NonNull Credentials credentials, @NonNull AuthCallback callback);
}
