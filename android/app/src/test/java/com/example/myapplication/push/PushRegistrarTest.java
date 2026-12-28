package tues.sipy.app.push;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;

import tues.sipy.app.data.DataCallback;
import tues.sipy.app.data.PushTokenSink;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class PushRegistrarTest {

    private static final String TOKEN = "fcm-token-1";

    private final MockPushTokenSource source = new MockPushTokenSource();
    private final MockPushTokenSink sink = new MockPushTokenSink();
    private String userId = "user-1";
    private final PushRegistrar registrar = new PushRegistrar(() -> userId, source, sink);

    @Test
    public void signedIn_sendsTheCurrentToken() {
        registrar.registerCurrentToken();
        source.deliver(TOKEN);

        assertEquals(List.of(TOKEN), sink.sent);
    }

    @Test
    public void signedOut_doesNotAskFirebaseForAToken() {
        userId = null;
        registrar.registerCurrentToken();

        assertEquals(0, source.requests);
        assertTrue(sink.sent.isEmpty());
    }

    @Test
    public void signingOutBeforeTheTokenArrives_sendsNothing() {
        registrar.registerCurrentToken();
        userId = null;
        source.deliver(TOKEN);

        assertTrue(sink.sent.isEmpty());
    }

    @Test
    public void newToken_isSentWhileSignedIn() {
        registrar.onNewToken(TOKEN);

        assertEquals(List.of(TOKEN), sink.sent);
    }

    @Test
    public void newToken_isNotSentWhenSignedOut() {
        userId = null;
        registrar.onNewToken(TOKEN);

        assertTrue(sink.sent.isEmpty());
    }

    private static final class MockPushTokenSource implements PushTokenSource {

        private final List<Listener> listeners = new ArrayList<>();
        private int requests;

        @Override
        public void fetch(@NonNull Listener listener) {
            requests++;
            listeners.add(listener);
        }

        void deliver(String token) {
            for (Listener listener : listeners) {
                listener.onToken(token);
            }
        }
    }

    private static final class MockPushTokenSink implements PushTokenSink {

        private final List<String> sent = new ArrayList<>();

        @Override
        public void register(@NonNull String token, @NonNull DataCallback<Void> callback) {
            sent.add(token);
        }
    }
}
