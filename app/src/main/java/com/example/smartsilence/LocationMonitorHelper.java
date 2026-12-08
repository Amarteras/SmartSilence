package com.example.smartsilence;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

public class LocationMonitorHelper {

    private static final String LOCATION_MONITOR_WORK_NAME = "location_monitor_work";

    /**
     * Start periodic location monitoring if location-based muting is enabled
     */
    public static void startLocationMonitoring(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        boolean locationBasedEnabled = prefs.getBoolean("location_based", true);
        boolean autoMuteEnabled = prefs.getBoolean("auto_mute", true);
        if (locationBasedEnabled && autoMuteEnabled) {
            // Create constraints - require location to be available
            Constraints constraints = new Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.NOT_REQUIRED) // Location doesn't need network
                    .setRequiresBatteryNotLow(false)
                    .build();
            // Create periodic work request - check location every 15 minutes (minimum)
            PeriodicWorkRequest locationWork = new PeriodicWorkRequest.Builder(
                    LocationMonitorWorker.class,
                    15, TimeUnit.MINUTES, // Minimum interval (Android enforces minimum 15 minutes)
                    5, TimeUnit.MINUTES   // Flex interval
            )
                    .setConstraints(constraints)
                    .build();
            // Enqueue with REPLACE policy to update existing work
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    LOCATION_MONITOR_WORK_NAME,
                    ExistingPeriodicWorkPolicy.REPLACE,
                    locationWork
            );
            // Also trigger an immediate check
            triggerImmediateLocationCheck(context);
        } else {
            stopLocationMonitoring(context);
        }
    }
    
    /**
     * Trigger an immediate location check (one-time work)
     */
    public static void triggerImmediateLocationCheck(Context context) {
        androidx.work.OneTimeWorkRequest immediateCheck = 
                new androidx.work.OneTimeWorkRequest.Builder(LocationMonitorWorker.class)
                        .build();
        WorkManager.getInstance(context).enqueue(immediateCheck);
    }

    /**
     * Stop location monitoring
     */
    public static void stopLocationMonitoring(Context context) {
        WorkManager.getInstance(context).cancelUniqueWork(LOCATION_MONITOR_WORK_NAME);
    }

    /**
     * Update monitoring based on current settings
     */
    public static void updateLocationMonitoring(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        boolean locationBasedEnabled = prefs.getBoolean("location_based", true);
        boolean autoMuteEnabled = prefs.getBoolean("auto_mute", true);

        if (locationBasedEnabled && autoMuteEnabled) {
            startLocationMonitoring(context);
        } else {
            stopLocationMonitoring(context);
        }
    }
}
