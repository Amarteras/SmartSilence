package com.example.smartsilence;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface ClassScheduleDao {
    @Insert
    void insertAll(List<ClassScheduleEntity> schedules);

    @Query("SELECT * FROM class_schedules")
    List<ClassScheduleEntity> getAll();
}