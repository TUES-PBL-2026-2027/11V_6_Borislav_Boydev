package tues.sipy.app.data.fake;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.auth.CurrentUser;
import tues.sipy.app.core.Clock;
import tues.sipy.app.core.ResultDispatcher;
import tues.sipy.app.data.DataCallback;
import tues.sipy.app.data.DataError;
import tues.sipy.app.data.DeviceEditing;
import tues.sipy.app.data.DeviceRegistration;
import tues.sipy.app.data.DeviceSource;
import tues.sipy.app.data.ScheduleEditing;
import tues.sipy.app.data.ScheduleSource;
import tues.sipy.app.domain.device.Device;
import tues.sipy.app.domain.device.DeviceCode;
import tues.sipy.app.domain.schedule.Schedule;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class FakeSipyCloud
        implements DeviceSource, DeviceRegistration, DeviceEditing, ScheduleSource, ScheduleEditing {

    private static final class Unit {
        final String secret;
        @Nullable String owner;
        String name = "";

        Unit(String secret) {
            this.secret = secret;
        }
    }

    private final Map<String, Unit> units = new LinkedHashMap<>();
    private final Map<String, Schedule> schedules = new LinkedHashMap<>();
    private final CurrentUser currentUser;
    private final Clock clock;
    private final ResultDispatcher dispatcher;
    private int lastScheduleId;

    public FakeSipyCloud(@NonNull CurrentUser currentUser, @NonNull Clock clock,
                         @NonNull ResultDispatcher dispatcher) {
        this.currentUser = currentUser;
        this.clock = clock;
        this.dispatcher = dispatcher;
    }

    public void manufacture(@NonNull DeviceCode code) {
        units.put(code.deviceId(), new Unit(code.secret()));
    }

    public void assign(@NonNull String deviceId, @NonNull String owner, @NonNull String name) {
        Unit unit = units.get(deviceId);
        if (unit == null) {
            throw new IllegalArgumentException("No such device: " + deviceId);
        }
        unit.owner = owner;
        unit.name = name;
    }

    @NonNull
    public Schedule addSchedule(@NonNull Schedule schedule) {
        lastScheduleId++;
        Schedule stored = schedule.withId("schedule-" + lastScheduleId);
        schedules.put(stored.requireId(), stored);
        return stored;
    }

    @Override
    public void getDevices(@NonNull DataCallback<List<Device>> callback) {
        String user = currentUser.userId();
        if (user == null) {
            fail(callback, DataError.NOT_SIGNED_IN);
            return;
        }
        List<Device> owned = new ArrayList<>();
        for (Map.Entry<String, Unit> entry : units.entrySet()) {
            if (user.equals(entry.getValue().owner)) {
                owned.add(toDevice(entry.getKey(), entry.getValue()));
            }
        }
        succeed(callback, owned);
    }

    @Override
    public void getDevice(@NonNull String deviceId, @NonNull DataCallback<Device> callback) {
        DataError denied = checkDevice(deviceId);
        if (denied != null) {
            fail(callback, denied);
            return;
        }
        succeed(callback, toDevice(deviceId, units.get(deviceId)));
    }

    @Override
    public void claimDevice(@NonNull DeviceCode code, @NonNull String name, @NonNull DataCallback<Device> callback) {
        String user = currentUser.userId();
        Unit unit = units.get(code.deviceId());
        if (user == null) {
            fail(callback, DataError.NOT_SIGNED_IN);
        } else if (unit == null || !unit.secret.equals(code.secret())) {
            fail(callback, DataError.INVALID_DEVICE_CODE);
        } else if (unit.owner != null) {
            fail(callback, DataError.DEVICE_ALREADY_CLAIMED);
        } else {
            assign(code.deviceId(), user, name);
            succeed(callback, toDevice(code.deviceId(), unit));
        }
    }

    @Override
    public void renameDevice(@NonNull String deviceId, @NonNull String name, @NonNull DataCallback<Device> callback) {
        DataError denied = checkDevice(deviceId);
        if (denied != null) {
            fail(callback, denied);
            return;
        }
        Unit unit = units.get(deviceId);
        unit.name = name;
        succeed(callback, toDevice(deviceId, unit));
    }

    @Override
    public void removeDevice(@NonNull String deviceId, @NonNull DataCallback<Void> callback) {
        DataError denied = checkDevice(deviceId);
        if (denied != null) {
            fail(callback, denied);
            return;
        }
        units.get(deviceId).owner = null;
        Iterator<Schedule> all = schedules.values().iterator();
        while (all.hasNext()) {
            if (all.next().deviceId().equals(deviceId)) {
                all.remove();
            }
        }
        succeed(callback, null);
    }

    @Override
    public void getSchedules(@NonNull String deviceId, @NonNull DataCallback<List<Schedule>> callback) {
        DataError denied = checkDevice(deviceId);
        if (denied != null) {
            fail(callback, denied);
            return;
        }
        List<Schedule> found = new ArrayList<>();
        for (Schedule schedule : schedules.values()) {
            if (schedule.deviceId().equals(deviceId)) {
                found.add(schedule);
            }
        }
        succeed(callback, found);
    }

    @Override
    public void getSchedule(@NonNull String scheduleId, @NonNull DataCallback<Schedule> callback) {
        DataError denied = checkSchedule(scheduleId);
        if (denied != null) {
            fail(callback, denied);
            return;
        }
        succeed(callback, schedules.get(scheduleId));
    }

    @Override
    public void saveSchedule(@NonNull Schedule schedule, @NonNull DataCallback<Schedule> callback) {
        DataError denied = checkDevice(schedule.deviceId());
        if (denied == null && schedule.id() != null) {
            denied = checkSchedule(schedule.id());
        }
        if (denied != null) {
            fail(callback, denied);
            return;
        }
        if (schedule.id() == null) {
            succeed(callback, addSchedule(schedule));
        } else {
            store(schedule, callback);
        }
    }

    @Override
    public void deleteSchedule(@NonNull String scheduleId, @NonNull DataCallback<Void> callback) {
        DataError denied = checkSchedule(scheduleId);
        if (denied != null) {
            fail(callback, denied);
            return;
        }
        schedules.remove(scheduleId);
        succeed(callback, null);
    }

    @Override
    public void setEnabled(@NonNull String scheduleId, boolean enabled, @NonNull DataCallback<Schedule> callback) {
        DataError denied = checkSchedule(scheduleId);
        if (denied != null) {
            fail(callback, denied);
            return;
        }
        store(schedules.get(scheduleId).withEnabled(enabled), callback);
    }

    @Override
    public void setSkippedOccurrence(@NonNull String scheduleId, long occurrence,
                                     @NonNull DataCallback<Schedule> callback) {
        DataError denied = checkSchedule(scheduleId);
        if (denied != null) {
            fail(callback, denied);
            return;
        }
        store(schedules.get(scheduleId).withSkippedOccurrence(occurrence), callback);
    }

    private void store(Schedule schedule, DataCallback<Schedule> callback) {
        schedules.put(schedule.requireId(), schedule);
        succeed(callback, schedule);
    }

    @Nullable
    private DataError checkDevice(String deviceId) {
        String user = currentUser.userId();
        if (user == null) {
            return DataError.NOT_SIGNED_IN;
        }
        Unit unit = units.get(deviceId);
        return unit != null && user.equals(unit.owner) ? null : DataError.NOT_FOUND;
    }

    @Nullable
    private DataError checkSchedule(String scheduleId) {
        if (currentUser.userId() == null) {
            return DataError.NOT_SIGNED_IN;
        }
        Schedule schedule = schedules.get(scheduleId);
        return schedule == null ? DataError.NOT_FOUND : checkDevice(schedule.deviceId());
    }

    private Device toDevice(String id, Unit unit) {
        return new Device(id, unit.name, clock.nowMillis());
    }

    private <T> void succeed(DataCallback<T> callback, @Nullable T value) {
        dispatcher.dispatch(() -> callback.onSuccess(value));
    }

    private void fail(DataCallback<?> callback, DataError error) {
        dispatcher.dispatch(() -> callback.onError(error));
    }
}
