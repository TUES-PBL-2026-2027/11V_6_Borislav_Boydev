package tues.sipy.app.data.remote;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.core.Clock;
import tues.sipy.app.data.DataCallback;
import tues.sipy.app.data.DataError;
import tues.sipy.app.data.ScheduleEditing;
import tues.sipy.app.data.ScheduleSource;
import tues.sipy.app.data.remote.dto.Json;
import tues.sipy.app.data.remote.dto.ScheduleDto;
import tues.sipy.app.data.remote.dto.WateringDto;
import tues.sipy.app.domain.schedule.Schedule;
import tues.sipy.app.domain.schedule.ScheduleTimes;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import okhttp3.HttpUrl;

public final class RemoteScheduleRepository implements ScheduleSource, ScheduleEditing {

    private static final String WATERINGS_LIMIT = "20";
    private static final String SKIPS = "skips";
    private static final String RUN_AT = "run_at";

    private final SipyApi api;
    private final Clock clock;

    public RemoteScheduleRepository(@NonNull SipyApi api, @NonNull Clock clock) {
        this.api = api;
        this.clock = clock;
    }

    @Override
    public void getSchedules(@NonNull String deviceId, @NonNull DataCallback<List<Schedule>> callback) {
        api.get(api.url("devices", deviceId, "waterings").addQueryParameter("limit", WATERINGS_LIMIT).build(),
                json -> Json.list(json, "waterings", WateringDto::from),
                new DataCallback<List<WateringDto>>() {
                    @Override
                    public void onSuccess(@Nullable List<WateringDto> waterings) {
                        loadSchedules(deviceId, waterings == null ? new ArrayList<>() : waterings, callback);
                    }

                    @Override
                    public void onError(@NonNull DataError error) {
                        callback.onError(error);
                    }
                });
    }

    @Override
    public void getSchedule(@NonNull String deviceId, @NonNull String scheduleId,
                            @NonNull DataCallback<Schedule> callback) {
        getSchedules(deviceId, new DataCallback<List<Schedule>>() {
            @Override
            public void onSuccess(@Nullable List<Schedule> schedules) {
                for (Schedule schedule : schedules == null ? new ArrayList<Schedule>() : schedules) {
                    if (scheduleId.equals(schedule.id())) {
                        callback.onSuccess(schedule);
                        return;
                    }
                }
                callback.onError(DataError.NOT_FOUND);
            }

            @Override
            public void onError(@NonNull DataError error) {
                callback.onError(error);
            }
        });
    }

    @Override
    public void saveSchedule(@NonNull Schedule schedule, @NonNull DataCallback<Schedule> callback) {
        JSONObject body;
        try {
            body = DtoMapper.toDto(schedule).toJson();
        } catch (JSONException e) {
            callback.onError(DataError.UNKNOWN);
            return;
        }
        String id = schedule.id();
        ResponseParser<Schedule> parser = json ->
                DtoMapper.toSchedule(ScheduleDto.from(json), schedule.deviceId(), schedule.anchorDay());
        if (id == null) {
            api.post(api.url("devices", schedule.deviceId(), "schedules").build(), body, parser, callback);
        } else {
            api.put(api.url("devices", schedule.deviceId(), "schedules", id).build(), body, parser, callback);
        }
    }

    @Override
    public void deleteSchedule(@NonNull String deviceId, @NonNull String scheduleId,
                               @NonNull DataCallback<Void> callback) {
        api.delete(api.url("devices", deviceId, "schedules", scheduleId).build(), callback);
    }

    @Override
    public void setEnabled(@NonNull Schedule schedule, boolean enabled, @NonNull DataCallback<Schedule> callback) {
        saveSchedule(schedule.withEnabled(enabled), callback);
    }

    @Override
    public void skipNextWatering(@NonNull String deviceId, @NonNull DataCallback<Void> callback) {
        api.post(api.url("devices", deviceId, "skip-next").build(), null, json -> null, callback);
    }

    @Override
    public void skipRun(@NonNull Schedule schedule, long runAt, @NonNull DataCallback<Void> callback) {
        JSONObject body;
        try {
            body = new JSONObject().put(RUN_AT, IsoTime.minuteUtc(runAt));
        } catch (JSONException e) {
            callback.onError(DataError.UNKNOWN);
            return;
        }
        api.post(skipsUrl(schedule).build(), body, json -> null, callback);
    }

    @Override
    public void undoSkipRun(@NonNull Schedule schedule, long runAt, @NonNull DataCallback<Void> callback) {
        api.delete(skipsUrl(schedule).addQueryParameter(RUN_AT, IsoTime.minuteUtc(runAt)).build(), callback);
    }

    private HttpUrl.Builder skipsUrl(Schedule schedule) {
        return api.url("devices", schedule.deviceId(), "schedules", schedule.requireId(), SKIPS);
    }

    private void loadSchedules(String deviceId, List<WateringDto> waterings,
                               DataCallback<List<Schedule>> callback) {
        api.get(api.url("devices", deviceId, "schedules").build(), json -> {
            ScheduleTimes times = new ScheduleTimes(clock.timeZone());
            long now = clock.nowMillis();
            List<Schedule> schedules = new ArrayList<>();
            for (ScheduleDto dto : Json.list(json, "schedules", ScheduleDto::from)) {
                schedules.add(DtoMapper.toSchedule(dto, deviceId, DtoMapper.anchorDayOf(dto, waterings, times, now)));
            }
            return schedules;
        }, callback);
    }
}
