package tues.sipy.app.testing;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.TimeZone;

public final class TestTime {

    public static final TimeZone SOFIA = TimeZone.getTimeZone("Europe/Sofia");

    private TestTime() {
    }

    public static long at(int year, int month, int day, int hour, int minute) {
        Calendar calendar = new GregorianCalendar(SOFIA);
        calendar.clear();
        calendar.set(year, month - 1, day, hour, minute, 0);
        return calendar.getTimeInMillis();
    }

    public static int field(long millis, int calendarField) {
        Calendar calendar = new GregorianCalendar(SOFIA);
        calendar.setTimeInMillis(millis);
        return calendar.get(calendarField);
    }
}
