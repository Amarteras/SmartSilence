package com.example.smartsilence;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

public class MuteService extends Service {

    private static final String CHANNEL = "smart_silence_channel";

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();

        // Foreground notification (required for Android 8+)
        Notification n = new NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Smart Silence")
                .setContentText("Monitoring class schedule")
                .setOngoing(true)
                .build();

        startForeground(1, n);
    }

    @Override
    public int onStartCommand(Intent i, int flags, int id) {

        if (i == null || i.getAction() == null)
            return START_STICKY;

        String action = i.getAction();

        NotificationManager nm =
                (NotificationManager) getSystemService(NOTIFICATION_SERVICE);

        // If user did not grant DND permission, open settings
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                !nm.isNotificationPolicyAccessGranted()) {

            Intent intent = new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            return START_STICKY;
        }

        switch (action) {

            case "REMIND":
                notify("Class Soon", "Your class starts in 5 minutes");
                break;

            case "MUTE":
                // Do nothing here – handled by SilentActivity via WorkManager
                break;

            case "UNMUTE":
                // Do nothing here – handled by UnsilentActivity via WorkManager
                break;

        }

        return START_STICKY;
    }

    private void notify(String title, String msg) {
        Notification n = new NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(msg)
                .setAutoCancel(true)
                .build();

        ((NotificationManager) getSystemService(NOTIFICATION_SERVICE))
                .notify((int) System.currentTimeMillis(), n);
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel c = new NotificationChannel(
                    CHANNEL,
                    "Smart Silence",
                    NotificationManager.IMPORTANCE_HIGH
            );
            getSystemService(NotificationManager.class)
                    .createNotificationChannel(c);
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent i) {
        return null;
    }
}
