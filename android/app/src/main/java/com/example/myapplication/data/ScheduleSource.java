package tues.sipy.app.data;

import androidx.annotation.NonNull;

import tues.sipy.app.domain.schedule.Schedule;

import java.util.List;

public interface ScheduleSource {

    void getSchedules(@NonNull String deviceId, @NonNull DataCallback<List<Schedule>> callback);

    void getSchedule(@NonNull String deviceId, @NonNull String scheduleId, @NonNull DataCallback<Schedule> callback);
}
