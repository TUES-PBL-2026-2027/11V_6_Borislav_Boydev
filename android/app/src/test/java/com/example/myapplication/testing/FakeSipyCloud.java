package tues.sipy.app.testing;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.core.ResultDispatcher;
import tues.sipy.app.data.DataCallback;
import tues.sipy.app.data.DataError;
import tues.sipy.app.data.DeviceSource;
import tues.sipy.app.data.ScheduleEditing;
import tues.sipy.app.data.ScheduleSource;
import tues.sipy.app.domain.device.Device;
import tues.sipy.app.domain.schedule.Schedule;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class FakeSipyCloud implements DeviceSource, ScheduleSource, ScheduleEditing {

    private final Map<String, Device> devices = new LinkedHashMap<>();
    private final Map<String, Schedule> schedules = new LinkedHashMap<>();
    private final Map<String, Device> claimable = new LinkedHashMap<>();
    private final List<String> skipRequests = new ArrayList<>();
    private final List<String> claimRequests = new ArrayList<>();
    private final List<String> runSkipRequests = new ArrayList<>();
    private final ResultDispatcher dispatcher;
    @Nullable private DataError nextError;
    private int lastScheduleId;

    public FakeSipyCloud(@NonNull ResultDispatcher dispatcher) {
        this.dispatcher = dispatcher;
    }

    public void addDevice(@NonNull Device device) {
        devices.put(device.id(), device);
    }

    @NonNull
    public Schedule addSchedule(@NonNull Schedule schedule) {
        lastScheduleId++;
        Schedule stored = schedule.withId("schedule-" + lastScheduleId);
        schedules.put(stored.requireId(), stored);
        return stored;
    }

    public void makeClaimable(@NonNull String code, @NonNull Device device) {
        claimable.put(code, device);
    }

    @NonNull
    public List<String> claimRequests() {
        return claimRequests;
    }

    @NonNull
    public List<String> runSkipRequests() {
        return runSkipRequests;
    }

    public boolean hasDevice(@NonNull String deviceId) {
        return devices.containsKey(deviceId);
    }

    public void failNext(@NonNull DataError error) {
        nextError = error;
    }

    @NonNull
    public List<String> skipRequests() {
        return skipRequests;
    }

    @Override
    public void getDevices(@NonNull DataCallback<List<Device>> callback) {
        respond(callback, new ArrayList<>(devices.values()));
    }

    @Override
    public void claimDevice(@NonNull String code, @NonNull DataCallback<Device> callback) {
        claimRequests.add(code);
        if (takeError(callback)) {
            return;
        }
        Device device = claimable.remove(code);
        if (device == null) {
            fail(callback, DataError.NOT_FOUND);
            return;
        }
        devices.put(device.id(), device);
        respond(callback, device);
    }

    @Override
    public void removeDevice(@NonNull String deviceId, @NonNull DataCallback<Void> callback) {
        if (takeError(callback)) {
            return;
        }
        if (devices.remove(deviceId) == null) {
            fail(callback, DataError.NOT_FOUND);
            return;
        }
        respond(callback, null);
    }

    @Override
    public void getSchedules(@NonNull String deviceId, @NonNull DataCallback<List<Schedule>> callback) {
        List<Schedule> found = new ArrayList<>();
        for (Schedule schedule : schedules.values()) {
            if (schedule.deviceId().equals(deviceId)) {
                found.add(schedule);
            }
        }
        respond(callback, found);
    }

    @Override
    public void getSchedule(@NonNull String deviceId, @NonNull String scheduleId,
                            @NonNull DataCallback<Schedule> callback) {
        Schedule schedule = schedules.get(scheduleId);
        if (schedule == null || !schedule.deviceId().equals(deviceId)) {
            fail(callback, DataError.NOT_FOUND);
            return;
        }
        respond(callback, schedule);
    }

    @Override
    public void saveSchedule(@NonNull Schedule schedule, @NonNull DataCallback<Schedule> callback) {
        if (takeError(callback)) {
            return;
        }
        Schedule stored = schedule.id() == null ? addSchedule(schedule) : schedule;
        schedules.put(stored.requireId(), stored);
        respond(callback, stored);
    }

    @Override
    public void deleteSchedule(@NonNull String deviceId, @NonNull String scheduleId,
                               @NonNull DataCallback<Void> callback) {
        if (takeError(callback)) {
            return;
        }
        if (schedules.remove(scheduleId) == null) {
            fail(callback, DataError.NOT_FOUND);
            return;
        }
        respond(callback, null);
    }

    @Override
    public void setEnabled(@NonNull Schedule schedule, boolean enabled, @NonNull DataCallback<Schedule> callback) {
        saveSchedule(schedule.withEnabled(enabled), callback);
    }

    @Override
    public void skipNextWatering(@NonNull String deviceId, @NonNull DataCallback<Void> callback) {
        if (takeError(callback)) {
            return;
        }
        skipRequests.add(deviceId);
        respond(callback, null);
    }

    @Override
    public void skipRun(@NonNull Schedule schedule, long runAt, @NonNull DataCallback<Void> callback) {
        changeSkippedRun(schedule, runAt, true, callback);
    }

    @Override
    public void undoSkipRun(@NonNull Schedule schedule, long runAt, @NonNull DataCallback<Void> callback) {
        changeSkippedRun(schedule, runAt, false, callback);
    }

    private void changeSkippedRun(Schedule schedule, long runAt, boolean skip, DataCallback<Void> callback) {
        runSkipRequests.add((skip ? "skip " : "undo ") + schedule.requireId() + " " + runAt);
        if (takeError(callback)) {
            return;
        }
        Schedule stored = schedules.get(schedule.requireId());
        if (stored == null) {
            fail(callback, DataError.NOT_FOUND);
            return;
        }
        Set<Long> skipped = new HashSet<>(stored.skippedRuns());
        if (skip) {
            skipped.add(runAt);
        } else {
            skipped.remove(runAt);
        }
        schedules.put(stored.requireId(), new Schedule(stored.id(), stored.deviceId(), stored.name(),
                stored.startMinute(), stored.interval(), stored.durationMinutes(), stored.enabled(),
                stored.anchorDay(), skipped));
        respond(callback, null);
    }

    private <T> void respond(DataCallback<T> callback, @Nullable T value) {
        if (takeError(callback)) {
            return;
        }
        dispatcher.dispatch(() -> callback.onSuccess(value));
    }

    private boolean takeError(DataCallback<?> callback) {
        if (nextError == null) {
            return false;
        }
        DataError error = nextError;
        nextError = null;
        fail(callback, error);
        return true;
    }

    private void fail(DataCallback<?> callback, DataError error) {
        dispatcher.dispatch(() -> callback.onError(error));
    }
}
