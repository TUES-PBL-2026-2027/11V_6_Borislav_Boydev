package com.example.myapplication.auth;

import androidx.annotation.NonNull;

import com.example.myapplication.core.ResultDispatcher;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Stand-in for AWS Cognito until the backend exists. Keeps accounts in memory and answers the
 * way Cognito would: a wrong password or unknown email is {@link AuthFailure#INVALID_CREDENTIALS}
 * (Cognito does not reveal which), a taken email is {@link AuthFailure#ACCOUNT_EXISTS}.
 */
public final class FakeAuthService implements AuthService {

    private final Map<String, String> passwordsByEmail = new HashMap<>();
    private final Session session;
    private final ResultDispatcher dispatcher;

    public FakeAuthService(@NonNull Session session, @NonNull ResultDispatcher dispatcher) {
        this.session = session;
        this.dispatcher = dispatcher;
    }

    /** Creates an account at once, without the simulated delay. For seeding demo data. */
    public void addAccount(@NonNull String email, @NonNull String password) {
        passwordsByEmail.put(key(email), password);
    }

    @Override
    public void signIn(@NonNull Credentials credentials, @NonNull AuthCallback callback) {
        String email = key(credentials.email());
        String expected = passwordsByEmail.get(email);
        if (expected == null || !expected.equals(credentials.password())) {
            dispatcher.dispatch(() -> callback.onFailure(AuthFailure.INVALID_CREDENTIALS));
            return;
        }
        succeed(email, callback);
    }

    @Override
    public void signUp(@NonNull Credentials credentials, @NonNull AuthCallback callback) {
        String email = key(credentials.email());
        if (passwordsByEmail.containsKey(email)) {
            dispatcher.dispatch(() -> callback.onFailure(AuthFailure.ACCOUNT_EXISTS));
            return;
        }
        passwordsByEmail.put(email, credentials.password());
        succeed(email, callback);
    }

    private void succeed(String email, AuthCallback callback) {
        dispatcher.dispatch(() -> {
            session.start(email);
            callback.onSuccess();
        });
    }

    private static String key(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
