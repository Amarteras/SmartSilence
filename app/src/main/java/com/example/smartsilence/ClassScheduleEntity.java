package com.example.smartsilence;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "class_schedules")
public class ClassScheduleEntity {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public long startTime;
    public long endTime;
    public String location;

    public ClassScheduleEntity(long startTime, long endTime, String location) {
        this.startTime = startTime;
        this.endTime = endTime;
        this.location = location;
    }
}