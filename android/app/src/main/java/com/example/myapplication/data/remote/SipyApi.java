package tues.sipy.app.data.remote;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.core.ResultDispatcher;
import tues.sipy.app.data.DataCallback;
import tues.sipy.app.data.DataError;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.net.HttpURLConnection;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

public final class SipyApi {

    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final OkHttpClient http;
    private final HttpUrl baseUrl;
    private final ResultDispatcher dispatcher;

    public SipyApi(@NonNull OkHttpClient http, @NonNull String baseUrl, @NonNull ResultDispatcher dispatcher) {
        this.http = http;
        this.baseUrl = HttpUrl.get(baseUrl);
        this.dispatcher = dispatcher;
    }

    @NonNull
    public HttpUrl.Builder url(@NonNull String... segments) {
        HttpUrl.Builder builder = baseUrl.newBuilder();
        for (String segment : segments) {
            builder.addPathSegment(segment);
        }
        return builder;
    }

    public <T> void get(@NonNull HttpUrl url, @NonNull ResponseParser<T> parser, @NonNull DataCallback<T> callback) {
        send(new Request.Builder().url(url).get().build(), parser, callback);
    }

    public <T> void post(@NonNull HttpUrl url, @Nullable JSONObject body, @NonNull ResponseParser<T> parser,
                         @NonNull DataCallback<T> callback) {
        send(new Request.Builder().url(url).post(bodyOf(body)).build(), parser, callback);
    }

    public <T> void put(@NonNull HttpUrl url, @NonNull JSONObject body, @NonNull ResponseParser<T> parser,
                        @NonNull DataCallback<T> callback) {
        send(new Request.Builder().url(url).put(bodyOf(body)).build(), parser, callback);
    }

    public void delete(@NonNull HttpUrl url, @NonNull DataCallback<Void> callback) {
        send(new Request.Builder().url(url).delete().build(), json -> null, callback);
    }

    private static RequestBody bodyOf(@Nullable JSONObject body) {
        return RequestBody.create(body == null ? "" : body.toString(), JSON);
    }

    private <T> void send(Request request, ResponseParser<T> parser, DataCallback<T> callback) {
        http.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                fail(callback, DataError.NETWORK);
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) {
                try (ResponseBody body = response.body()) {
                    JSONObject json = jsonOf(body == null ? "" : body.string());
                    if (!response.isSuccessful()) {
                        fail(callback, errorOf(response.code(), json));
                        return;
                    }
                    T value = parser.parse(json);
                    dispatcher.dispatch(() -> callback.onSuccess(value));
                } catch (IOException e) {
                    fail(callback, DataError.NETWORK);
                } catch (JSONException | IllegalArgumentException e) {
                    fail(callback, DataError.UNKNOWN);
                }
            }
        });
    }

    private static JSONObject jsonOf(String text) throws JSONException {
        return text.trim().isEmpty() ? new JSONObject() : new JSONObject(text);
    }

    @NonNull
    static DataError errorOf(int code, @NonNull JSONObject json) {
        String message = json.has("error") ? json.optString("error") : json.optString("message", null);
        switch (code) {
            case HttpURLConnection.HTTP_UNAUTHORIZED:
                return DataError.NOT_SIGNED_IN;
            case HttpURLConnection.HTTP_NOT_FOUND:
                return DataError.withMessage(DataError.Kind.NOT_FOUND, message);
            case HttpURLConnection.HTTP_BAD_REQUEST:
            case HttpURLConnection.HTTP_FORBIDDEN:
            case HttpURLConnection.HTTP_CONFLICT:
                return DataError.withMessage(DataError.Kind.REJECTED, message);
            default:
                return DataError.withMessage(DataError.Kind.UNKNOWN, message);
        }
    }

    private void fail(DataCallback<?> callback, DataError error) {
        dispatcher.dispatch(() -> callback.onError(error));
    }
}
