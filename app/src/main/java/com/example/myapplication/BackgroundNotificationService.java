package com.example.myapplication;

import android.app.*;
import android.content.*;
import android.os.*;

import androidx.core.app.NotificationCompat;

/** User-enabled, visible persistent connection; no Firebase or Google services. */
public class BackgroundNotificationService extends Service {
    static final String STOP = "stop";

    static boolean enabled(Context c) {
        return c.getSharedPreferences("background_notices", 0).getBoolean("enabled", false);
    }

    static void disable(Context c) {
        c.getSharedPreferences("background_notices", 0).edit().putBoolean("enabled", false).apply();
        c.stopService(new Intent(c, BackgroundNotificationService.class));
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if ((intent != null && STOP.equals(intent.getAction()))
                || !enabled(this)
                || !new TokenManager(this).isLoggedIn()
                || !androidx.core.app.NotificationManagerCompat.from(this)
                        .areNotificationsEnabled()) {
            getSharedPreferences("background_notices", 0)
                    .edit()
                    .putBoolean("enabled", false)
                    .apply();
            stopSelf();
            return START_NOT_STICKY;
        }
        RealtimeClient.channels(this);
        PendingIntent open =
                PendingIntent.getActivity(
                        this,
                        1,
                        new Intent(this, BackgroundNotificationsActivity.class),
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop =
                PendingIntent.getService(
                        this,
                        2,
                        new Intent(this, BackgroundNotificationService.class).setAction(STOP),
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification n =
                new NotificationCompat.Builder(this, "connection")
                        .setSmallIcon(R.drawable.ic_bell)
                        .setContentTitle("Global Success · nhận thông báo nền")
                        .setContentText("Duy trì kết nối. Nhấn để xem trạng thái hoặc tắt.")
                        .setOngoing(true)
                        .setContentIntent(open)
                        .addAction(0, "Tắt", stop)
                        .build();
        if (Build.VERSION.SDK_INT >= 34)
            startForeground(
                    701, n, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(701, n);
        RealtimeClient.get().background(true);
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        stopForeground(STOP_FOREGROUND_REMOVE);
        RealtimeClient.get().background(false);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
