package tues.sipy.app.data.remote;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.auth.SessionTokens;

import java.io.IOException;

import okhttp3.Authenticator;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.Route;

public final class TokenAuthenticator implements Authenticator {

    private final SessionTokens session;

    public TokenAuthenticator(@NonNull SessionTokens session) {
        this.session = session;
    }

    @Nullable
    @Override
    public Request authenticate(@Nullable Route route, @NonNull Response response) throws IOException {
        if (response.priorResponse() != null) {
            session.signOut();
            return null;
        }
        String fresh = session.afterRejection(response.request().header(AuthInterceptor.AUTHORIZATION));
        return fresh == null ? null
                : response.request().newBuilder().header(AuthInterceptor.AUTHORIZATION, fresh).build();
    }
}
