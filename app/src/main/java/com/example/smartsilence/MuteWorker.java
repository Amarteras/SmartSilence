package com.example.smartsilence;

import android.Manifest;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.location.Location;
import android.media.AudioManager;
import android.provider.Settings;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.preference.PreferenceManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

public class MuteWorker extends Worker {

    public MuteWorker(@NonNull Context ctx, @NonNull WorkerParameters params) {
        super(ctx, params);
    }

    @NonNull
    @Override
    public Result doWork() {

        String action = getInputData().getString("action");
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
        boolean autoMuteEnabled = prefs.getBoolean("auto_mute", true);
        boolean overrideEnabled = prefs.getBoolean("override", false);

        if ("REMIND".equals(action)) {
            Notifier.send(getApplicationContext(),
                    "Class Soon", "Your class starts in 5 minutes");
        }

        if ("MUTE".equals(action)) {
            // Only mute if auto-mute is enabled and override is not enabled
            if (autoMuteEnabled && !overrideEnabled) {
                Intent i = new Intent(getApplicationContext(), SilentActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                getApplicationContext().startActivity(i);

                Notifier.send(getApplicationContext(),
                        "Class Start", "Phone On Silence");
            } else {
                // Auto-mute is disabled, just send a notification
                Notifier.send(getApplicationContext(),
                        "Class Start", "Auto-mute is disabled");
            }
        }

        if ("UNMUTE".equals(action)) {
            Intent i = new Intent(getApplicationContext(), UnsilentActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getApplicationContext().startActivity(i);

            Notifier.send(getApplicationContext(),
                    "Class Ended", "Phone unmuted");
        }

        return Result.success();
    }

    private void muteIfNear() {
        // Check if auto-mute is enabled and override is not enabled
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
        boolean autoMuteEnabled = prefs.getBoolean("auto_mute", true);
        boolean overrideEnabled = prefs.getBoolean("override", false);
        boolean locationBasedEnabled = prefs.getBoolean("location_based", true);

        // If auto-mute is disabled, override is enabled, or location-based is disabled, don't mute
        if (!autoMuteEnabled || overrideEnabled || !locationBasedEnabled) {
            return;
        }

        if (ContextCompat.checkSelfPermission(
                getApplicationContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
        ) != android.content.pm.PackageManager.PERMISSION_GRANTED) return;

        FusedLocationProviderClient fl =
                LocationServices.getFusedLocationProviderClient(getApplicationContext());

        fl.getLastLocation().addOnSuccessListener(loc -> {
            if (loc == null) return;

            double campusLat = 3.0649;
            double campusLng = 101.5031;

            float[] r = new float[1];
            Location.distanceBetween(
                    loc.getLatitude(), loc.getLongitude(),
                    campusLat, campusLng, r
            );

            if (r[0] < 500) {
                AudioManager am =
                        (AudioManager) getApplicationContext()
                                .getSystemService(Context.AUDIO_SERVICE);

                am.setRingerMode(AudioManager.RINGER_MODE_SILENT);

                Notifier.send(getApplicationContext(),
                        "Class Started", "Phone muted");
            }
        });
    }
}
