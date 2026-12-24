package tues.sipy.app.ui.common;

import android.content.Context;

import androidx.annotation.NonNull;

import tues.sipy.app.R;
import tues.sipy.app.core.Clock;
import tues.sipy.app.domain.schedule.RepeatInterval;
import tues.sipy.app.domain.schedule.ScheduleTimes;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class ScheduleTexts {

    private static final Locale BULGARIAN = new Locale("bg", "BG");

    private final Context context;
    private final Clock clock;

    public ScheduleTexts(@NonNull Context context, @NonNull Clock clock) {
        this.context = context;
        this.clock = clock;
    }

    @NonNull
    public String timeOfDay(int minuteOfDay) {
        return String.format(Locale.ROOT, "%02d:%02d", minuteOfDay / 60, minuteOfDay % 60);
    }

    @NonNull
    public String time(long millis) {
        return format("HH:mm", millis);
    }

    @NonNull
    public String dayAndTime(long millis) {
        ScheduleTimes times = new ScheduleTimes(clock.timeZone());
        long daysAhead = times.epochDay(millis) - times.epochDay(clock.nowMillis());
        String day;
        if (daysAhead == 0) {
            day = context.getString(R.string.day_today);
        } else if (daysAhead == 1) {
            day = context.getString(R.string.day_tomorrow);
        } else {
            day = format("EEE, d MMM", millis);
        }
        return context.getString(R.string.day_and_time, day, time(millis));
    }

    @NonNull
    public String interval(@NonNull RepeatInterval interval) {
        switch (interval) {
            case HOURS_1:
                return context.getString(R.string.interval_hourly);
            case DAILY:
                return context.getString(R.string.interval_daily);
            case WEEKLY:
                return context.getString(R.string.interval_weekly);
            default:
                return interval.isSubDaily()
                        ? context.getString(R.string.interval_hours, interval.hours())
                        : context.getString(R.string.interval_days, interval.everyDays());
        }
    }

    @NonNull
    public String duration(int minutes) {
        return context.getString(R.string.duration_minutes, minutes);
    }

    private String format(String pattern, long millis) {
        SimpleDateFormat format = new SimpleDateFormat(pattern, BULGARIAN);
        format.setTimeZone(clock.timeZone());
        return format.format(new Date(millis));
    }
}
