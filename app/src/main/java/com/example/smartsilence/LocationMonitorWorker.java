package com.example.smartsilence;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.location.Location;
import android.media.AudioManager;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.preference.PreferenceManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.tasks.Tasks;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class LocationMonitorWorker extends Worker {

    private static final double GEOFENCE_RADIUS_METERS = 500.0;
    private static final String PREFS_KEY_LAST_MUTED_STATE = "last_location_muted_state";

    public LocationMonitorWorker(@NonNull Context ctx, @NonNull WorkerParameters params) {
        super(ctx, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        boolean autoMuteEnabled = prefs.getBoolean("auto_mute", true);
        boolean overrideEnabled = prefs.getBoolean("override", false);
        boolean locationBasedEnabled = prefs.getBoolean("location_based", true);

        // If location-based muting is disabled, don't do anything
        if (!locationBasedEnabled || !autoMuteEnabled || overrideEnabled) {
            // If we were previously muted due to location, unmute now
            boolean wasMuted = prefs.getBoolean(PREFS_KEY_LAST_MUTED_STATE, false);
            if (wasMuted) {
                unmuteDevice(context);
                prefs.edit().putBoolean(PREFS_KEY_LAST_MUTED_STATE, false).apply();
            }
            return Result.success();
        }
        // Check location permission
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            return Result.retry(); // Retry later if permission not granted
        }
        try {
            // Get current location
            FusedLocationProviderClient locationClient = LocationServices.getFusedLocationProviderClient(context);
            Location currentLocation = Tasks.await(
                    locationClient.getLastLocation(),
                    5, TimeUnit.SECONDS
            );
            if (currentLocation == null) {
                return Result.retry(); // Location not available, retry later
            }
            // Check if device near any saved geofence
            DatabaseHelper db = new DatabaseHelper(context);
            String email = context.getSharedPreferences("UserSession", Context.MODE_PRIVATE)
                    .getString("email", "");
            Cursor geofences = db.getAllGeofences(email);
            
            boolean isNearGeofence = false;
            String nearbyLocationName = null;

            if (geofences != null && geofences.moveToFirst()) {
                try {
                    do {
                        double geofenceLat = geofences.getDouble(geofences.getColumnIndexOrThrow("latitude"));
                        double geofenceLon = geofences.getDouble(geofences.getColumnIndexOrThrow("longitude"));
                        String geofenceName = geofences.getString(geofences.getColumnIndexOrThrow("name"));

                        float[] distance = new float[1];
                        Location.distanceBetween(
                                currentLocation.getLatitude(),
                                currentLocation.getLongitude(),
                                geofenceLat,
                                geofenceLon,
                                distance
                        );

                        if (distance[0] < GEOFENCE_RADIUS_METERS) {
                            isNearGeofence = true;
                            nearbyLocationName = geofenceName;
                            break;
                        }
                    } while (geofences.moveToNext());
                } finally {
                    geofences.close();
                }
            }

            // Check previous state
            boolean wasMuted = prefs.getBoolean(PREFS_KEY_LAST_MUTED_STATE, false);

            if (isNearGeofence && !wasMuted) {
                // Entered geofence - mute device
                muteDevice(context);
                prefs.edit().putBoolean(PREFS_KEY_LAST_MUTED_STATE, true).apply();
                Notifier.send(context, "Location-Based Mute", 
                        "Phone muted - Near " + nearbyLocationName);
            } else if (!isNearGeofence && wasMuted) {
                // Left geofence - unmute device
                unmuteDevice(context);
                prefs.edit().putBoolean(PREFS_KEY_LAST_MUTED_STATE, false).apply();
                Notifier.send(context, "Location-Based Unmute", 
                        "Phone unmuted - Left geofence area");
            }

            return Result.success();

        } catch (ExecutionException | InterruptedException | TimeoutException e) {
            return Result.retry(); // Retry on error
        }
    }

    private void muteDevice(Context context) {
        Intent i = new Intent(context, SilentActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(i);
    }

    private void unmuteDevice(Context context) {
        Intent i = new Intent(context, UnsilentActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(i);
    }
}
