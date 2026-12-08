package com.example.smartsilence;

import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;

import com.google.android.material.switchmaterial.SwitchMaterial;

public class SettingsFragment extends Fragment {

    private SwitchMaterial switchAutoMute, switchLocationBased, switchOverride;
    private SharedPreferences prefs;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_settings, container, false);

        switchAutoMute = view.findViewById(R.id.switch_auto_mute);
        switchLocationBased = view.findViewById(R.id.switch_location_based);
        switchOverride = view.findViewById(R.id.switch_override);

        prefs = PreferenceManager.getDefaultSharedPreferences(requireContext());

        // Load saved values
        switchAutoMute.setChecked(prefs.getBoolean("auto_mute", true));
        switchLocationBased.setChecked(prefs.getBoolean("location_based", true));
        switchOverride.setChecked(prefs.getBoolean("override", false));

        // ===============================
        // AUTO MUTE
        // ===============================
        switchAutoMute.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("auto_mute", isChecked).apply();

            if (isChecked) {
                try {
                    NotificationManager nm =
                            (NotificationManager) requireContext()
                                    .getSystemService(Context.NOTIFICATION_SERVICE);

                    // Only attempt to check DND access on supported API levels
                    if (nm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        // 🔥 This is REQUIRED for mute to work
                        if (!nm.isNotificationPolicyAccessGranted()) {
                            Toast.makeText(requireContext(),
                                    "Allow Do Not Disturb access for Smart Silence",
                                    Toast.LENGTH_LONG).show();

                            startActivity(new Intent(
                                    Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
                        }
                    }
                } catch (Exception e) {
                    // Fail-safe: don't crash the app if anything goes wrong here
                    Toast.makeText(requireContext(),
                            "Unable to check Do Not Disturb permission on this device",
                            Toast.LENGTH_SHORT).show();
                }

                // Send notification
                Notifier.send(requireContext(), "Auto-Mute Enabled",
                        "Your phone will be muted during scheduled classes");
                Toast.makeText(requireContext(), "Auto-Mute enabled", Toast.LENGTH_SHORT).show();
            } else {
                // Send notification
                Notifier.send(requireContext(), "Auto-Mute Disabled",
                        "Your phone will not be automatically muted");
                Toast.makeText(requireContext(), "Auto-Mute disabled", Toast.LENGTH_SHORT).show();
            }
            
            // Update location monitoring based on auto-mute setting
            LocationMonitorHelper.updateLocationMonitoring(requireContext());
        });

        // ===============================
        // LOCATION BASED
        // ===============================
        switchLocationBased.setOnCheckedChangeListener((b, v) -> {
            prefs.edit().putBoolean("location_based", v).apply();
            
            // Start or stop location monitoring based on toggle
            if (v) {
                LocationMonitorHelper.startLocationMonitoring(requireContext());
                Notifier.send(requireContext(), "Location-Based Muting Enabled", 
                        "Your phone will mute when near saved locations");
                Toast.makeText(requireContext(), "Location-Based Muting enabled", Toast.LENGTH_SHORT).show();
            } else {
                LocationMonitorHelper.stopLocationMonitoring(requireContext());
                
                // If device was muted due to location, unmute it
                boolean wasMuted = prefs.getBoolean("last_location_muted_state", false);
                if (wasMuted) {
                    android.content.Intent unmuteIntent = new android.content.Intent(requireContext(), UnsilentActivity.class);
                    unmuteIntent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                    requireContext().startActivity(unmuteIntent);
                    prefs.edit().putBoolean("last_location_muted_state", false).apply();
                }
                
                Notifier.send(requireContext(), "Location-Based Muting Disabled", 
                        "Your phone will not mute based on location");
                Toast.makeText(requireContext(), "Location-Based Muting disabled", Toast.LENGTH_SHORT).show();
            }
        });

        // ===============================
        // OVERRIDE (manual mode)

        // ===============================
        switchOverride.setOnCheckedChangeListener((b, v) -> {
            prefs.edit().putBoolean("override", v).apply();
            // Update location monitoring - override disables all auto-muting
            LocationMonitorHelper.updateLocationMonitoring(requireContext());

            if (v) {
                Notifier.send(requireContext(), "Manual Override Enabled",
                        "Auto-mute features are temporarily disabled");
                Toast.makeText(requireContext(), "Manual Override enabled", Toast.LENGTH_SHORT).show();
            } else {
                Notifier.send(requireContext(), "Manual Override Disabled",
                        "Auto-mute features are active again");
                Toast.makeText(requireContext(), "Manual Override disabled", Toast.LENGTH_SHORT).show();
            }
            
            // If override is enabled and device was muted by location, unmute it
            if (v) {
                boolean wasMuted = prefs.getBoolean("last_location_muted_state", false);
                if (wasMuted) {
                    android.content.Intent unmuteIntent = new android.content.Intent(requireContext(), UnsilentActivity.class);
                    unmuteIntent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                    requireContext().startActivity(unmuteIntent);
                    prefs.edit().putBoolean("last_location_muted_state", false).apply();
                }
            }
        });

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        requireActivity().setTitle("Settings");
    }
}
