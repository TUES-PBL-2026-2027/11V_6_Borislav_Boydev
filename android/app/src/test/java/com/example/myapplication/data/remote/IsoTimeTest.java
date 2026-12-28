package tues.sipy.app.data.remote;

import static tues.sipy.app.testing.TestTime.at;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class IsoTimeTest {

    private static final long SECONDS_PAST_THE_MINUTE_MS = 42_500L;

    @Test
    public void minuteUtc_isUtcWithZeroSeconds() {
        assertEquals("2026-06-10T04:00:00Z", IsoTime.minuteUtc(at(2026, 6, 10, 7, 0)));
        assertEquals("2026-12-29T05:00:00Z", IsoTime.minuteUtc(at(2026, 12, 29, 7, 0)));
    }

    @Test
    public void minuteUtc_dropsSeconds() {
        assertEquals("2026-06-10T04:00:00Z", IsoTime.minuteUtc(at(2026, 6, 10, 7, 0) + SECONDS_PAST_THE_MINUTE_MS));
    }

    @Test
    public void minuteUtc_parsesBackToTheSameMinute() {
        long run = at(2026, 6, 10, 19, 30);
        assertEquals(run, IsoTime.parse(IsoTime.minuteUtc(run)));
    }
}
