package tues.sipy.app.auth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;

import tues.sipy.app.testing.FixedClock;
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
    private static final long NOW = 1_798_000_000_000L;
    private static final long ONE_HOUR_MS = 3_600_000L;

    private final MockWebServer server = new MockWebServer();
    private final InMemoryTokenStore tokens = new InMemoryTokenStore();
    private CognitoAuthService auth;

    @Before
    public void setUp() throws Exception {
        server.start();
        auth = new CognitoAuthService(new OkHttpClient(), server.url("/").toString(), "client-1", tokens,
                QueuedDispatcher.immediate(), new FixedClock(NOW));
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
        assertEquals("r-1", tokens.refreshToken());
        assertEquals(NOW + ONE_HOUR_MS, tokens.idTokenExpiresAt());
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
    public void refreshIdToken_sendsTheRefreshFlow_andKeepsTheRefreshToken() throws Exception {
        tokens.save("ana@sipy.bg", "id-old", "r-1", NOW);
        server.enqueue(new MockResponse().setBody("{\"AuthenticationResult\":{\"IdToken\":\"id-2\",\"ExpiresIn\":3600}}"));

        assertEquals("id-2", auth.refreshIdToken());
        assertEquals("id-2", tokens.idToken());
        assertEquals(NOW + ONE_HOUR_MS, tokens.idTokenExpiresAt());
        assertEquals("r-1", tokens.refreshToken());
        RecordedRequest request = server.takeRequest();
        assertEquals("AWSCognitoIdentityProviderService.InitiateAuth", request.getHeader("X-Amz-Target"));
        JSONObject body = new JSONObject(request.getBody().readUtf8());
        assertEquals("REFRESH_TOKEN_AUTH", body.getString("AuthFlow"));
        assertEquals("client-1", body.getString("ClientId"));
        assertEquals("r-1", body.getJSONObject("AuthParameters").getString("REFRESH_TOKEN"));
    }

    @Test
    public void rejectedRefresh_returnsNull_andKeepsTheOldToken() throws Exception {
        tokens.save("ana@sipy.bg", "id-old", "r-1", NOW);
        server.enqueue(new MockResponse().setResponseCode(400).setBody(
                "{\"__type\":\"NotAuthorizedException\",\"message\":\"Refresh Token has expired\"}"));

        assertNull(auth.refreshIdToken());
        assertEquals("id-old", tokens.idToken());
    }

    @Test
    public void refreshWithoutARefreshToken_sendsNothing() throws Exception {
        assertNull(auth.refreshIdToken());
        assertEquals(0, server.getRequestCount());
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
        assertEquals(AuthFailure.INVALID_CREDENTIALS, CognitoAuthService.failureOf("UserNotFoundException", ""));
        assertEquals(AuthFailure.NOT_CONFIRMED,
                CognitoAuthService.failureOf("com.amazonaws#UserNotConfirmedException", ""));
        assertEquals(AuthFailure.ACCOUNT_EXISTS, CognitoAuthService.failureOf("UsernameExistsException", "x"));
        assertEquals(AuthFailure.WRONG_CODE, CognitoAuthService.failureOf("CodeMismatchException", "x"));
        assertEquals(AuthFailure.CODE_EXPIRED, CognitoAuthService.failureOf("ExpiredCodeException", "x"));
        assertEquals(AuthFailure.TOO_MANY_ATTEMPTS, CognitoAuthService.failureOf("TooManyRequestsException", ""));
        assertEquals(AuthFailure.TOO_MANY_ATTEMPTS, CognitoAuthService.failureOf("LimitExceededException", ""));
        assertEquals(AuthFailure.withMessage(AuthFailure.Kind.INVALID_PARAMETER, "Invalid email address format."),
                CognitoAuthService.failureOf("InvalidParameterException", "Invalid email address format."));
        assertEquals(AuthFailure.UNKNOWN, CognitoAuthService.failureOf("", ""));
    }

    @Test
    public void signUp_sendsEmailAsUsernameAndAttribute() throws Exception {
        server.enqueue(new MockResponse().setBody(
                "{\"UserConfirmed\":false,\"CodeDeliveryDetails\":{\"DeliveryMedium\":\"EMAIL\"},\"UserSub\":\"u-1\"}"));
        SignUpOutcome outcome = new SignUpOutcome();
        auth.signUp(new Credentials("ana@sipy.bg", "Secret-12"), outcome);
        assertTrue(outcome.done.await(TIMEOUT_SECONDS, TimeUnit.SECONDS));

        assertFalse(outcome.confirmed);
        assertNull(outcome.failure);
        RecordedRequest request = server.takeRequest();
        assertEquals("AWSCognitoIdentityProviderService.SignUp", request.getHeader("X-Amz-Target"));
        JSONObject body = new JSONObject(request.getBody().readUtf8());
        assertEquals("client-1", body.getString("ClientId"));
        assertEquals("ana@sipy.bg", body.getString("Username"));
        assertEquals("Secret-12", body.getString("Password"));
        JSONObject attribute = body.getJSONArray("UserAttributes").getJSONObject(0);
        assertEquals("email", attribute.getString("Name"));
        assertEquals("ana@sipy.bg", attribute.getString("Value"));
        assertNull(tokens.idToken());
    }

    @Test
    public void signUp_withPolicyError_carriesCognitosMessage() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(400).setBody(
                "{\"__type\":\"InvalidPasswordException\",\"message\":\"Password must have symbol characters\"}"));
        SignUpOutcome outcome = new SignUpOutcome();
        auth.signUp(new Credentials("ana@sipy.bg", "Secret12"), outcome);
        assertTrue(outcome.done.await(TIMEOUT_SECONDS, TimeUnit.SECONDS));

        assertEquals(AuthFailure.Kind.INVALID_PASSWORD, outcome.failure.kind());
        assertEquals("Password must have symbol characters", outcome.failure.message());
    }

    @Test
    public void confirmSignUp_sendsTheCode() throws Exception {
        server.enqueue(new MockResponse().setBody("{}"));
        Outcome outcome = await(callback -> auth.confirmSignUp("ana@sipy.bg", "123456", callback));

        assertNull(outcome.failure);
        RecordedRequest request = server.takeRequest();
        assertEquals("AWSCognitoIdentityProviderService.ConfirmSignUp", request.getHeader("X-Amz-Target"));
        JSONObject body = new JSONObject(request.getBody().readUtf8());
        assertEquals("client-1", body.getString("ClientId"));
        assertEquals("ana@sipy.bg", body.getString("Username"));
        assertEquals("123456", body.getString("ConfirmationCode"));
    }

    @Test
    public void confirmSignUp_wrongCode_isMapped() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(400).setBody(
                "{\"__type\":\"CodeMismatchException\",\"message\":\"Invalid verification code provided\"}"));
        assertEquals(AuthFailure.WRONG_CODE,
                await(callback -> auth.confirmSignUp("ana@sipy.bg", "000000", callback)).failure);
    }

    @Test
    public void resendCode_sendsTheUsername() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"CodeDeliveryDetails\":{\"DeliveryMedium\":\"EMAIL\"}}"));
        Outcome outcome = await(callback -> auth.resendCode("ana@sipy.bg", callback));

        assertNull(outcome.failure);
        RecordedRequest request = server.takeRequest();
        assertEquals("AWSCognitoIdentityProviderService.ResendConfirmationCode", request.getHeader("X-Amz-Target"));
        JSONObject body = new JSONObject(request.getBody().readUtf8());
        assertEquals("client-1", body.getString("ClientId"));
        assertEquals("ana@sipy.bg", body.getString("Username"));
    }

    private Outcome await(Call call) throws InterruptedException {
        Outcome outcome = new Outcome();
        call.start(outcome);
        assertTrue(outcome.done.await(TIMEOUT_SECONDS, TimeUnit.SECONDS));
        return outcome;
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

    private interface Call {
        void start(AuthCallback callback);
    }

    private static final class SignUpOutcome implements SignUpCallback {
        final CountDownLatch done = new CountDownLatch(1);
        boolean confirmed;
        AuthFailure failure;

        @Override
        public void onSignedUp(boolean result) {
            confirmed = result;
            done.countDown();
        }

        @Override
        public void onFailure(@NonNull AuthFailure result) {
            failure = result;
            done.countDown();
        }
    }
}
