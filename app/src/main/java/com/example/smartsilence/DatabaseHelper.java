package com.example.smartsilence;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "student_db";
    private static final int DATABASE_VERSION = 8;   // user-scoped schedules/geofences

    private static final String TABLE_STUDENTS = "students";
    private static final String TABLE_GEOFENCES = "geofences";
    private static final String TABLE_SCHEDULES = "schedules";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        // ---- STUDENTS ----
        db.execSQL("CREATE TABLE " + TABLE_STUDENTS + "(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "email TEXT UNIQUE, " +
                "password TEXT, " +
                "name TEXT, " +
                "matric_no TEXT, " +
                "phone TEXT, " +
                "course TEXT)");

        // ---- GEOFENCES ----
        db.execSQL("CREATE TABLE " + TABLE_GEOFENCES + "(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "email TEXT, " +
                "name TEXT, " +
                "latitude REAL, " +
                "longitude REAL)");

        // ---- SCHEDULES ----
        db.execSQL("CREATE TABLE " + TABLE_SCHEDULES + "(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "email TEXT, " +
                "day TEXT, " +
                "subject TEXT, " +
                "time TEXT, " +
                "start_time INTEGER, " +
                "end_time INTEGER)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Migrate older installs without wiping user accounts
        if (oldVersion < 8) {
            // Add email column for user-scoping (existing rows will have empty email and won't show)
            try {
                db.execSQL("ALTER TABLE " + TABLE_GEOFENCES + " ADD COLUMN email TEXT");
            } catch (Exception ignored) {}
            try {
                db.execSQL("ALTER TABLE " + TABLE_SCHEDULES + " ADD COLUMN email TEXT");
            } catch (Exception ignored) {}
            return;
        }

        // Fallback (future schema changes)
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_STUDENTS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_GEOFENCES);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_SCHEDULES);
        onCreate(db);
    }

    // ===================== STUDENTS =====================

    public boolean registerStudent(String email, String password) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("email", email);
        cv.put("password", password);
        cv.put("name", "");
        cv.put("matric_no", "");
        cv.put("phone", "");
        cv.put("course", "");
        return db.insert(TABLE_STUDENTS, null, cv) != -1;
    }

    public Cursor loginStudent(String email, String password) {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM " + TABLE_STUDENTS + " WHERE email=? AND password=?",
                new String[]{email, password});
    }

    public Cursor getStudentByEmail(String email) {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM " + TABLE_STUDENTS + " WHERE email=?",
                new String[]{email});
    }

    public void updateStudentProfile(String email, String name, String matric, String phone, String course) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("name", name);
        cv.put("matric_no", matric);
        cv.put("phone", phone);
        cv.put("course", course);
        db.update(TABLE_STUDENTS, cv, "email=?", new String[]{email});
    }

    public void updatePassword(String email, String newPassword) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("password", newPassword);
        db.update(TABLE_STUDENTS, cv, "email=?", new String[]{email});
    }

    // ===================== GEOFENCES =====================

    public long insertGeofence(String email, String name, double latitude, double longitude) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("email", email);
        cv.put("name", name);
        cv.put("latitude", latitude);
        cv.put("longitude", longitude);
        return db.insert(TABLE_GEOFENCES, null, cv);
    }

    public Cursor getAllGeofences(String email) {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM " + TABLE_GEOFENCES + " WHERE email=?",
                new String[]{email});
    }

    public void deleteGeofence(int id) {
        getWritableDatabase().delete(TABLE_GEOFENCES, "id=?", new String[]{String.valueOf(id)});
    }

    // ===================== SCHEDULES =====================

    public void insertSchedule(String email, String day, String subject, String time, long start, long end) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("email", email);
        cv.put("day", day);
        cv.put("subject", subject);
        cv.put("time", time);
        cv.put("start_time", start);
        cv.put("end_time", end);
        db.insert(TABLE_SCHEDULES, null, cv);
    }

    public Cursor getAllSchedules(String email) {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM " + TABLE_SCHEDULES + " WHERE email=? ORDER BY " +
                        "CASE day " +
                        "WHEN 'Monday' THEN 1 " +
                        "WHEN 'Tuesday' THEN 2 " +
                        "WHEN 'Wednesday' THEN 3 " +
                        "WHEN 'Thursday' THEN 4 " +
                        "WHEN 'Friday' THEN 5 " +
                        "WHEN 'Saturday' THEN 6 " +
                        "WHEN 'Sunday' THEN 7 END, " +
                        "start_time",
                new String[]{email});
    }


    public Cursor getTodaySchedules(String email, String today) {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM " + TABLE_SCHEDULES + " WHERE email=? AND day=? ORDER BY start_time",
                new String[]{email, today});
    }

    public void deleteSchedule(int id) {
        getWritableDatabase().delete(TABLE_SCHEDULES, "id=?", new String[]{String.valueOf(id)});
    }

    public void updateSchedule(int id, String day, String subject, String time, long start, long end) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("day", day);
        cv.put("subject", subject);
        cv.put("time", time);
        cv.put("start_time", start);
        cv.put("end_time", end);
        db.update(TABLE_SCHEDULES, cv, "id=?", new String[]{String.valueOf(id)});
    }
}
