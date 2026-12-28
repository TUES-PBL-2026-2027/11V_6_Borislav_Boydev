package tues.sipy.app.data.remote;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import tues.sipy.app.auth.CognitoAuthService;
import tues.sipy.app.auth.SessionTokens;
import tues.sipy.app.testing.FixedClock;
import tues.sipy.app.testing.InMemoryTokenStore;
import tues.sipy.app.testing.QueuedDispatcher;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.concurrent.atomic.AtomicInteger;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;

public class AuthInterceptorTest {

    private static final long NOW = 1_798_000_000_000L;
    private static final long ONE_HOUR_MS = 3_600_000L;
    private static final long THIRTY_SECONDS_MS = 30_000L;
    private static final String REFRESHED = "{\"AuthenticationResult\":{\"IdToken\":\"new-id\",\"ExpiresIn\":3600}}";

    private final MockWebServer api = new MockWebServer();
    private final MockWebServer cognito = new MockWebServer();
    private final InMemoryTokenStore tokens = new InMemoryTokenStore();
    private final FixedClock clock = new FixedClock(NOW);
    private final AtomicInteger signOuts = new AtomicInteger();
    private OkHttpClient http;

    @Before
    public void setUp() throws Exception {
        api.start();
        cognito.start();
        CognitoAuthService auth = new CognitoAuthService(new OkHttpClient(), cognito.url("/").toString(), "client-1",
                tokens, QueuedDispatcher.immediate(), clock);
        SessionTokens session = new SessionTokens(tokens, auth, clock, signOuts::incrementAndGet);
        http = new OkHttpClient.Builder().addInterceptor(new AuthInterceptor(session)).build();
    }

    @After
    public void tearDown() throws Exception {
        api.shutdown();
        cognito.shutdown();
    }

    private String sentToken() throws Exception {
        api.enqueue(new MockResponse().setBody("{}"));
        http.newCall(new Request.Builder().url(api.url("/devices")).build()).execute().close();
        return api.takeRequest().getHeader("Authorization");
    }

    @Test
    public void validToken_isSentWithoutBearer_andWithoutRefreshing() throws Exception {
        tokens.save("ana@sipy.bg", "id-token-123", "refresh-1", NOW + ONE_HOUR_MS);
        assertEquals("id-token-123", sentToken());
        assertEquals(0, cognito.getRequestCount());
    }

    @Test
    public void withoutAToken_sendsNoHeader() throws Exception {
        assertNull(sentToken());
        assertEquals(0, cognito.getRequestCount());
    }

    @Test
    public void tokenAboutToExpire_isRefreshedBeforeTheRequest() throws Exception {
        tokens.save("ana@sipy.bg", "old-id", "refresh-1", NOW + THIRTY_SECONDS_MS);
        cognito.enqueue(new MockResponse().setBody(REFRESHED));

        assertEquals("new-id", sentToken());
        assertEquals("refresh-1", new JSONObject(cognito.takeRequest().getBody().readUtf8())
                .getJSONObject("AuthParameters").getString("REFRESH_TOKEN"));
        assertEquals(NOW + ONE_HOUR_MS, tokens.idTokenExpiresAt());
        assertEquals(0, signOuts.get());
    }

    @Test
    public void refreshedToken_isReusedUntilItNearsExpiryAgain() throws Exception {
        tokens.save("ana@sipy.bg", "old-id", "refresh-1", NOW);
        cognito.enqueue(new MockResponse().setBody(REFRESHED));

        assertEquals("new-id", sentToken());
        assertEquals("new-id", sentToken());
        assertEquals(1, cognito.getRequestCount());
    }

    @Test
    public void expiredToken_withRejectedRefresh_signsOut_andSendsNoToken() throws Exception {
        tokens.save("ana@sipy.bg", "old-id", "refresh-1", NOW);
        cognito.enqueue(new MockResponse().setResponseCode(400).setBody(
                "{\"__type\":\"NotAuthorizedException\",\"message\":\"Refresh Token has expired\"}"));

        assertNull(sentToken());
        assertNull(tokens.refreshToken());
        assertEquals(1, signOuts.get());
    }

    @Test
    public void expiredToken_withCognitoUnreachable_keepsTheSession() throws Exception {
        tokens.save("ana@sipy.bg", "old-id", "refresh-1", NOW);
        cognito.shutdown();

        assertEquals("old-id", sentToken());
        assertEquals("refresh-1", tokens.refreshToken());
        assertEquals(0, signOuts.get());
    }

    @Test
    public void unknownExpiry_withoutARefreshToken_sendsTheTokenAsItIs() throws Exception {
        tokens.save("ana@sipy.bg", "legacy-id", "refresh-1", NOW);
        tokens.clear();
        tokens.replaceIdToken("legacy-id", InMemoryTokenStore.UNKNOWN_EXPIRY);

        assertEquals("legacy-id", sentToken());
        assertEquals(0, cognito.getRequestCount());
    }
}
