package tues.sipy.app.data.fake;

import androidx.annotation.NonNull;

import tues.sipy.app.core.Clock;
import tues.sipy.app.domain.device.DeviceCode;
import tues.sipy.app.domain.schedule.RepeatInterval;
import tues.sipy.app.domain.schedule.Schedule;
import tues.sipy.app.domain.schedule.ScheduleTimes;

public final class DemoData {

    private static final String GARDEN = "SIPY-4F2A";

    private static final String[] STICKER_CODES = {"SIPY-4F2A-7K3M", "SIPY-9B1C-2D4E", "SIPY-7H3J-5K8L"};

    private DemoData() {
    }

    public static void fill(@NonNull FakeSipyCloud cloud, @NonNull String owner, @NonNull Clock clock) {
        for (String sticker : STICKER_CODES) {
            DeviceCode code = DeviceCode.parse(sticker);
            if (code == null) {
                throw new IllegalStateException("Bad demo code: " + sticker);
            }
            cloud.manufacture(code);
        }
        cloud.assign(GARDEN, owner, "Градина");
        long today = new ScheduleTimes(clock.timeZone()).epochDay(clock.nowMillis());
        cloud.addSchedule(new Schedule(null, GARDEN, "Сутрин", 7 * 60, RepeatInterval.DAILY, 15,
                true, today, Schedule.NOT_SKIPPED));
        cloud.addSchedule(new Schedule(null, GARDEN, "Домати", 19 * 60 + 30, RepeatInterval.EVERY_2_DAYS, 10,
                true, today, Schedule.NOT_SKIPPED));
    }
}
