package tues.sipy.app.auth;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.core.Clock;
import tues.sipy.app.core.ResultDispatcher;

import org.json.JSONArray;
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

public final class CognitoAuthService implements AuthService, TokenRefresher {

    private static final MediaType AMZ_JSON = MediaType.get("application/x-amz-json-1.1");
    private static final String TARGET_HEADER = "X-Amz-Target";
    private static final String TARGET_PREFIX = "AWSCognitoIdentityProviderService.";
    private static final String INITIATE_AUTH = TARGET_PREFIX + "InitiateAuth";
    private static final String SIGN_UP = TARGET_PREFIX + "SignUp";
    private static final String CONFIRM_SIGN_UP = TARGET_PREFIX + "ConfirmSignUp";
    private static final String RESEND_CODE = TARGET_PREFIX + "ResendConfirmationCode";
    private static final String PASSWORD_FLOW = "USER_PASSWORD_AUTH";
    private static final String REFRESH_FLOW = "REFRESH_TOKEN_AUTH";
    private static final String AUTHENTICATION_RESULT = "AuthenticationResult";
    private static final long MILLIS_PER_SECOND = 1000L;
    private static final String EMAIL_ATTRIBUTE = "email";

    private final OkHttpClient http;
    private final String cognitoUrl;
    private final String clientId;
    private final TokenStore tokens;
    private final ResultDispatcher dispatcher;
    private final Clock clock;

    public CognitoAuthService(@NonNull OkHttpClient http, @NonNull String cognitoUrl, @NonNull String clientId,
                              @NonNull TokenStore tokens, @NonNull ResultDispatcher dispatcher, @NonNull Clock clock) {
        this.http = http;
        this.cognitoUrl = cognitoUrl;
        this.clientId = clientId;
        this.tokens = tokens;
        this.dispatcher = dispatcher;
        this.clock = clock;
    }

    @Override
    public void signIn(@NonNull Credentials credentials, @NonNull AuthCallback callback) {
        post(INITIATE_AUTH, () -> new JSONObject()
                        .put("AuthFlow", PASSWORD_FLOW)
                        .put("ClientId", clientId)
                        .put("AuthParameters", new JSONObject()
                                .put("USERNAME", credentials.email())
                                .put("PASSWORD", credentials.password())),
                callback::onFailure,
                json -> {
                    JSONObject result = json.getJSONObject(AUTHENTICATION_RESULT);
                    tokens.save(credentials.email(), result.getString("IdToken"), result.getString("RefreshToken"),
                            expiresAtOf(result));
                    dispatcher.dispatch(callback::onSuccess);
                });
    }

    @Override
    public void signUp(@NonNull Credentials credentials, @NonNull SignUpCallback callback) {
        post(SIGN_UP, () -> new JSONObject()
                        .put("ClientId", clientId)
                        .put("Username", credentials.email())
                        .put("Password", credentials.password())
                        .put("UserAttributes", new JSONArray().put(new JSONObject()
                                .put("Name", EMAIL_ATTRIBUTE)
                                .put("Value", credentials.email()))),
                callback::onFailure,
                json -> {
                    boolean confirmed = json.optBoolean("UserConfirmed", false);
                    dispatcher.dispatch(() -> callback.onSignedUp(confirmed));
                });
    }

    @Override
    public void confirmSignUp(@NonNull String email, @NonNull String code, @NonNull AuthCallback callback) {
        post(CONFIRM_SIGN_UP, () -> new JSONObject()
                        .put("ClientId", clientId)
                        .put("Username", email)
                        .put("ConfirmationCode", code),
                callback::onFailure,
                json -> dispatcher.dispatch(callback::onSuccess));
    }

    @Override
    public void resendCode(@NonNull String email, @NonNull AuthCallback callback) {
        post(RESEND_CODE, () -> new JSONObject()
                        .put("ClientId", clientId)
                        .put("Username", email),
                callback::onFailure,
                json -> dispatcher.dispatch(callback::onSuccess));
    }

    @Nullable
    @Override
    public String refreshIdToken() throws IOException {
        String refreshToken = tokens.refreshToken();
        if (refreshToken == null) {
            return null;
        }
        try {
            Request request = request(INITIATE_AUTH, () -> new JSONObject()
                    .put("AuthFlow", REFRESH_FLOW)
                    .put("ClientId", clientId)
                    .put("AuthParameters", new JSONObject().put("REFRESH_TOKEN", refreshToken)));
            try (Response response = http.newCall(request).execute()) {
                ResponseBody body = response.body();
                if (!response.isSuccessful() || body == null) {
                    return null;
                }
                JSONObject result = new JSONObject(body.string()).getJSONObject(AUTHENTICATION_RESULT);
                String idToken = result.getString("IdToken");
                tokens.replaceIdToken(idToken, expiresAtOf(result));
                return idToken;
            }
        } catch (JSONException e) {
            return null;
        }
    }

    @NonNull
    static AuthFailure failureOf(@Nullable String type, @Nullable String message) {
        String name = type == null ? "" : type.substring(type.lastIndexOf('#') + 1);
        switch (name) {
            case "NotAuthorizedException":
            case "UserNotFoundException":
                return AuthFailure.INVALID_CREDENTIALS;
            case "UserNotConfirmedException":
                return AuthFailure.NOT_CONFIRMED;
            case "UsernameExistsException":
                return AuthFailure.ACCOUNT_EXISTS;
            case "InvalidPasswordException":
                return AuthFailure.withMessage(AuthFailure.Kind.INVALID_PASSWORD, message);
            case "InvalidParameterException":
                return AuthFailure.withMessage(AuthFailure.Kind.INVALID_PARAMETER, message);
            case "CodeMismatchException":
                return AuthFailure.WRONG_CODE;
            case "ExpiredCodeException":
                return AuthFailure.CODE_EXPIRED;
            case "TooManyRequestsException":
            case "LimitExceededException":
                return AuthFailure.TOO_MANY_ATTEMPTS;
            default:
                return AuthFailure.UNKNOWN;
        }
    }

    private void post(@NonNull String target, @NonNull JsonBody body, @NonNull FailureSink onFailure,
                      @NonNull JsonHandler onSuccess) {
        Request request;
        try {
            request = request(target, body);
        } catch (JSONException | IllegalArgumentException e) {
            fail(onFailure, AuthFailure.UNKNOWN);
            return;
        }
        http.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                fail(onFailure, AuthFailure.NETWORK);
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) {
                try (ResponseBody responseBody = response.body()) {
                    String text = responseBody == null ? "" : responseBody.string();
                    JSONObject json = new JSONObject(text.isEmpty() ? "{}" : text);
                    if (!response.isSuccessful()) {
                        fail(onFailure, failureOf(json.optString("__type"), json.optString("message")));
                        return;
                    }
                    onSuccess.handle(json);
                } catch (IOException e) {
                    fail(onFailure, AuthFailure.NETWORK);
                } catch (JSONException e) {
                    fail(onFailure, AuthFailure.UNKNOWN);
                }
            }
        });
    }

    private long expiresAtOf(@NonNull JSONObject result) {
        long seconds = result.optLong("ExpiresIn", 0);
        return seconds > 0 ? clock.nowMillis() + seconds * MILLIS_PER_SECOND : TokenStore.UNKNOWN_EXPIRY;
    }

    private Request request(@NonNull String target, @NonNull JsonBody body) throws JSONException {
        return new Request.Builder()
                .url(cognitoUrl)
                .header(TARGET_HEADER, target)
                .post(RequestBody.create(body.build().toString(), AMZ_JSON))
                .build();
    }

    private void fail(FailureSink onFailure, AuthFailure failure) {
        dispatcher.dispatch(() -> onFailure.onFailure(failure));
    }

    private interface JsonBody {
        @NonNull
        JSONObject build() throws JSONException;
    }

    private interface FailureSink {
        void onFailure(@NonNull AuthFailure failure);
    }

    private interface JsonHandler {
        void handle(@NonNull JSONObject json) throws JSONException;
    }
}
