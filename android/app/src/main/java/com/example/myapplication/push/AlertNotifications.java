package tues.sipy.app.push;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import tues.sipy.app.R;
import tues.sipy.app.ui.login.LoginActivity;

public final class AlertNotifications {

    private static final int ALERT_ID = 1;
    private static final int OPEN_APP_REQUEST = 0;

    private final Context context;

    public AlertNotifications(@NonNull Context context) {
        this.context = context.getApplicationContext();
    }

    public void createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(context.getString(R.string.alerts_channel_id),
                context.getString(R.string.alerts_channel_name), NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription(context.getString(R.string.alerts_channel_description));
        context.getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }

    public void show(@Nullable String title, @Nullable String body, @Nullable String device) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        NotificationCompat.Builder notification = new NotificationCompat.Builder(context,
                context.getString(R.string.alerts_channel_id))
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(ContextCompat.getColor(context, R.color.sipy_water))
                .setContentTitle(title == null ? context.getString(R.string.app_name) : title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(openApp());
        NotificationManagerCompat.from(context).notify(device, ALERT_ID, notification.build());
    }

    private PendingIntent openApp() {
        Intent intent = new Intent(context, LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(context, OPEN_APP_REQUEST, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
