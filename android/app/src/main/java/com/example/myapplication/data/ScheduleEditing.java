package com.example.myapplication.data;

import androidx.annotation.NonNull;

import com.example.myapplication.domain.schedule.Schedule;

/** Changes schedules. The backend pushes every change to the device's shadow. */
public interface ScheduleEditing {

    /** Creates the schedule if it has no id yet, otherwise replaces it. */
    void saveSchedule(@NonNull Schedule schedule, @NonNull DataCallback<Schedule> callback);

    void deleteSchedule(@NonNull String scheduleId, @NonNull DataCallback<Void> callback);

    void setEnabled(@NonNull String scheduleId, boolean enabled, @NonNull DataCallback<Schedule> callback);

    /** Cancels one run, or with {@link Schedule#NOT_SKIPPED} brings it back. */
    void setSkippedOccurrence(@NonNull String scheduleId, long occurrence, @NonNull DataCallback<Schedule> callback);
}
