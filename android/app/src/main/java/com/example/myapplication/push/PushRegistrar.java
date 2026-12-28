package tues.sipy.app.push;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.auth.CurrentUser;
import tues.sipy.app.data.DataCallback;
import tues.sipy.app.data.DataError;
import tues.sipy.app.data.PushTokenSink;

public final class PushRegistrar {

    private static final DataCallback<Void> IGNORE_RESULT = new DataCallback<Void>() {
        @Override
        public void onSuccess(@Nullable Void value) {
        }

        @Override
        public void onError(@NonNull DataError error) {
        }
    };

    private final CurrentUser user;
    private final PushTokenSource tokens;
    private final PushTokenSink sink;

    public PushRegistrar(@NonNull CurrentUser user, @NonNull PushTokenSource tokens, @NonNull PushTokenSink sink) {
        this.user = user;
        this.tokens = tokens;
        this.sink = sink;
    }

    public void registerCurrentToken() {
        if (isSignedIn()) {
            tokens.fetch(this::send);
        }
    }

    public void onNewToken(@NonNull String token) {
        send(token);
    }

    private void send(@NonNull String token) {
        if (isSignedIn()) {
            sink.register(token, IGNORE_RESULT);
        }
    }

    private boolean isSignedIn() {
        return user.userId() != null;
    }
}
