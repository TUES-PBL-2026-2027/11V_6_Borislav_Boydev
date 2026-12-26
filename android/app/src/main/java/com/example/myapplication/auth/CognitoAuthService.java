package tues.sipy.app.auth;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.core.ResultDispatcher;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

public final class CognitoAuthService implements AuthService {

    private static final MediaType AMZ_JSON = MediaType.get("application/x-amz-json-1.1");
    private static final String TARGET_HEADER = "X-Amz-Target";
    private static final String INITIATE_AUTH = "AWSCognitoIdentityProviderService.InitiateAuth";
    private static final String PASSWORD_FLOW = "USER_PASSWORD_AUTH";

    private final OkHttpClient http;
    private final String cognitoUrl;
    private final String clientId;
    private final TokenStore tokens;
    private final ResultDispatcher dispatcher;

    public CognitoAuthService(@NonNull OkHttpClient http, @NonNull String cognitoUrl, @NonNull String clientId,
                              @NonNull TokenStore tokens, @NonNull ResultDispatcher dispatcher) {
        this.http = http;
        this.cognitoUrl = cognitoUrl;
        this.clientId = clientId;
        this.tokens = tokens;
        this.dispatcher = dispatcher;
    }

    @Override
    public void signIn(@NonNull Credentials credentials, @NonNull AuthCallback callback) {
        Request request;
        try {
            request = new Request.Builder()
                    .url(cognitoUrl)
                    .header(TARGET_HEADER, INITIATE_AUTH)
                    .post(RequestBody.create(signInBody(credentials).toString(), AMZ_JSON))
                    .build();
        } catch (JSONException | IllegalArgumentException e) {
            fail(callback, AuthFailure.UNKNOWN);
            return;
        }
        http.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                fail(callback, AuthFailure.NETWORK);
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) {
                try (ResponseBody body = response.body()) {
                    JSONObject json = new JSONObject(body == null ? "{}" : body.string());
                    if (!response.isSuccessful()) {
                        fail(callback, failureOf(json.optString("__type")));
                        return;
                    }
                    String idToken = json.getJSONObject("AuthenticationResult").getString("IdToken");
                    tokens.save(credentials.email(), idToken);
                    dispatcher.dispatch(callback::onSuccess);
                } catch (IOException e) {
                    fail(callback, AuthFailure.NETWORK);
                } catch (JSONException e) {
                    fail(callback, AuthFailure.UNKNOWN);
                }
            }
        });
    }

    private JSONObject signInBody(Credentials credentials) throws JSONException {
        return new JSONObject()
                .put("AuthFlow", PASSWORD_FLOW)
                .put("ClientId", clientId)
                .put("AuthParameters", new JSONObject()
                        .put("USERNAME", credentials.email())
                        .put("PASSWORD", credentials.password()));
    }

    @NonNull
    static AuthFailure failureOf(@Nullable String type) {
        String name = type == null ? "" : type.substring(type.lastIndexOf('#') + 1);
        switch (name) {
            case "NotAuthorizedException":
            case "UserNotFoundException":
                return AuthFailure.INVALID_CREDENTIALS;
            case "UserNotConfirmedException":
                return AuthFailure.NOT_CONFIRMED;
            case "TooManyRequestsException":
            case "LimitExceededException":
                return AuthFailure.TOO_MANY_ATTEMPTS;
            default:
                return AuthFailure.UNKNOWN;
        }
    }

    private void fail(AuthCallback callback, AuthFailure failure) {
        dispatcher.dispatch(() -> callback.onFailure(failure));
    }
}
