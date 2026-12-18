package com.example.myapplication.data;

import androidx.annotation.NonNull;

import com.example.myapplication.domain.schedule.Schedule;

import java.util.List;

/** Reads a device's watering schedules. */
public interface ScheduleSource {

    void getSchedules(@NonNull String deviceId, @NonNull DataCallback<List<Schedule>> callback);

    void getSchedule(@NonNull String scheduleId, @NonNull DataCallback<Schedule> callback);
}
