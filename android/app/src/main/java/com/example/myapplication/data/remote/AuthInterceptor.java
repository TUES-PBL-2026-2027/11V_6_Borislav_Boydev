package tues.sipy.app.data.remote;

import androidx.annotation.NonNull;

import tues.sipy.app.auth.SessionTokens;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

public final class AuthInterceptor implements Interceptor {

    static final String AUTHORIZATION = "Authorization";

    private final SessionTokens session;

    public AuthInterceptor(@NonNull SessionTokens session) {
        this.session = session;
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request request = chain.request();
        String token = session.forRequest();
        if (token != null) {
            request = request.newBuilder().header(AUTHORIZATION, token).build();
        }
        return chain.proceed(request);
    }
}
