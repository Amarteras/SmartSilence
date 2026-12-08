package com.example.smartsilence;

import android.database.Cursor;
import android.graphics.Color;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.fragment.app.Fragment;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

public class HomeFragment extends Fragment {

    private DatabaseHelper db;
    private TextView tvStatus, tvUpcoming, tvTomorrow;
    private String email;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_home, container, false);

        tvStatus = v.findViewById(R.id.tv_status);
        tvUpcoming = v.findViewById(R.id.tv_upcoming);
        tvTomorrow = v.findViewById(R.id.tv_tomorrow);

        db = new DatabaseHelper(requireContext());
        email = requireActivity()
                .getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
                .getString("email", "");

        showTodayAndTomorrow();
        updateStatus();

        return v;
    }

    private void showTodayAndTomorrow() {
        String today = new SimpleDateFormat("EEEE").format(new Date());

        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, 1);
        String tomorrow = new SimpleDateFormat("EEEE").format(cal.getTime());

        tvUpcoming.setText("Today:\n" + getClasses(today));
        tvTomorrow.setText("Tomorrow:\n" + getClasses(tomorrow));
    }

    private String getClasses(String day) {
        Cursor c = db.getTodaySchedules(email, day);
        StringBuilder sb = new StringBuilder();

        if (c != null && c.moveToFirst()) {
            do {
                sb.append("• ")
                        .append(c.getString(c.getColumnIndexOrThrow("subject")))
                        .append(" (")
                        .append(c.getString(c.getColumnIndexOrThrow("time")))
                        .append(")\n");
            } while (c.moveToNext());
        } else {
            sb.append("No classes");
        }
        if (c != null) c.close();
        return sb.toString();
    }

    private void updateStatus() {
        android.content.SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(requireContext());
        boolean autoMuteEnabled = prefs.getBoolean("auto_mute", true);
        boolean overrideEnabled = prefs.getBoolean("override", false);

        // Show status considering both auto-mute and override settings
        if (overrideEnabled) {
            tvStatus.setText("Auto-Mute: Disabled (Override)");
            tvStatus.setTextColor(Color.RED);
        } else if (autoMuteEnabled) {
            tvStatus.setText("Enabled");
            tvStatus.setTextColor(Color.parseColor("#0066CC")); // Use app's primary blue color
        } else {
            tvStatus.setText("Disabled");
            tvStatus.setTextColor(Color.RED);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        updateStatus();
        showTodayAndTomorrow();
    }
}
