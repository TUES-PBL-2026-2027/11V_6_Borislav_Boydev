package tues.sipy.app.push;

import androidx.annotation.NonNull;

import tues.sipy.app.AppContainer;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

public final class SipyMessagingService extends FirebaseMessagingService {

    private static final String DEVICE_KEY = "device";

    @Override
    public void onNewToken(@NonNull String token) {
        AppContainer.from(this).pushRegistrar().onNewToken(token);
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        RemoteMessage.Notification notification = message.getNotification();
        if (notification == null) {
            return;
        }
        AppContainer.from(this).alerts().show(notification.getTitle(), notification.getBody(),
                message.getData().get(DEVICE_KEY));
    }
}
