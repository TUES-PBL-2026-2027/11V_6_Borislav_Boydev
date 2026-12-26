package tues.sipy.app.domain;

import static tues.sipy.app.testing.TestTime.at;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import tues.sipy.app.domain.schedule.Durations;
import tues.sipy.app.domain.schedule.RepeatInterval;
import tues.sipy.app.domain.schedule.Schedule;
import tues.sipy.app.domain.schedule.ScheduleTimes;
import tues.sipy.app.domain.schedule.UpcomingRun;
import tues.sipy.app.testing.TestTime;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class ScheduleTimesTest {

    private final ScheduleTimes times = new ScheduleTimes(TestTime.SOFIA);

    private Schedule schedule(int startMinute, RepeatInterval interval, long anchorAt) {
        return new Schedule("s", "SIPY-4F2A", "Test", startMinute, interval, 10, true,
                times.epochDay(anchorAt), Schedule.NOT_SKIPPED);
    }

    @Test
    public void daily_runsTodayThenTomorrow() {
        Schedule daily = schedule(7 * 60, RepeatInterval.DAILY, at(2026, 6, 1, 0, 0));
        assertEquals(at(2026, 6, 10, 7, 0), times.nextRun(daily, at(2026, 6, 10, 6, 59)));
        assertEquals(at(2026, 6, 11, 7, 0), times.nextRun(daily, at(2026, 6, 10, 7, 0)));
    }

    @Test
    public void multiDay_countsFromTheAnchor() {
        Schedule every3 = schedule(7 * 60, RepeatInterval.EVERY_3_DAYS, at(2026, 6, 1, 0, 0));
        assertEquals(at(2026, 6, 4, 7, 0), times.nextRun(every3, at(2026, 6, 1, 8, 0)));
        assertEquals(at(2026, 6, 4, 7, 0), times.nextRun(every3, at(2026, 6, 3, 12, 0)));
        Schedule weekly = schedule(7 * 60, RepeatInterval.WEEKLY, at(2026, 6, 1, 0, 0));
        assertEquals(at(2026, 6, 8, 7, 0), times.nextRun(weekly, at(2026, 6, 1, 7, 0)));
    }

    @Test
    public void subDaily_startsAtTheChosenHour_thenCoversWholeDays() {
        Schedule every6 = schedule(20 * 60, RepeatInterval.HOURS_6, at(2026, 6, 1, 0, 0));
        assertEquals(at(2026, 6, 1, 20, 0), times.nextRun(every6, at(2026, 6, 1, 9, 0)));
        assertEquals(at(2026, 6, 2, 2, 0), times.nextRun(every6, at(2026, 6, 1, 20, 0)));
        assertEquals(at(2026, 6, 2, 8, 0), times.nextRun(every6, at(2026, 6, 2, 2, 0)));
    }

    @Test
    public void beforeTheAnchor_waitsForIt() {
        Schedule later = schedule(7 * 60, RepeatInterval.DAILY, at(2026, 6, 20, 0, 0));
        assertEquals(at(2026, 6, 20, 7, 0), times.nextRun(later, at(2026, 6, 1, 0, 0)));
    }

    @Test
    public void keepsTheClockTimeAcrossDaylightSaving() {
        Schedule daily = schedule(7 * 60, RepeatInterval.DAILY, at(2026, 1, 1, 0, 0));
        assertEquals(at(2026, 3, 29, 7, 0), times.nextRun(daily, at(2026, 3, 28, 7, 0)));
        assertEquals(at(2026, 10, 25, 7, 0), times.nextRun(daily, at(2026, 10, 24, 7, 0)));
    }

    @Test
    public void disabled_neverRuns() {
        Schedule off = schedule(7 * 60, RepeatInterval.DAILY, at(2026, 6, 1, 0, 0)).withEnabled(false);
        assertEquals(ScheduleTimes.NEVER, times.nextRun(off, at(2026, 6, 1, 0, 0)));
        assertEquals(ScheduleTimes.NEVER, times.currentRun(off, at(2026, 6, 1, 7, 5)));
    }

    @Test
    public void currentRun_coversTheDuration_unlessSkipped() {
        Schedule daily = schedule(7 * 60, RepeatInterval.DAILY, at(2026, 6, 1, 0, 0));
        long run = at(2026, 6, 10, 7, 0);
        assertEquals(ScheduleTimes.NEVER, times.currentRun(daily, at(2026, 6, 10, 6, 59)));
        assertEquals(run, times.currentRun(daily, run));
        assertEquals(run, times.currentRun(daily, at(2026, 6, 10, 7, 9)));
        assertEquals(ScheduleTimes.NEVER, times.currentRun(daily, at(2026, 6, 10, 7, 10)));
        assertEquals(ScheduleTimes.NEVER, times.currentRun(daily.withSkippedOccurrence(run), run));
    }

    @Test
    public void anchor_isTomorrow_whenTodaysOnlyRunIsOver() {
        long now = at(2026, 6, 10, 10, 0);
        long today = times.epochDay(now);
        assertEquals(today + 1, times.anchorFor(7 * 60, RepeatInterval.EVERY_2_DAYS, now));
        assertEquals(today, times.anchorFor(19 * 60, RepeatInterval.EVERY_2_DAYS, now));
        assertEquals(today, times.anchorFor(7 * 60, RepeatInterval.HOURS_2, now));
    }

    @Test
    public void earliest_picksTheSoonest_evenIfSkipped() {
        long now = at(2026, 6, 10, 10, 0);
        Schedule evening = schedule(19 * 60, RepeatInterval.DAILY, now);
        Schedule noon = schedule(12 * 60, RepeatInterval.DAILY, now)
                .withSkippedOccurrence(at(2026, 6, 10, 12, 0));
        UpcomingRun next = UpcomingRun.earliest(Arrays.asList(evening, noon), times, now);
        assertEquals(at(2026, 6, 10, 12, 0), next.startsAt());
        assertTrue(next.skipped());
        assertNull(UpcomingRun.earliest(Collections.emptyList(), times, now));
    }

    @Test
    public void durations_stopAtBothEnds() {
        assertEquals(15, Durations.longer(10));
        assertEquals(5, Durations.shorter(10));
        assertFalse(Durations.canBeShorter(1));
        assertFalse(Durations.canBeLonger(45));
    }
}
