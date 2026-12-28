package tues.sipy.app.domain.schedule;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.TimeZone;

public final class ScheduleTimes {

    public static final long NEVER = -1L;

    private static final int MINUTES_PER_DAY = 24 * 60;
    private static final long MILLIS_PER_MINUTE = 60_000L;
    private static final long MILLIS_PER_DAY = MINUTES_PER_DAY * MILLIS_PER_MINUTE;

    private final TimeZone zone;

    public ScheduleTimes(@NonNull TimeZone zone) {
        this.zone = zone;
    }

    public long nextRun(@NonNull Schedule schedule, long after) {
        if (!schedule.enabled()) {
            return NEVER;
        }
        long firstDay = Math.max(epochDay(after), schedule.anchorDay());
        long lastDay = firstDay + Math.max(schedule.interval().everyDays(), 1) + 1;
        for (long day = firstDay; day <= lastDay; day++) {
            long run = firstRunOnDay(schedule, day, after);
            if (run != NEVER) {
                return run;
            }
        }
        return NEVER;
    }

    @NonNull
    public List<Long> nextRuns(@NonNull Schedule schedule, long after, int count) {
        List<Long> runs = new ArrayList<>();
        long from = after;
        while (runs.size() < count) {
            long run = nextRun(schedule, from);
            if (run == NEVER) {
                break;
            }
            runs.add(run);
            from = run;
        }
        return runs;
    }

    public long currentRun(@NonNull Schedule schedule, long now) {
        long run = nextRun(schedule, now - schedule.durationMinutes() * MILLIS_PER_MINUTE);
        return run != NEVER && run <= now ? run : NEVER;
    }

    public static long endOf(@NonNull Schedule schedule, long run) {
        return run + schedule.durationMinutes() * MILLIS_PER_MINUTE;
    }

    public long anchorFor(int startMinute, @NonNull RepeatInterval interval, long now) {
        long today = epochDay(now);
        boolean missedToday = !interval.isSubDaily() && toMillis(today, startMinute) <= now;
        return missedToday ? today + 1 : today;
    }

    public long epochDay(long millis) {
        return Math.floorDiv(millis + zone.getOffset(millis), MILLIS_PER_DAY);
    }

    private long firstRunOnDay(Schedule schedule, long day, long after) {
        RepeatInterval interval = schedule.interval();
        if (!interval.isSubDaily()) {
            if ((day - schedule.anchorDay()) % interval.everyDays() != 0) {
                return NEVER;
            }
            long run = toMillis(day, schedule.startMinute());
            return run > after ? run : NEVER;
        }
        int step = interval.hours() * 60;
        int first = day == schedule.anchorDay() ? schedule.startMinute() : schedule.startMinute() % step;
        for (int minute = first; minute < MINUTES_PER_DAY; minute += step) {
            long run = toMillis(day, minute);
            if (run > after) {
                return run;
            }
        }
        return NEVER;
    }

    private long toMillis(long epochDay, int minuteOfDay) {
        Calendar calendar = new GregorianCalendar(zone);
        calendar.clear();
        calendar.set(1970, Calendar.JANUARY, 1, minuteOfDay / 60, minuteOfDay % 60, 0);
        calendar.add(Calendar.DAY_OF_MONTH, (int) epochDay);
        return calendar.getTimeInMillis();
    }
}
