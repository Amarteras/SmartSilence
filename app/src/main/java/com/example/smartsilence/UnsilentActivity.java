package com.example.smartsilence;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;

public class UnsilentActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        // Disable DND if allowed
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (nm != null && nm.isNotificationPolicyAccessGranted()) {
                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL);
            }
        }

        // Restore sound
        if (am != null) {
            am.setRingerMode(AudioManager.RINGER_MODE_NORMAL);
        }

        finish();
    }
}
