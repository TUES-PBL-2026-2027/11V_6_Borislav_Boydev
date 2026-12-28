package tues.sipy.app.ui.climate;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;

public final class ChartSeries {

    static final long WINDOW_MILLIS = TimeUnit.HOURS.toMillis(24);
    static final long MAX_GAP_MILLIS = TimeUnit.MINUTES.toMillis(75);
    static final int TICK_EVERY_HOURS = 6;
    private static final int MAX_INTERVALS = 4;
    private static final double[] NICE_STEPS = {1, 2, 5, 10, 20, 25, 50, 100};

    public static final class Bounds {

        final double minSpan;
        final double floor;
        final double ceiling;

        public Bounds(double minSpan, double floor, double ceiling) {
            this.minSpan = minSpan;
            this.floor = floor;
            this.ceiling = ceiling;
        }
    }

    private final long[] times;
    private final double[] values;
    private final long start;
    private final long end;
    private final double axisMin;
    private final double axisMax;
    private final double axisStep;
    private final List<int[]> segments;
    private final long[] ticks;

    private ChartSeries(long[] times, double[] values, long start, long end, double[] axis, List<int[]> segments,
                        long[] ticks) {
        this.times = times;
        this.values = values;
        this.start = start;
        this.end = end;
        this.axisMin = axis[0];
        this.axisMax = axis[1];
        this.axisStep = axis[2];
        this.segments = Collections.unmodifiableList(segments);
        this.ticks = ticks;
    }

    @NonNull
    public static ChartSeries of(@NonNull long[] times, @NonNull double[] values, long now, @NonNull TimeZone zone,
                                 @NonNull Bounds bounds) {
        if (times.length == 0 || times.length != values.length) {
            throw new IllegalArgumentException("Readings are missing or uneven");
        }
        long end = Math.max(now, times[times.length - 1]);
        long start = Math.min(end - WINDOW_MILLIS, times[0]);
        return new ChartSeries(times.clone(), values.clone(), start, end, axis(values, bounds),
                segments(times), ticks(start, end, zone));
    }

    static double[] axis(double[] values, Bounds bounds) {
        double low = values[0];
        double high = values[0];
        for (double value : values) {
            low = Math.min(low, value);
            high = Math.max(high, value);
        }
        if (high - low < bounds.minSpan) {
            double middle = (low + high) / 2;
            low = middle - bounds.minSpan / 2;
            high = middle + bounds.minSpan / 2;
        }
        if (low < bounds.floor) {
            high = Math.min(bounds.ceiling, high + bounds.floor - low);
            low = bounds.floor;
        }
        if (high > bounds.ceiling) {
            low = Math.max(bounds.floor, low - (high - bounds.ceiling));
            high = bounds.ceiling;
        }
        double step = NICE_STEPS[NICE_STEPS.length - 1];
        for (double candidate : NICE_STEPS) {
            if (Math.ceil(high / candidate) - Math.floor(low / candidate) <= MAX_INTERVALS) {
                step = candidate;
                break;
            }
        }
        double min = Math.floor(low / step) * step;
        double max = Math.max(Math.ceil(high / step) * step, min + step);
        return new double[]{min, max, step};
    }

    static List<int[]> segments(long[] times) {
        List<int[]> segments = new ArrayList<>();
        int from = 0;
        for (int i = 1; i <= times.length; i++) {
            if (i == times.length || times[i] - times[i - 1] > MAX_GAP_MILLIS) {
                segments.add(new int[]{from, i - 1});
                from = i;
            }
        }
        return segments;
    }

    static long[] ticks(long start, long end, TimeZone zone) {
        Calendar calendar = Calendar.getInstance(zone);
        calendar.setTimeInMillis(start);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        while (calendar.getTimeInMillis() < start || calendar.get(Calendar.HOUR_OF_DAY) % TICK_EVERY_HOURS != 0) {
            calendar.add(Calendar.HOUR_OF_DAY, 1);
        }
        List<Long> ticks = new ArrayList<>();
        while (calendar.getTimeInMillis() <= end) {
            ticks.add(calendar.getTimeInMillis());
            calendar.add(Calendar.HOUR_OF_DAY, TICK_EVERY_HOURS);
        }
        long[] result = new long[ticks.size()];
        for (int i = 0; i < result.length; i++) {
            result[i] = ticks.get(i);
        }
        return result;
    }

    public int size() {
        return times.length;
    }

    public long time(int index) {
        return times[index];
    }

    public double value(int index) {
        return values[index];
    }

    public long start() {
        return start;
    }

    public long end() {
        return end;
    }

    public double axisMin() {
        return axisMin;
    }

    public double axisMax() {
        return axisMax;
    }

    public double axisStep() {
        return axisStep;
    }

    @NonNull
    public List<int[]> segments() {
        return segments;
    }

    @NonNull
    public long[] ticks() {
        return ticks.clone();
    }
}
