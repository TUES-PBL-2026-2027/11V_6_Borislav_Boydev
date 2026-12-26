package tues.sipy.app.auth;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public final class TokenSession implements Session {

    private final TokenStore tokens;

    public TokenSession(@NonNull TokenStore tokens) {
        this.tokens = tokens;
    }

    @Nullable
    @Override
    public String userId() {
        return tokens.idToken() == null ? null : tokens.email();
    }

    @Override
    public void end() {
        tokens.clear();
    }
}
