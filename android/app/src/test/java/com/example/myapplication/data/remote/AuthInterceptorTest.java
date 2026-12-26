package tues.sipy.app.data.remote;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import tues.sipy.app.testing.InMemoryTokenStore;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.concurrent.atomic.AtomicInteger;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

public class AuthInterceptorTest {

    private final MockWebServer server = new MockWebServer();
    private final InMemoryTokenStore tokens = new InMemoryTokenStore();
    private final AtomicInteger signOuts = new AtomicInteger();
    private OkHttpClient http;

    @Before
    public void setUp() throws Exception {
        server.start();
        http = new OkHttpClient.Builder().addInterceptor(new AuthInterceptor(tokens, signOuts::incrementAndGet)).build();
    }

    @After
    public void tearDown() throws Exception {
        server.shutdown();
    }

    private Response call() throws Exception {
        return http.newCall(new Request.Builder().url(server.url("/devices")).build()).execute();
    }

    @Test
    public void addsTheIdTokenWithoutBearer() throws Exception {
        tokens.save("ana@sipy.bg", "id-token-123");
        server.enqueue(new MockResponse().setBody("{}"));
        call().close();
        RecordedRequest request = server.takeRequest();
        assertEquals("id-token-123", request.getHeader("Authorization"));
        assertEquals(0, signOuts.get());
    }

    @Test
    public void withoutAToken_sendsNoHeader() throws Exception {
        server.enqueue(new MockResponse().setBody("{}"));
        call().close();
        assertNull(server.takeRequest().getHeader("Authorization"));
    }

    @Test
    public void unauthorized_clearsTheToken_andSignsOut() throws Exception {
        tokens.save("ana@sipy.bg", "expired");
        server.enqueue(new MockResponse().setResponseCode(401).setBody("{\"message\":\"Unauthorized\"}"));
        Response response = call();
        response.close();
        assertEquals(401, response.code());
        assertNull(tokens.idToken());
        assertEquals(1, signOuts.get());
    }

    @Test
    public void otherErrors_keepTheToken() throws Exception {
        tokens.save("ana@sipy.bg", "valid");
        server.enqueue(new MockResponse().setResponseCode(400).setBody("{\"error\":\"bad\"}"));
        call().close();
        assertTrue(tokens.idToken() != null);
        assertFalse(signOuts.get() > 0);
    }
}
