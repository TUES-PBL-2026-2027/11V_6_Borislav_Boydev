package tues.sipy.app.ui.climate;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;

public class ChartSeriesTest {

    private static final TimeZone SOFIA = TimeZone.getTimeZone("Europe/Sofia");
    private static final long NOW = 1798462380000L;
    private static final long MINUTE = TimeUnit.MINUTES.toMillis(1);
    private static final long HOUR = TimeUnit.HOURS.toMillis(1);
    private static final double DELTA = 1e-9;
    private static final ChartSeries.Bounds TEMPERATURE =
            new ChartSeries.Bounds(5, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY);
    private static final ChartSeries.Bounds HUMIDITY = new ChartSeries.Bounds(10, 0, 100);

    @Test
    public void window_coversTheLastDayEvenWhenReadingsAreFew() {
        ChartSeries series = ChartSeries.of(new long[]{NOW - 2 * HOUR, NOW - HOUR}, new double[]{4, 5}, NOW,
                SOFIA, TEMPERATURE);

        assertEquals(NOW - ChartSeries.WINDOW_MILLIS, series.start());
        assertEquals(NOW, series.end());
    }

    @Test
    public void ticks_fallOnWholeHoursEverySixHoursInLocalTime() {
        long[] ticks = ChartSeries.ticks(NOW - ChartSeries.WINDOW_MILLIS, NOW, SOFIA);

        assertEquals(4, ticks.length);
        java.util.Calendar calendar = java.util.Calendar.getInstance(SOFIA);
        for (long tick : ticks) {
            calendar.setTimeInMillis(tick);
            assertEquals(0, calendar.get(java.util.Calendar.MINUTE));
            assertEquals(0, calendar.get(java.util.Calendar.HOUR_OF_DAY) % ChartSeries.TICK_EVERY_HOURS);
        }
        for (int i = 1; i < ticks.length; i++) {
            assertEquals(ChartSeries.TICK_EVERY_HOURS * HOUR, ticks[i] - ticks[i - 1]);
        }
    }

    @Test
    public void readingsCloseTogether_stayOneLine_andAGapSplitsIt() {
        long[] times = {NOW - 300 * MINUTE, NOW - 296 * MINUTE, NOW - 266 * MINUTE, NOW - 2 * MINUTE, NOW - MINUTE};

        List<int[]> segments = ChartSeries.segments(times);

        assertEquals(2, segments.size());
        assertArrayEquals(new int[]{0, 2}, segments.get(0));
        assertArrayEquals(new int[]{3, 4}, segments.get(1));
    }

    @Test
    public void aLoneReading_isItsOwnSegment() {
        List<int[]> segments = ChartSeries.segments(new long[]{NOW - 10 * HOUR, NOW - 5 * HOUR, NOW});

        assertEquals(3, segments.size());
        assertArrayEquals(new int[]{1, 1}, segments.get(1));
    }

    @Test
    public void temperatureAxis_usesRoundStepsAndCoversEveryReading() {
        double[] axis = ChartSeries.axis(new double[]{0.6, 18.4, 3.7}, TEMPERATURE);

        assertEquals(0, axis[0], DELTA);
        assertEquals(20, axis[1], DELTA);
        assertEquals(5, axis[2], DELTA);
    }

    @Test
    public void flatTemperature_isStretchedToTheMinimumSpan() {
        double[] axis = ChartSeries.axis(new double[]{12.1, 12.3}, TEMPERATURE);

        assertTrue(axis[1] - axis[0] >= TEMPERATURE.minSpan);
        assertTrue(axis[0] <= 12.1 && axis[1] >= 12.3);
    }

    @Test
    public void humidityAxis_neverGoesPastAHundredOrBelowZero() {
        double[] high = ChartSeries.axis(new double[]{97, 99}, HUMIDITY);
        double[] low = ChartSeries.axis(new double[]{1, 2}, HUMIDITY);

        assertEquals(100, high[1], DELTA);
        assertTrue(high[0] <= 97);
        assertEquals(0, low[0], DELTA);
    }

    @Test
    public void axis_hasAtMostFourIntervals() {
        double[] axis = ChartSeries.axis(new double[]{-7, 31}, TEMPERATURE);

        assertTrue((axis[1] - axis[0]) / axis[2] <= 4);
    }
}
