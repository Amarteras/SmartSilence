package com.example.smartsilence;

import androidx.room.Database;
import androidx.room.RoomDatabase;

@Database(entities = {ClassScheduleEntity.class}, version = 1, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {
    public abstract ClassScheduleDao classScheduleDao();
}