package tues.sipy.app.auth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;

import tues.sipy.app.testing.InMemoryTokenStore;
import tues.sipy.app.testing.QueuedDispatcher;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

public class CognitoAuthServiceTest {

    private static final long TIMEOUT_SECONDS = 5;

    private final MockWebServer server = new MockWebServer();
    private final InMemoryTokenStore tokens = new InMemoryTokenStore();
    private CognitoAuthService auth;

    @Before
    public void setUp() throws Exception {
        server.start();
        auth = new CognitoAuthService(new OkHttpClient(), server.url("/").toString(), "client-1", tokens,
                QueuedDispatcher.immediate());
    }

    @After
    public void tearDown() throws Exception {
        server.shutdown();
    }

    @Test
    public void signIn_sendsThePasswordFlow_andStoresTheIdToken() throws Exception {
        server.enqueue(new MockResponse().setBody(
                "{\"AuthenticationResult\":{\"IdToken\":\"id-1\",\"RefreshToken\":\"r-1\",\"ExpiresIn\":3600}}"));
        Outcome outcome = signIn();

        assertNull(outcome.failure);
        assertEquals("id-1", tokens.idToken());
        assertEquals("ana@sipy.bg", tokens.email());
        RecordedRequest request = server.takeRequest();
        assertEquals("AWSCognitoIdentityProviderService.InitiateAuth", request.getHeader("X-Amz-Target"));
        assertTrue(request.getHeader("Content-Type").startsWith("application/x-amz-json-1.1"));
        JSONObject body = new JSONObject(request.getBody().readUtf8());
        assertEquals("USER_PASSWORD_AUTH", body.getString("AuthFlow"));
        assertEquals("client-1", body.getString("ClientId"));
        assertEquals("ana@sipy.bg", body.getJSONObject("AuthParameters").getString("USERNAME"));
    }

    @Test
    public void wrongPassword_isInvalidCredentials() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(400).setBody(
                "{\"__type\":\"NotAuthorizedException\",\"message\":\"Incorrect username or password.\"}"));
        assertEquals(AuthFailure.INVALID_CREDENTIALS, signIn().failure);
        assertNull(tokens.idToken());
    }

    @Test
    public void cognitoErrorTypes_areMapped() {
        assertEquals(AuthFailure.INVALID_CREDENTIALS, CognitoAuthService.failureOf("UserNotFoundException"));
        assertEquals(AuthFailure.NOT_CONFIRMED,
                CognitoAuthService.failureOf("com.amazonaws#UserNotConfirmedException"));
        assertEquals(AuthFailure.TOO_MANY_ATTEMPTS, CognitoAuthService.failureOf("TooManyRequestsException"));
        assertEquals(AuthFailure.UNKNOWN, CognitoAuthService.failureOf(""));
    }

    private Outcome signIn() throws InterruptedException {
        Outcome outcome = new Outcome();
        auth.signIn(new Credentials("ana@sipy.bg", "secret-pw"), outcome);
        assertTrue(outcome.done.await(TIMEOUT_SECONDS, TimeUnit.SECONDS));
        return outcome;
    }

    private static final class Outcome implements AuthCallback {
        final CountDownLatch done = new CountDownLatch(1);
        AuthFailure failure;

        @Override
        public void onSuccess() {
            done.countDown();
        }

        @Override
        public void onFailure(@NonNull AuthFailure result) {
            failure = result;
            done.countDown();
        }
    }
}
