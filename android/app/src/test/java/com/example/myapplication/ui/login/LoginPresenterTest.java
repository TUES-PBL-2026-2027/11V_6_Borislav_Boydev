package com.example.myapplication.ui.login;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;

import com.example.myapplication.auth.AuthCallback;
import com.example.myapplication.auth.AuthFailure;
import com.example.myapplication.auth.AuthService;
import com.example.myapplication.auth.Credentials;
import com.example.myapplication.auth.validation.EmailPasswordValidator;
import com.example.myapplication.auth.validation.ValidationResult;

import org.junit.Before;
import org.junit.Test;

public class LoginPresenterTest {
    private FakeAuth auth;
    private FakeView view;
    private LoginPresenter presenter;
    @Before
    public void setUp() {
        auth = new FakeAuth();
        view = new FakeView();
        presenter = new LoginPresenter(auth, new EmailPasswordValidator());
        presenter.attach(view);
    }
    @Test
    public void startsInSignInMode() {
        assertEquals(AuthMode.SIGN_IN, view.mode);
    }
    @Test
    public void invalidInput_showsErrors_andDoesNotCallService() {
        presenter.onSubmitClicked("not-an-email", "", "");
        assertFalse(view.lastErrors.isValid());
        assertNull(auth.pending);
    }
    @Test
    public void signIn_showsLoading_thenNavigatesToHome() {
        presenter.onSubmitClicked("ana@sipy.bg", "pw", "");
        assertTrue(view.loading);
        assertEquals("signIn", auth.lastCall);
        assertEquals("ana@sipy.bg", auth.lastCredentials.email());
        auth.pending.onSuccess();
        assertFalse(view.loading);
        assertEquals(AuthMode.SIGN_IN, view.navigatedAfter);
    }
    @Test
    public void switchToSignUp_usesSignUp_andNavigatesToAddDevice() {
        presenter.onSwitchModeClicked();
        assertEquals(AuthMode.SIGN_UP, view.mode);
        presenter.onSubmitClicked("ana@sipy.bg", "longenough", "longenough");
        assertEquals("signUp", auth.lastCall);
        auth.pending.onSuccess();
        assertEquals(AuthMode.SIGN_UP, view.navigatedAfter);
    }
    @Test
    public void secondSubmitWhileInFlight_isIgnored() {
        presenter.onSubmitClicked("ana@sipy.bg", "pw", "");
        presenter.onSubmitClicked("ana@sipy.bg", "pw", "");
        assertEquals(1, auth.calls);
    }
    @Test
    public void failure_stopsLoading_andShowsMessage() {
        presenter.onSubmitClicked("ana@sipy.bg", "pw", "");
        auth.pending.onFailure(AuthFailure.INVALID_CREDENTIALS);
        assertFalse(view.loading);
        assertEquals(AuthFailure.INVALID_CREDENTIALS, view.failure);
    }
    @Test
    public void resultAfterDetach_doesNotTouchView() {
        presenter.onSubmitClicked("ana@sipy.bg", "pw", "");
        presenter.detach();
        auth.pending.onSuccess();
        assertNull(view.navigatedAfter);
    }
    private static final class FakeAuth implements AuthService {
        AuthCallback pending;
        Credentials lastCredentials;
        String lastCall;
        int calls;
        @Override
        public void signIn(@NonNull Credentials credentials, @NonNull AuthCallback callback) {
            record("signIn", credentials, callback);
        }
        @Override
        public void signUp(@NonNull Credentials credentials, @NonNull AuthCallback callback) {
            record("signUp", credentials, callback);
        }
        private void record(String call, Credentials credentials, AuthCallback callback) {
            calls++;
            lastCall = call;
            lastCredentials = credentials;
            pending = callback;
        }
    }
    private static final class FakeView implements LoginContract.View {
        AuthMode mode;
        ValidationResult lastErrors;
        boolean loading;
        AuthFailure failure;
        AuthMode navigatedAfter;
        @Override public void renderMode(@NonNull AuthMode mode) { this.mode = mode; }
        @Override public void showFieldErrors(@NonNull ValidationResult result) { lastErrors = result; }
        @Override public void clearFieldErrors() { lastErrors = null; }
        @Override public void setLoading(boolean loading) { this.loading = loading; }
        @Override public void showAuthFailure(@NonNull AuthFailure failure) { this.failure = failure; }
        @Override public void navigateAfterAuth(@NonNull AuthMode completedMode) { navigatedAfter = completedMode; }
    }
}
