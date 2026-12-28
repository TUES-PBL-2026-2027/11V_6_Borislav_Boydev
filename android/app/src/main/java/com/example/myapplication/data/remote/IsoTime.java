package tues.sipy.app.data.remote;

import androidx.annotation.NonNull;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class IsoTime {

    private static final Pattern ISO_8601 = Pattern.compile(
            "(\\d{4})-(\\d{2})-(\\d{2})[T ](\\d{2}):(\\d{2})(?::(\\d{2})(?:\\.(\\d+))?)?(Z|[+-]\\d{2}:?\\d{2})?");
    private static final TimeZone UTC = TimeZone.getTimeZone("UTC");
    private static final int MILLIS_DIGITS = 3;
    private static final long MILLIS_PER_MINUTE = 60_000L;
    private static final String MINUTE_UTC_PATTERN = "yyyy-MM-dd'T'HH:mm':00Z'";

    private IsoTime() {
    }

    public static long parse(@NonNull String text) {
        Matcher m = ISO_8601.matcher(text.trim());
        if (!m.matches()) {
            throw new IllegalArgumentException("Not an ISO-8601 time: " + text);
        }
        Calendar calendar = new GregorianCalendar(UTC);
        calendar.clear();
        calendar.set(number(m.group(1)), number(m.group(2)) - 1, number(m.group(3)),
                number(m.group(4)), number(m.group(5)), m.group(6) == null ? 0 : number(m.group(6)));
        return calendar.getTimeInMillis() + millisOf(m.group(7)) - offsetOf(m.group(8));
    }

    @NonNull
    public static String minuteUtc(long millis) {
        SimpleDateFormat format = new SimpleDateFormat(MINUTE_UTC_PATTERN, Locale.ROOT);
        format.setTimeZone(UTC);
        return format.format(new Date(millis));
    }

    private static int number(String digits) {
        return Integer.parseInt(digits);
    }

    private static long millisOf(String fraction) {
        if (fraction == null) {
            return 0;
        }
        String padded = (fraction + "000").substring(0, MILLIS_DIGITS);
        return Integer.parseInt(padded);
    }

    private static long offsetOf(String zone) {
        if (zone == null || zone.equals("Z")) {
            return 0;
        }
        String digits = zone.replace(":", "");
        int hours = Integer.parseInt(digits.substring(1, 3));
        int minutes = Integer.parseInt(digits.substring(3, 5));
        long offset = (hours * 60L + minutes) * MILLIS_PER_MINUTE;
        return digits.charAt(0) == '-' ? -offset : offset;
    }
}
