package tues.sipy.app.data.remote;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.data.remote.dto.ClimateDto;
import tues.sipy.app.data.remote.dto.DeviceDto;
import tues.sipy.app.data.remote.dto.ReadingDto;
import tues.sipy.app.data.remote.dto.ScheduleDto;
import tues.sipy.app.data.remote.dto.StatsDto;
import tues.sipy.app.data.remote.dto.WateringDto;
import tues.sipy.app.domain.climate.ClimateHistory;
import tues.sipy.app.domain.climate.ClimateReading;
import tues.sipy.app.domain.climate.ClimateStats;
import tues.sipy.app.domain.device.Device;
import tues.sipy.app.domain.schedule.RepeatInterval;
import tues.sipy.app.domain.schedule.Schedule;
import tues.sipy.app.domain.schedule.ScheduleTimes;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class DtoMapper {

    public static final long ANCHOR_NONE = 0L;

    private static final int MINUTES_PER_HOUR = 60;
    private static final int MAX_HOUR = 23;
    private static final int MAX_MINUTE = 59;

    private DtoMapper() {
    }

    @NonNull
    public static Device toDevice(@NonNull DeviceDto dto) {
        String codename = dto.codename.isEmpty() ? dto.id : dto.codename;
        String name = dto.name.isEmpty() ? codename : dto.name;
        long lastSeen = dto.lastSeenAt == null ? Device.NEVER_SEEN : IsoTime.parse(dto.lastSeenAt);
        return new Device(dto.id, codename, name, lastSeen, dto.latest == null ? null : toReading(dto.latest));
    }

    @NonNull
    public static ClimateReading toReading(@NonNull ReadingDto dto) {
        return new ClimateReading(IsoTime.parse(dto.measuredAt), dto.temperatureC, dto.humidityPct);
    }

    @NonNull
    public static ClimateHistory toHistory(@NonNull ClimateDto dto) {
        List<ClimateReading> readings = new ArrayList<>();
        for (ReadingDto reading : dto.readings) {
            readings.add(toReading(reading));
        }
        Collections.sort(readings, Comparator.comparingLong(ClimateReading::measuredAt));
        return new ClimateHistory(readings, toStats(dto.temperature), toStats(dto.humidity));
    }

    @NonNull
    public static Schedule toSchedule(@NonNull ScheduleDto dto, @NonNull String deviceId, long anchorDay) {
        return new Schedule(dto.id, deviceId, dto.name, startMinuteOf(dto.startTime),
                RepeatInterval.ofHours(dto.intervalHours), dto.durationMin, dto.enabled, anchorDay,
                skippedRunsOf(dto.skippedRuns));
    }

    @NonNull
    public static ScheduleDto toDto(@NonNull Schedule schedule) {
        return new ScheduleDto(schedule.id(), schedule.name(), startTimeOf(schedule.startMinute()),
                schedule.interval().hours(), schedule.durationMinutes(), schedule.enabled(),
                Collections.emptyList());
    }

    public static long anchorDayOf(@NonNull ScheduleDto dto, @NonNull List<WateringDto> waterings,
                                   @NonNull ScheduleTimes times, long now) {
        RepeatInterval interval = RepeatInterval.ofHours(dto.intervalHours);
        if (interval.isSubDaily()) {
            return ANCHOR_NONE;
        }
        long latest = -1;
        for (WateringDto watering : waterings) {
            if (watering.scheduleId.equals(dto.id)) {
                latest = Math.max(latest, IsoTime.parse(watering.startedAt));
            }
        }
        return latest >= 0 ? times.epochDay(latest) : times.anchorFor(startMinuteOf(dto.startTime), interval, now);
    }

    static int startMinuteOf(@NonNull String startTime) {
        String[] parts = startTime.trim().split(":");
        if (parts.length < 2) {
            throw new IllegalArgumentException("Bad start time: " + startTime);
        }
        int hour = Integer.parseInt(parts[0]);
        int minute = Integer.parseInt(parts[1]);
        if (hour < 0 || hour > MAX_HOUR || minute < 0 || minute > MAX_MINUTE) {
            throw new IllegalArgumentException("Bad start time: " + startTime);
        }
        return hour * MINUTES_PER_HOUR + minute;
    }

    @NonNull
    static String startTimeOf(int startMinute) {
        return String.format(Locale.ROOT, "%02d:%02d", startMinute / MINUTES_PER_HOUR, startMinute % MINUTES_PER_HOUR);
    }

    @NonNull
    private static Set<Long> skippedRunsOf(@NonNull List<String> texts) {
        Set<Long> runs = new HashSet<>();
        for (String text : texts) {
            try {
                runs.add(IsoTime.parse(text));
            } catch (IllegalArgumentException unreadable) {
            }
        }
        return runs;
    }

    @Nullable
    private static ClimateStats toStats(@Nullable StatsDto dto) {
        return dto == null ? null : new ClimateStats(dto.min, dto.avg, dto.max);
    }
}
