package tues.sipy.app.auth;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.core.Clock;

import java.io.IOException;

public final class SessionTokens {

    static final long REFRESH_MARGIN_MS = 60_000L;

    private final TokenStore tokens;
    private final TokenRefresher refresher;
    private final Clock clock;
    private final Runnable onSignedOut;
    private final Object refreshLock = new Object();

    public SessionTokens(@NonNull TokenStore tokens, @NonNull TokenRefresher refresher, @NonNull Clock clock,
                         @NonNull Runnable onSignedOut) {
        this.tokens = tokens;
        this.refresher = refresher;
        this.clock = clock;
        this.onSignedOut = onSignedOut;
    }

    @Nullable
    public String forRequest() {
        synchronized (refreshLock) {
            String token = tokens.idToken();
            if (token == null || tokens.refreshToken() == null || !expiresSoon()) {
                return token;
            }
            try {
                String fresh = refresher.refreshIdToken();
                if (fresh == null) {
                    signOut();
                }
                return fresh;
            } catch (IOException e) {
                return token;
            }
        }
    }

    @Nullable
    public String afterRejection(@Nullable String rejectedToken) throws IOException {
        synchronized (refreshLock) {
            String current = tokens.idToken();
            if (current == null) {
                signOut();
                return null;
            }
            if (!current.equals(rejectedToken)) {
                return current;
            }
            String fresh = refresher.refreshIdToken();
            if (fresh == null) {
                signOut();
            }
            return fresh;
        }
    }

    public void signOut() {
        boolean hadSession = tokens.idToken() != null || tokens.refreshToken() != null;
        tokens.clear();
        if (hadSession) {
            onSignedOut.run();
        }
    }

    private boolean expiresSoon() {
        long expiresAt = tokens.idTokenExpiresAt();
        return expiresAt == TokenStore.UNKNOWN_EXPIRY || clock.nowMillis() >= expiresAt - REFRESH_MARGIN_MS;
    }
}
