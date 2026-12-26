package tues.sipy.app.data.remote;

import androidx.annotation.NonNull;

import tues.sipy.app.auth.TokenStore;

import java.io.IOException;
import java.net.HttpURLConnection;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

public final class AuthInterceptor implements Interceptor {

    private static final String AUTHORIZATION = "Authorization";

    private final TokenStore tokens;
    private final Runnable onSignedOut;

    public AuthInterceptor(@NonNull TokenStore tokens, @NonNull Runnable onSignedOut) {
        this.tokens = tokens;
        this.onSignedOut = onSignedOut;
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request request = chain.request();
        String token = tokens.idToken();
        if (token != null) {
            request = request.newBuilder().header(AUTHORIZATION, token).build();
        }
        Response response = chain.proceed(request);
        if (response.code() == HttpURLConnection.HTTP_UNAUTHORIZED) {
            tokens.clear();
            onSignedOut.run();
        }
        return response;
    }
}
