package tues.sipy.app.data.remote;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import tues.sipy.app.data.DataError;
import tues.sipy.app.domain.device.Device;
import tues.sipy.app.testing.AwaitedResult;
import tues.sipy.app.testing.QueuedDispatcher;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

public class RemoteDeviceSourceTest {

    private static final String DEVICE_JSON = "{\"id\":\"SIPY-47AC\",\"codename\":\"SIPY-47AC\","
            + "\"name\":\"Градина\",\"last_seen_at\":null}";

    private final MockWebServer server = new MockWebServer();
    private RemoteDeviceSource source;

    @Before
    public void setUp() throws Exception {
        server.start();
        source = new RemoteDeviceSource(new SipyApi(new OkHttpClient(), server.url("/prod/").toString(),
                QueuedDispatcher.immediate()));
    }

    @After
    public void tearDown() throws Exception {
        server.shutdown();
    }

    @Test
    public void claim_postsTheCode_andReadsTheDevice() throws Exception {
        server.enqueue(new MockResponse().setBody(DEVICE_JSON));
        AwaitedResult<Device> result = new AwaitedResult<>();
        source.claimDevice("SIPY-47AC-C3PO", result);

        Device device = result.value();
        assertEquals("SIPY-47AC", device.id());
        assertEquals("Градина", device.name());
        RecordedRequest request = server.takeRequest();
        assertEquals("POST", request.getMethod());
        assertEquals("/prod/devices/claim", request.getPath());
        assertEquals("SIPY-47AC-C3PO", new JSONObject(request.getBody().readUtf8()).getString("code"));
    }

    @Test
    public void claimErrors_carryTheServerMessage() throws Exception {
        assertClaimError(400, "invalid code format", DataError.Kind.REJECTED);
        assertClaimError(404, "unknown device or wrong code", DataError.Kind.NOT_FOUND);
        assertClaimError(409, "device already claimed", DataError.Kind.REJECTED);
    }

    @Test
    public void remove_deletesTheDevice() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(204));
        AwaitedResult<Void> result = new AwaitedResult<>();
        source.removeDevice("SIPY-47AC", result);

        assertNull(result.value());
        RecordedRequest request = server.takeRequest();
        assertEquals("DELETE", request.getMethod());
        assertEquals("/prod/devices/SIPY-47AC", request.getPath());
    }

    private void assertClaimError(int code, String message, DataError.Kind kind) throws Exception {
        server.enqueue(new MockResponse().setResponseCode(code).setBody("{\"error\":\"" + message + "\"}"));
        AwaitedResult<Device> result = new AwaitedResult<>();
        source.claimDevice("SIPY-47AC-C3PO", result);
        assertEquals(DataError.withMessage(kind, message), result.error());
    }
}
