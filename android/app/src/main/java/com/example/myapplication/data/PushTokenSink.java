package tues.sipy.app.data;

import androidx.annotation.NonNull;

public interface PushTokenSink {

    void register(@NonNull String token, @NonNull DataCallback<Void> callback);
}
