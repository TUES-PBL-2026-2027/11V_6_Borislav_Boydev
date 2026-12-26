package tues.sipy.app.data;

import androidx.annotation.NonNull;

import tues.sipy.app.domain.schedule.Schedule;

public interface ScheduleEditing {

    void saveSchedule(@NonNull Schedule schedule, @NonNull DataCallback<Schedule> callback);

    void deleteSchedule(@NonNull String scheduleId, @NonNull DataCallback<Void> callback);

    void setEnabled(@NonNull String scheduleId, boolean enabled, @NonNull DataCallback<Schedule> callback);

    void setSkippedOccurrence(@NonNull String scheduleId, long occurrence, @NonNull DataCallback<Schedule> callback);
}
