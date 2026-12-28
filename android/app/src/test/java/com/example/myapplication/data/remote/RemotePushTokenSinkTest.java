package tues.sipy.app.data.remote;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import tues.sipy.app.data.DataError;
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

public class RemotePushTokenSinkTest {

    private static final int NO_CONTENT = 204;
    private static final int BAD_REQUEST = 400;

    private final MockWebServer server = new MockWebServer();
    private RemotePushTokenSink sink;

    @Before
    public void setUp() throws Exception {
        server.start();
        sink = new RemotePushTokenSink(new SipyApi(new OkHttpClient(), server.url("/prod/").toString(),
                QueuedDispatcher.immediate()));
    }

    @After
    public void tearDown() throws Exception {
        server.shutdown();
    }

    @Test
    public void register_postsTheTokenToMe() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(NO_CONTENT));
        AwaitedResult<Void> result = new AwaitedResult<>();
        sink.register("fcm-123", result);

        assertNull(result.value());
        RecordedRequest request = server.takeRequest();
        assertEquals("POST", request.getMethod());
        assertEquals("/prod/me/push-token", request.getPath());
        assertEquals("fcm-123", new JSONObject(request.getBody().readUtf8()).getString("token"));
    }

    @Test
    public void rejectedToken_isReported() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(BAD_REQUEST).setBody("{\"error\":\"token is required\"}"));
        AwaitedResult<Void> result = new AwaitedResult<>();
        sink.register("fcm-123", result);

        assertEquals(DataError.Kind.REJECTED, result.error().kind());
    }
}
