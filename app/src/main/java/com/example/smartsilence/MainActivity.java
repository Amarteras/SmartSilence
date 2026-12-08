package com.example.smartsilence;

import android.Manifest;
import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.WindowCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class MainActivity extends AppCompatActivity {

    private static final int REQUEST_PERMISSIONS = 1001;
    private static final String PREFS_APP = "AppPrefs";
    private static final String KEY_ONBOARDING_SHOWN_PREFIX = "onboarding_shown_";

    private BottomNavigationView bottomNavigationView;
    private NavController navController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Check if user is logged in
        SharedPreferences prefs = getSharedPreferences("UserSession", MODE_PRIVATE);
        String email = prefs.getString("email", null);
        if (email == null) {
            // User not logged in, redirect to login
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        
        // Enable edge-to-edge display
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        
        setContentView(R.layout.activity_main);
        
        // Handle window insets for toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        ViewCompat.setOnApplyWindowInsetsListener(toolbar, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(v.getPaddingLeft(), systemBars.top, v.getPaddingRight(), v.getPaddingBottom());
            return insets;
        });

        setSupportActionBar(toolbar);

        bottomNavigationView = findViewById(R.id.bottom_nav);

        NavHostFragment navHostFragment =
                (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.nav_host_fragment);

        if (navHostFragment != null) {
            navController = navHostFragment.getNavController();
            NavigationUI.setupActionBarWithNavController(this, navController);
            NavigationUI.setupWithNavController(bottomNavigationView, navController);

            // Fix: if user is on a nested screen (e.g., Settings from Profile),
            // tapping a bottom tab should immediately go to that tab destination.
            bottomNavigationView.setOnItemSelectedListener(item -> {
                int destId = item.getItemId();

                // If that destination is already somewhere in the back stack, pop to it.
                if (navController.popBackStack(destId, false)) {
                    return true;
                }

                // Otherwise, navigate normally.
                return NavigationUI.onNavDestinationSelected(item, navController);
            });

            // Optional UX: re-tapping the same tab also pops back to its root.
            bottomNavigationView.setOnItemReselectedListener(item ->
                    navController.popBackStack(item.getItemId(), false));
        }

        // Create notification channel (REQUIRED for alarms)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    "smart_silence_channel",
                    "Smart Silence",
                    NotificationManager.IMPORTANCE_HIGH
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }

        // Request runtime permissions FIRST
        requestNecessaryPermissions();

        // Request Do Not Disturb permission
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && nm != null && !nm.isNotificationPolicyAccessGranted()) {
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
        }

        // Request exact alarm permission
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager alarmManager = (AlarmManager) getSystemService(ALARM_SERVICE);
            if (alarmManager != null && !alarmManager.canScheduleExactAlarms()) {
                startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM));
            }
        }

        // Start location monitoring if enabled
        LocationMonitorHelper.updateLocationMonitoring(this);

        // Show onboarding instructions for first-time users (step-by-step)
        showOnboardingIfNeeded();
    }

    private void showOnboardingIfNeeded() {
        SharedPreferences appPrefs = getSharedPreferences(PREFS_APP, MODE_PRIVATE);
        String email = getSharedPreferences("UserSession", MODE_PRIVATE).getString("email", "");
        String key = KEY_ONBOARDING_SHOWN_PREFIX + email;
        boolean shown = appPrefs.getBoolean(key, false);
        if (shown) return;

        // Start on Home tab for the tour
        if (bottomNavigationView != null) {
            bottomNavigationView.setSelectedItemId(R.id.homeFragment);
        }
        showOnboardingStep(0);
    }

    private void showOnboardingStep(int step) {
        SharedPreferences appPrefs = getSharedPreferences(PREFS_APP, MODE_PRIVATE);
        String email = getSharedPreferences("UserSession", MODE_PRIVATE).getString("email", "");
        String key = KEY_ONBOARDING_SHOWN_PREFIX + email;

        final int[] tabIds = new int[]{
                R.id.homeFragment,
                R.id.scheduleFragment,
                R.id.locationFragment,
                R.id.profileFragment
        };

        final int[] titleIds = new int[]{
                R.string.onboarding_step_home_title,
                R.string.onboarding_step_schedule_title,
                R.string.onboarding_step_location_title,
                R.string.onboarding_step_profile_title
        };

        final int[] messageIds = new int[]{
                R.string.onboarding_step_home_message,
                R.string.onboarding_step_schedule_message,
                R.string.onboarding_step_location_message,
                R.string.onboarding_step_profile_message
        };

        if (step < 0 || step >= tabIds.length) {
            appPrefs.edit().putBoolean(key, true).apply();
            return;
        }

        // Switch to the tab for this step so the user sees it
        if (bottomNavigationView != null) {
            bottomNavigationView.setSelectedItemId(tabIds[step]);
        }

        boolean isLast = (step == tabIds.length - 1);

        MaterialAlertDialogBuilder b = new MaterialAlertDialogBuilder(this)
                .setTitle(getString(titleIds[step]))
                .setMessage(getString(messageIds[step]))
                .setCancelable(false)
                .setNegativeButton(getString(R.string.onboarding_skip), (d, w) -> {
                    appPrefs.edit().putBoolean(key, true).apply();
                    d.dismiss();
                });

        if (isLast) {
            b.setPositiveButton(getString(R.string.onboarding_finish), (d, w) -> {
                appPrefs.edit().putBoolean(key, true).apply();
                d.dismiss();
            });
        } else {
            b.setPositiveButton(getString(R.string.onboarding_next), (d, w) -> {
                d.dismiss();
                showOnboardingStep(step + 1);
            });
        }

        b.show();
    }

    @Override
    public boolean onSupportNavigateUp() {
        NavHostFragment navHostFragment =
                (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.nav_host_fragment);
        if (navHostFragment != null) {
            NavController navController = navHostFragment.getNavController();
            return navController.navigateUp() || super.onSupportNavigateUp();
        }
        return super.onSupportNavigateUp();
    }

    private void requestNecessaryPermissions() {
        String[] perms = new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.POST_NOTIFICATIONS
        };

        boolean need = false;
        for (String p : perms) {
            if (ContextCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) {
                need = true;
                break;
            }
        }

        if (need) {
            ActivityCompat.requestPermissions(this, perms, REQUEST_PERMISSIONS);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
    }
}
