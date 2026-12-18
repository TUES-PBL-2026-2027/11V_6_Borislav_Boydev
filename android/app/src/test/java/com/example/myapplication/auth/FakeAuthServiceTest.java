package com.example.myapplication.auth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;

import com.example.myapplication.testing.QueuedDispatcher;

import org.junit.Test;

public class FakeAuthServiceTest {

    private final InMemorySession session = new InMemorySession();
    private final FakeAuthService auth = new FakeAuthService(session, QueuedDispatcher.immediate());

    @Test
    public void signUp_thenSignIn_startsASession() {
        Outcome up = new Outcome();
        auth.signUp(new Credentials("Ana@Sipy.bg", "longenough"), up);
        assertTrue(up.succeeded);
        assertEquals("ana@sipy.bg", session.userId());

        session.end();
        Outcome in = new Outcome();
        auth.signIn(new Credentials("ana@sipy.bg ", "longenough"), in);
        assertTrue(in.succeeded);
        assertEquals("ana@sipy.bg", session.userId());
    }

    @Test
    public void wrongPassword_andUnknownEmail_lookTheSame() {
        auth.addAccount("ana@sipy.bg", "longenough");
        Outcome wrong = new Outcome();
        auth.signIn(new Credentials("ana@sipy.bg", "nope"), wrong);
        Outcome unknown = new Outcome();
        auth.signIn(new Credentials("ivan@sipy.bg", "longenough"), unknown);
        assertEquals(AuthFailure.INVALID_CREDENTIALS, wrong.failure);
        assertEquals(AuthFailure.INVALID_CREDENTIALS, unknown.failure);
        assertNull(session.userId());
    }

    @Test
    public void signUp_withATakenEmail_fails() {
        auth.addAccount("ana@sipy.bg", "longenough");
        Outcome outcome = new Outcome();
        auth.signUp(new Credentials("ANA@sipy.bg", "different1"), outcome);
        assertEquals(AuthFailure.ACCOUNT_EXISTS, outcome.failure);
    }

    private static final class Outcome implements AuthCallback {
        boolean succeeded;
        AuthFailure failure;

        @Override
        public void onSuccess() {
            succeeded = true;
        }

        @Override
        public void onFailure(@NonNull AuthFailure f) {
            failure = f;
        }
    }
}
