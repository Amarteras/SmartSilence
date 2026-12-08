package com.example.smartsilence;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;

import androidx.preference.PreferenceManager;

public class SilentActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Check if auto-mute is enabled and override is not enabled
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
        boolean autoMuteEnabled = prefs.getBoolean("auto_mute", true);
        boolean overrideEnabled = prefs.getBoolean("override", false);

        // If auto-mute is disabled or override is enabled, don't mute
        // Note: LocationMonitorWorker already checks both auto-mute and location-based before calling this
        if (!autoMuteEnabled || overrideEnabled) {
            finish();
            return;
        }

        AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        // Enable DND if allowed
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (nm != null && nm.isNotificationPolicyAccessGranted()) {
                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_NONE);
            }
        }

        // Force silent mode
        if (am != null) {
            am.setRingerMode(AudioManager.RINGER_MODE_SILENT);
        }

        finish(); // Close immediately (invisible)
    }
}
