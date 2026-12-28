package tues.sipy.app.data.remote;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;

import tues.sipy.app.auth.CognitoAuthService;
import tues.sipy.app.auth.SessionTokens;
import tues.sipy.app.auth.TokenRefresher;
import tues.sipy.app.testing.FixedClock;
import tues.sipy.app.testing.InMemoryTokenStore;
import tues.sipy.app.testing.QueuedDispatcher;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

public class TokenAuthenticatorTest {

    private static final String OLD_TOKEN = "old-id";
    private static final String NEW_TOKEN = "new-id";
    private static final String REFRESH_TOKEN = "refresh-1";
    private static final String REFRESHED = "{\"AuthenticationResult\":{\"IdToken\":\"" + NEW_TOKEN
            + "\",\"ExpiresIn\":3600}}";
    private static final int PARALLEL_CALLS = 4;
    private static final long TIMEOUT_SECONDS = 5;
    private static final long SLOW_REFRESH_MS = 200;
    private static final long NOW = 1_798_000_000_000L;
    private static final long VALID_FOR_AN_HOUR = NOW + 3_600_000L;

    private final MockWebServer api = new MockWebServer();
    private final MockWebServer cognito = new MockWebServer();
    private final InMemoryTokenStore tokens = new InMemoryTokenStore();
    private final AtomicInteger signOuts = new AtomicInteger();
    private final FixedClock clock = new FixedClock(NOW);
    private OkHttpClient http;

    @Before
    public void setUp() throws Exception {
        api.start();
        cognito.start();
        tokens.save("ana@sipy.bg", OLD_TOKEN, REFRESH_TOKEN, VALID_FOR_AN_HOUR);
        http = clientWith(new CognitoAuthService(new OkHttpClient(), cognito.url("/").toString(), "client-1",
                tokens, QueuedDispatcher.immediate(), clock));
    }

    @After
    public void tearDown() throws Exception {
        api.shutdown();
        cognito.shutdown();
    }

    private OkHttpClient clientWith(TokenRefresher refresher) {
        SessionTokens session = new SessionTokens(tokens, refresher, clock, signOuts::incrementAndGet);
        return new OkHttpClient.Builder()
                .addInterceptor(new AuthInterceptor(session))
                .authenticator(new TokenAuthenticator(session))
                .build();
    }

    private Request devices() {
        return new Request.Builder().url(api.url("/devices")).build();
    }

    private int call() throws IOException {
        try (Response response = http.newCall(devices()).execute()) {
            return response.code();
        }
    }

    private static MockResponse unauthorized() {
        return new MockResponse().setResponseCode(401).setBody("{\"message\":\"Unauthorized\"}");
    }

    @Test
    public void expiredToken_isRefreshed_andTheRequestRetriedWithTheNewToken() throws Exception {
        api.enqueue(unauthorized());
        api.enqueue(new MockResponse().setBody("{\"devices\":[]}"));
        cognito.enqueue(new MockResponse().setBody(REFRESHED));

        assertEquals(200, call());
        assertEquals(OLD_TOKEN, api.takeRequest().getHeader("Authorization"));
        assertEquals(NEW_TOKEN, api.takeRequest().getHeader("Authorization"));
        assertEquals(NEW_TOKEN, tokens.idToken());
        assertEquals(REFRESH_TOKEN, tokens.refreshToken());
        assertEquals(0, signOuts.get());
    }

    @Test
    public void rejectedRefresh_clearsTheTokens_andSignsOut() throws Exception {
        api.enqueue(unauthorized());
        cognito.enqueue(new MockResponse().setResponseCode(400).setBody(
                "{\"__type\":\"NotAuthorizedException\",\"message\":\"Refresh Token has expired\"}"));

        assertEquals(401, call());
        assertNull(tokens.idToken());
        assertNull(tokens.refreshToken());
        assertEquals(1, signOuts.get());
        assertEquals(1, api.getRequestCount());
    }

    @Test
    public void unauthorizedAgainAfterRefresh_signsOutWithoutLooping() throws Exception {
        api.enqueue(unauthorized());
        api.enqueue(unauthorized());
        api.enqueue(unauthorized());
        cognito.enqueue(new MockResponse().setBody(REFRESHED));
        cognito.enqueue(new MockResponse().setBody(REFRESHED));

        assertEquals(401, call());
        assertEquals(2, api.getRequestCount());
        assertEquals(1, cognito.getRequestCount());
        assertNull(tokens.idToken());
        assertEquals(1, signOuts.get());
    }

    @Test
    public void withoutARefreshToken_signsOutWithoutCallingCognito() throws Exception {
        tokens.clear();
        tokens.replaceIdToken(OLD_TOKEN, VALID_FOR_AN_HOUR);
        api.enqueue(unauthorized());

        assertEquals(401, call());
        assertEquals(0, cognito.getRequestCount());
        assertEquals(1, signOuts.get());
    }

    @Test
    public void unreachableCognito_failsTheCall_butKeepsTheSession() throws Exception {
        api.enqueue(unauthorized());
        cognito.shutdown();

        assertThrows(IOException.class, this::call);
        assertEquals(OLD_TOKEN, tokens.idToken());
        assertEquals(0, signOuts.get());
    }

    @Test
    public void parallelUnauthorizedCalls_refreshOnlyOnce() throws Exception {
        AtomicInteger refreshes = new AtomicInteger();
        http = clientWith(() -> {
            refreshes.incrementAndGet();
            sleep(SLOW_REFRESH_MS);
            tokens.replaceIdToken(NEW_TOKEN, VALID_FOR_AN_HOUR);
            return NEW_TOKEN;
        });
        api.setDispatcher(new Dispatcher() {
            @NonNull
            @Override
            public MockResponse dispatch(@NonNull RecordedRequest request) {
                return NEW_TOKEN.equals(request.getHeader("Authorization"))
                        ? new MockResponse().setBody("{}") : unauthorized();
            }
        });

        List<Integer> codes = callInParallel();

        assertEquals(1, refreshes.get());
        assertEquals(PARALLEL_CALLS, codes.size());
        for (int code : codes) {
            assertEquals(200, code);
        }
        assertEquals(0, signOuts.get());
    }

    private List<Integer> callInParallel() throws InterruptedException {
        List<Integer> codes = new ArrayList<>();
        CountDownLatch done = new CountDownLatch(PARALLEL_CALLS);
        for (int i = 0; i < PARALLEL_CALLS; i++) {
            http.newCall(devices()).enqueue(new Callback() {
                @Override
                public void onFailure(@NonNull Call call, @NonNull IOException e) {
                    done.countDown();
                }

                @Override
                public void onResponse(@NonNull Call call, @NonNull Response response) {
                    synchronized (codes) {
                        codes.add(response.code());
                    }
                    response.close();
                    done.countDown();
                }
            });
        }
        assertTrue(done.await(TIMEOUT_SECONDS, TimeUnit.SECONDS));
        return codes;
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
