package com.example.smartsilence;

import android.content.Context;

import androidx.work.Data;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import java.util.Calendar;
import java.util.concurrent.TimeUnit;

public class AlarmHelper {

    public static void scheduleWeekly(Context ctx, String day,
                                      int sh, int sm,
                                      int eh, int em) {

        long start = getNextTime(day, sh, sm);
        long end   = getNextTime(day, eh, em);

        schedule(ctx, start - 5*60*1000, "REMIND");
        schedule(ctx, start, "MUTE");
        schedule(ctx, end, "UNMUTE");
    }

    private static void schedule(Context ctx, long time, String action) {
        long delay = time - System.currentTimeMillis();
        if (delay < 0) return;

        Data data = new Data.Builder()
                .putString("action", action)
                .build();

        OneTimeWorkRequest work =
                new OneTimeWorkRequest.Builder(MuteWorker.class)
                        .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                        .setInputData(data)
                        .build();

        WorkManager.getInstance(ctx).enqueue(work);
    }

    private static long getNextTime(String day, int h, int m) {
        Calendar cal = Calendar.getInstance();
        int target = getDay(day);
        while (cal.get(Calendar.DAY_OF_WEEK) != target)
            cal.add(Calendar.DAY_OF_YEAR, 1);

        cal.set(Calendar.HOUR_OF_DAY, h);
        cal.set(Calendar.MINUTE, m);
        cal.set(Calendar.SECOND, 0);

        if (cal.getTimeInMillis() < System.currentTimeMillis())
            cal.add(Calendar.DAY_OF_YEAR, 7);

        return cal.getTimeInMillis();
    }

    private static int getDay(String d) {
        switch (d) {
            case "Sunday": return Calendar.SUNDAY;
            case "Monday": return Calendar.MONDAY;
            case "Tuesday": return Calendar.TUESDAY;
            case "Wednesday": return Calendar.WEDNESDAY;
            case "Thursday": return Calendar.THURSDAY;
            case "Friday": return Calendar.FRIDAY;
            default: return Calendar.SATURDAY;
        }
    }
}
