package tues.sipy.app.data.remote;

import static tues.sipy.app.testing.TestTime.at;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import tues.sipy.app.data.remote.dto.ClimateDto;
import tues.sipy.app.data.remote.dto.DeviceDto;
import tues.sipy.app.data.remote.dto.ScheduleDto;
import tues.sipy.app.data.remote.dto.WateringDto;
import tues.sipy.app.domain.climate.ClimateHistory;
import tues.sipy.app.domain.device.Device;
import tues.sipy.app.domain.schedule.RepeatInterval;
import tues.sipy.app.domain.schedule.Schedule;
import tues.sipy.app.domain.schedule.ScheduleTimes;
import tues.sipy.app.testing.TestTime;

import org.json.JSONObject;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class DtoMapperTest {

    private final ScheduleTimes times = new ScheduleTimes(TestTime.SOFIA);

    @Test
    public void device_withLatestReading() throws Exception {
        Device device = DtoMapper.toDevice(DeviceDto.from(new JSONObject("{\"id\":\"d1\",\"codename\":\"SIPY-47AC\","
                + "\"name\":\"Градина\",\"last_seen_at\":\"2026-12-24T07:00:00Z\","
                + "\"latest\":{\"measured_at\":\"2026-12-24T07:00:00Z\",\"temperature_c\":4.2,\"humidity_pct\":61}}")));
        assertEquals("d1", device.id());
        assertEquals("SIPY-47AC", device.codename());
        assertEquals("Градина", device.name());
        assertEquals(at(2026, 12, 24, 9, 0), device.lastSeenAt());
        assertEquals(4.2, device.latest().temperature(), 0.001);
        assertEquals(61, device.latest().humidity(), 0.001);
    }

    @Test
    public void device_neverSeen_withoutName_usesTheCodename() throws Exception {
        Device device = DtoMapper.toDevice(DeviceDto.from(new JSONObject(
                "{\"id\":7,\"codename\":\"SIPY-47AC\",\"name\":\"\",\"last_seen_at\":null,\"latest\":null}")));
        assertEquals("7", device.id());
        assertEquals("SIPY-47AC", device.name());
        assertEquals(Device.NEVER_SEEN, device.lastSeenAt());
        assertNull(device.latest());
    }

    @Test
    public void isoTime_acceptsOffsetsAndFractions() {
        long expected = at(2026, 12, 24, 9, 0);
        assertEquals(expected, IsoTime.parse("2026-12-24T07:00:00Z"));
        assertEquals(expected, IsoTime.parse("2026-12-24T07:00:00+00:00"));
        assertEquals(expected, IsoTime.parse("2026-12-24T09:00:00+02:00"));
        assertEquals(expected + 123, IsoTime.parse("2026-12-24T07:00:00.123456Z"));
    }

    @Test
    public void climate_isSortedByTime_andKeepsTheStats() throws Exception {
        ClimateHistory history = DtoMapper.toHistory(ClimateDto.from(new JSONObject("{\"readings\":["
                + "{\"measured_at\":\"2026-12-24T07:30:00Z\",\"temperature_c\":5,\"humidity_pct\":60},"
                + "{\"measured_at\":\"2026-12-24T07:00:00Z\",\"temperature_c\":4,\"humidity_pct\":62}],"
                + "\"temperature\":{\"min\":4,\"avg\":4.5,\"max\":5},\"humidity\":null}")));
        assertEquals(4, history.readings().get(0).temperature(), 0.001);
        assertEquals(5, history.latest().temperature(), 0.001);
        assertEquals(4.5, history.temperature().average(), 0.001);
        assertNull(history.humidity());
    }

    @Test
    public void emptyClimate_hasNoReadingsOrStats() throws Exception {
        ClimateHistory history = DtoMapper.toHistory(ClimateDto.from(
                new JSONObject("{\"readings\":[],\"temperature\":null,\"humidity\":null}")));
        assertEquals(0, history.readings().size());
        assertNull(history.latest());
        assertNull(history.temperature());
    }

    @Test
    public void schedule_mapsBothWays() throws Exception {
        ScheduleDto dto = ScheduleDto.from(new JSONObject("{\"id\":3,\"name\":\"Сутрин\",\"start_time\":\"07:05\","
                + "\"interval_hours\":6,\"duration_min\":5,\"enabled\":false}"));
        Schedule schedule = DtoMapper.toSchedule(dto, "d1", DtoMapper.ANCHOR_NONE);
        assertEquals("3", schedule.id());
        assertEquals("d1", schedule.deviceId());
        assertEquals(7 * 60 + 5, schedule.startMinute());
        assertEquals(RepeatInterval.HOURS_6, schedule.interval());
        assertEquals(5, schedule.durationMinutes());
        assertEquals(false, schedule.enabled());

        JSONObject body = DtoMapper.toDto(schedule).toJson();
        assertEquals("07:05", body.getString("start_time"));
        assertEquals(6, body.getInt("interval_hours"));
        assertEquals(5, body.getInt("duration_min"));
        assertEquals("Сутрин", body.getString("name"));
        assertEquals(false, body.getBoolean("enabled"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void schedule_withAnUnsupportedInterval_isRejected() throws Exception {
        DtoMapper.toSchedule(ScheduleDto.from(new JSONObject("{\"id\":1,\"name\":\"x\",\"start_time\":\"07:00\","
                + "\"interval_hours\":5,\"duration_min\":5,\"enabled\":true}")), "d1", 0);
    }

    @Test
    public void skippedRuns_areMappedToRunTimes() throws Exception {
        Schedule schedule = DtoMapper.toSchedule(ScheduleDto.from(new JSONObject("{\"id\":1,\"name\":\"Сутрин\","
                + "\"start_time\":\"07:00\",\"interval_hours\":24,\"duration_min\":5,\"enabled\":true,"
                + "\"skipped_runs\":[\"2026-06-11T04:00:00Z\",\"not a time\",\"2026-06-13T04:00:00Z\"]}")), "d1", 0);

        assertEquals(2, schedule.skippedRuns().size());
        assertTrue(schedule.isSkipped(at(2026, 6, 11, 7, 0)));
        assertTrue(schedule.isSkipped(at(2026, 6, 13, 7, 0)));
        assertFalse(schedule.isSkipped(at(2026, 6, 12, 7, 0)));
    }

    @Test
    public void missingSkippedRuns_meansNone() throws Exception {
        Schedule schedule = DtoMapper.toSchedule(ScheduleDto.from(new JSONObject("{\"id\":1,\"name\":\"Сутрин\","
                + "\"start_time\":\"07:00\",\"interval_hours\":24,\"duration_min\":5}")), "d1", 0);
        assertTrue(schedule.skippedRuns().isEmpty());
    }

    @Test(expected = IllegalArgumentException.class)
    public void startTime_mustBeAValidClockTime() {
        DtoMapper.startMinuteOf("24:00");
    }

    @Test
    public void multiDayAnchor_comesFromTheLastWatering() {
        ScheduleDto everyTwoDays = new ScheduleDto("1", "Домати", "19:30", 48, 10, true, Collections.emptyList());
        List<WateringDto> waterings = Arrays.asList(
                new WateringDto("1", "2026-06-07T16:30:00Z", "done"),
                new WateringDto("1", "2026-06-09T16:30:00Z", "skipped"),
                new WateringDto("2", "2026-06-10T04:00:00Z", "done"));
        long now = at(2026, 6, 10, 10, 0);
        assertEquals(times.epochDay(at(2026, 6, 9, 19, 30)),
                DtoMapper.anchorDayOf(everyTwoDays, waterings, times, now));
    }

    @Test
    public void multiDayAnchor_withoutHistory_isTheFirstStartFromNow() {
        ScheduleDto everyTwoDays = new ScheduleDto("1", "Домати", "07:00", 48, 10, true, Collections.emptyList());
        long now = at(2026, 6, 10, 10, 0);
        assertEquals(times.epochDay(now) + 1,
                DtoMapper.anchorDayOf(everyTwoDays, Collections.emptyList(), times, now));
    }

    @Test
    public void subDailySchedules_needNoAnchor() {
        ScheduleDto hourly = new ScheduleDto("1", "Час", "00:00", 1, 1, true, Collections.emptyList());
        assertEquals(DtoMapper.ANCHOR_NONE,
                DtoMapper.anchorDayOf(hourly, Collections.emptyList(), times, at(2026, 6, 10, 10, 0)));
    }
}
