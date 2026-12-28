package tues.sipy.app.push;

import androidx.annotation.NonNull;

import com.google.firebase.messaging.FirebaseMessaging;

public final class FirebasePushTokenSource implements PushTokenSource {

    @Override
    public void fetch(@NonNull Listener listener) {
        FirebaseMessaging.getInstance().getToken().addOnSuccessListener(listener::onToken);
    }
}
