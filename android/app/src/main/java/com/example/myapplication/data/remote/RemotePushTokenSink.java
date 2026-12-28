package tues.sipy.app.data.remote;

import androidx.annotation.NonNull;

import tues.sipy.app.data.DataCallback;
import tues.sipy.app.data.DataError;
import tues.sipy.app.data.PushTokenSink;

import org.json.JSONException;
import org.json.JSONObject;

public final class RemotePushTokenSink implements PushTokenSink {

    private final SipyApi api;

    public RemotePushTokenSink(@NonNull SipyApi api) {
        this.api = api;
    }

    @Override
    public void register(@NonNull String token, @NonNull DataCallback<Void> callback) {
        JSONObject body;
        try {
            body = new JSONObject().put("token", token);
        } catch (JSONException e) {
            callback.onError(DataError.UNKNOWN);
            return;
        }
        api.post(api.url("me", "push-token").build(), body, json -> null, callback);
    }
}
