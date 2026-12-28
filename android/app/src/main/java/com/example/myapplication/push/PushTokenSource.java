package tues.sipy.app.push;

import androidx.annotation.NonNull;

public interface PushTokenSource {

    void fetch(@NonNull Listener listener);

    interface Listener {

        void onToken(@NonNull String token);
    }
}
