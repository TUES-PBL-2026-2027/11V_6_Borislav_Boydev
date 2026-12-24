package tues.sipy.app.data.fake;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import tues.sipy.app.auth.InMemorySession;
import tues.sipy.app.data.DataError;
import tues.sipy.app.domain.device.Device;
import tues.sipy.app.domain.device.DeviceCode;
import tues.sipy.app.domain.schedule.RepeatInterval;
import tues.sipy.app.domain.schedule.Schedule;
import tues.sipy.app.testing.FixedClock;
import tues.sipy.app.testing.QueuedDispatcher;
import tues.sipy.app.testing.Result;
import tues.sipy.app.testing.TestTime;

import org.junit.Before;
import org.junit.Test;

import java.util.List;

public class FakeSipyCloudTest {

    private static final DeviceCode CODE = DeviceCode.parse("SIPY-4F2A-7K3M");

    private final InMemorySession session = new InMemorySession();
    private final FakeSipyCloud cloud = new FakeSipyCloud(session,
            new FixedClock(TestTime.at(2026, 6, 10, 10, 0)), QueuedDispatcher.immediate());

    @Before
    public void setUp() {
        cloud.manufacture(CODE);
        session.start("ana@sipy.bg");
    }

    private Result<Device> claim(DeviceCode code) {
        Result<Device> result = new Result<>();
        cloud.claimDevice(code, "Градина", result);
        return result;
    }

    private Schedule addSchedule() {
        Result<Schedule> saved = new Result<>();
        cloud.saveSchedule(new Schedule(null, CODE.deviceId(), "Сутрин", 420, RepeatInterval.DAILY, 10,
                true, 0, Schedule.NOT_SKIPPED), saved);
        return saved.value;
    }

    @Test
    public void claimedDevice_isListed() {
        assertEquals("Градина", claim(CODE).value.name());
        Result<List<Device>> devices = new Result<>();
        cloud.getDevices(devices);
        assertEquals(1, devices.value.size());
    }

    @Test
    public void claim_checksSecretAndOwner() {
        assertEquals(DataError.INVALID_DEVICE_CODE, claim(DeviceCode.parse("SIPY-4F2A-XXXX")).error);
        assertEquals(DataError.INVALID_DEVICE_CODE, claim(DeviceCode.parse("SIPY-0000-7K3M")).error);
        claim(CODE);
        session.start("ivan@sipy.bg");
        assertEquals(DataError.DEVICE_ALREADY_CLAIMED, claim(CODE).error);
    }

    @Test
    public void otherUsers_cannotReachDeviceOrSchedules() {
        claim(CODE);
        String scheduleId = addSchedule().requireId();
        session.start("ivan@sipy.bg");
        Result<Device> device = new Result<>();
        cloud.getDevice(CODE.deviceId(), device);
        Result<Void> deleted = new Result<>();
        cloud.deleteSchedule(scheduleId, deleted);
        assertEquals(DataError.NOT_FOUND, device.error);
        assertEquals(DataError.NOT_FOUND, deleted.error);
    }

    @Test
    public void signedOut_isRejected() {
        session.end();
        Result<List<Device>> devices = new Result<>();
        cloud.getDevices(devices);
        assertEquals(DataError.NOT_SIGNED_IN, devices.error);
    }

    @Test
    public void saveSchedule_createsThenReplaces() {
        claim(CODE);
        Schedule created = addSchedule();
        assertNotNull(created.id());
        cloud.saveSchedule(created.withEnabled(false), new Result<>());
        Result<List<Schedule>> all = new Result<>();
        cloud.getSchedules(CODE.deviceId(), all);
        assertEquals(1, all.value.size());
        assertEquals(false, all.value.get(0).enabled());
    }

    @Test
    public void removingADevice_deletesItsSchedules_andFreesIt() {
        claim(CODE);
        addSchedule();
        cloud.removeDevice(CODE.deviceId(), new Result<>());
        assertNotNull(claim(CODE).value);
        Result<List<Schedule>> all = new Result<>();
        cloud.getSchedules(CODE.deviceId(), all);
        assertTrue(all.value.isEmpty());
    }
}
