package tues.sipy.app.data;

import androidx.annotation.NonNull;

import tues.sipy.app.domain.schedule.Schedule;

public interface ScheduleEditing {

    void saveSchedule(@NonNull Schedule schedule, @NonNull DataCallback<Schedule> callback);

    void deleteSchedule(@NonNull String deviceId, @NonNull String scheduleId, @NonNull DataCallback<Void> callback);

    void setEnabled(@NonNull Schedule schedule, boolean enabled, @NonNull DataCallback<Schedule> callback);

    void skipNextWatering(@NonNull String deviceId, @NonNull DataCallback<Void> callback);

    void skipRun(@NonNull Schedule schedule, long runAt, @NonNull DataCallback<Void> callback);

    void undoSkipRun(@NonNull Schedule schedule, long runAt, @NonNull DataCallback<Void> callback);
}
