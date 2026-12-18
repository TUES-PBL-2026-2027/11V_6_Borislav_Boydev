package com.example.myapplication.testing;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.TimeZone;

/** Builds instants in Sofia time, where the app's users are. */
public final class TestTime {

    public static final TimeZone SOFIA = TimeZone.getTimeZone("Europe/Sofia");

    private TestTime() {
    }

    /** @param month 1-based, like a calendar on the wall */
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
