package tues.sipy.app.data.remote;

import static tues.sipy.app.testing.TestTime.at;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import tues.sipy.app.data.DataError;
import tues.sipy.app.domain.schedule.RepeatInterval;
import tues.sipy.app.domain.schedule.Schedule;
import tues.sipy.app.testing.AwaitedResult;
import tues.sipy.app.testing.FixedClock;
import tues.sipy.app.testing.QueuedDispatcher;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.List;

import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

public class RemoteScheduleRepositoryTest {

    private static final String SCHEDULE_JSON = "{\"id\":5,\"name\":\"Сутрин\",\"start_time\":\"07:00\","
            + "\"interval_hours\":24,\"duration_min\":5,\"enabled\":true}";

    private final MockWebServer server = new MockWebServer();
    private RemoteScheduleRepository repository;

    @Before
    public void setUp() throws Exception {
        server.start();
        SipyApi api = new SipyApi(new OkHttpClient(), server.url("/prod/").toString(), QueuedDispatcher.immediate());
        repository = new RemoteScheduleRepository(api, new FixedClock(at(2026, 6, 10, 6, 0)));
    }

    @After
    public void tearDown() throws Exception {
        server.shutdown();
    }

    private Schedule newSchedule() {
        return new Schedule(null, "d1", "Сутрин", 7 * 60, RepeatInterval.DAILY, 5, true, 0);
    }

    @Test
    public void getSchedules_readsWateringsThenSchedules() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"waterings\":[]}"));
        server.enqueue(new MockResponse().setBody("{\"schedules\":[" + SCHEDULE_JSON + "]}"));
        AwaitedResult<List<Schedule>> result = new AwaitedResult<>();
        repository.getSchedules("d1", result);

        List<Schedule> schedules = result.value();
        assertEquals(1, schedules.size());
        assertEquals("5", schedules.get(0).id());
        assertEquals(7 * 60, schedules.get(0).startMinute());
        assertEquals("/prod/devices/d1/waterings?limit=20", server.takeRequest().getPath());
        assertEquals("/prod/devices/d1/schedules", server.takeRequest().getPath());
    }

    @Test
    public void newSchedule_isPosted() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(201).setBody(SCHEDULE_JSON));
        AwaitedResult<Schedule> result = new AwaitedResult<>();
        repository.saveSchedule(newSchedule(), result);

        assertEquals("5", result.value().id());
        RecordedRequest request = server.takeRequest();
        assertEquals("POST", request.getMethod());
        assertEquals("/prod/devices/d1/schedules", request.getPath());
        JSONObject body = new JSONObject(request.getBody().readUtf8());
        assertEquals("07:00", body.getString("start_time"));
        assertEquals(24, body.getInt("interval_hours"));
    }

    @Test
    public void existingSchedule_isPut() throws Exception {
        server.enqueue(new MockResponse().setBody(SCHEDULE_JSON));
        AwaitedResult<Schedule> result = new AwaitedResult<>();
        repository.saveSchedule(newSchedule().withId("5"), result);

        result.value();
        RecordedRequest request = server.takeRequest();
        assertEquals("PUT", request.getMethod());
        assertEquals("/prod/devices/d1/schedules/5", request.getPath());
    }

    @Test
    public void rejectedSave_carriesTheServerMessage() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(400)
                .setBody("{\"error\":\"interval_hours must be one of 1,2,3,4,6,8,12,24,48,72,168\"}"));
        AwaitedResult<Schedule> result = new AwaitedResult<>();
        repository.saveSchedule(newSchedule(), result);

        DataError error = result.error();
        assertEquals(DataError.Kind.REJECTED, error.kind());
        assertEquals("interval_hours must be one of 1,2,3,4,6,8,12,24,48,72,168", error.message());
    }

    @Test
    public void missingDevice_isNotFound() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(404).setBody("{\"error\":\"device not found\"}"));
        AwaitedResult<Void> result = new AwaitedResult<>();
        repository.deleteSchedule("d1", "5", result);

        DataError error = result.error();
        assertEquals(DataError.Kind.NOT_FOUND, error.kind());
        assertEquals("device not found", error.message());
    }

    @Test
    public void delete_acceptsAnEmptyResponse() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(204));
        AwaitedResult<Void> result = new AwaitedResult<>();
        repository.deleteSchedule("d1", "5", result);

        assertNull(result.value());
        RecordedRequest request = server.takeRequest();
        assertEquals("DELETE", request.getMethod());
        assertEquals("/prod/devices/d1/schedules/5", request.getPath());
    }

    @Test
    public void skipNext_postsToTheDevice() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(202).setBody("{\"skip_token\":1766400000000}"));
        AwaitedResult<Void> result = new AwaitedResult<>();
        repository.skipNextWatering("d1", result);

        result.value();
        RecordedRequest request = server.takeRequest();
        assertEquals("POST", request.getMethod());
        assertEquals("/prod/devices/d1/skip-next", request.getPath());
    }

    @Test
    public void getSchedules_readsSkippedRuns() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"waterings\":[]}"));
        server.enqueue(new MockResponse().setBody("{\"schedules\":[" + SCHEDULE_JSON.replace("}",
                ",\"skipped_runs\":[\"2026-06-11T04:00:00Z\"]}") + "]}"));
        AwaitedResult<List<Schedule>> result = new AwaitedResult<>();
        repository.getSchedules("d1", result);

        assertTrue(result.value().get(0).isSkipped(at(2026, 6, 11, 7, 0)));
    }

    @Test
    public void skipRun_postsTheRunTimeInUtc() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(201));
        AwaitedResult<Void> result = new AwaitedResult<>();
        repository.skipRun(newSchedule().withId("5"), at(2026, 6, 11, 7, 0), result);

        result.value();
        RecordedRequest request = server.takeRequest();
        assertEquals("POST", request.getMethod());
        assertEquals("/prod/devices/d1/schedules/5/skips", request.getPath());
        assertEquals("2026-06-11T04:00:00Z", new JSONObject(request.getBody().readUtf8()).getString("run_at"));
    }

    @Test
    public void undoSkipRun_deletesWithTheRunTimeAsQuery() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(204));
        AwaitedResult<Void> result = new AwaitedResult<>();
        repository.undoSkipRun(newSchedule().withId("5"), at(2026, 6, 11, 7, 0), result);

        assertNull(result.value());
        RecordedRequest request = server.takeRequest();
        assertEquals("DELETE", request.getMethod());
        assertEquals("/prod/devices/d1/schedules/5/skips", request.getRequestUrl().encodedPath());
        assertEquals("2026-06-11T04:00:00Z", request.getRequestUrl().queryParameter("run_at"));
    }

    @Test
    public void unreachableServer_isANetworkError() throws Exception {
        server.shutdown();
        AwaitedResult<Void> result = new AwaitedResult<>();
        repository.skipNextWatering("d1", result);
        assertEquals(DataError.NETWORK, result.error());
    }
}
