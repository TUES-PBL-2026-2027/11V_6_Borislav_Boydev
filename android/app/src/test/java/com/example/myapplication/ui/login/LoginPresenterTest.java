package tues.sipy.app.ui.login;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;

import tues.sipy.app.auth.AuthFailure;
import tues.sipy.app.auth.PendingCredentials;
import tues.sipy.app.auth.validation.EmailPasswordValidator;
import tues.sipy.app.auth.validation.ValidationResult;
import tues.sipy.app.testing.MockAuthService;

import org.junit.Before;
import org.junit.Test;

public class LoginPresenterTest {

    private MockAuthService auth;
    private PendingCredentials pending;
    private RecordingView view;
    private LoginPresenter presenter;

    @Before
    public void setUp() {
        auth = new MockAuthService();
        pending = new PendingCredentials();
        view = new RecordingView();
        presenter = new LoginPresenter(auth, new EmailPasswordValidator(), pending);
        presenter.attach(view);
    }

    @Test
    public void invalidInput_showsErrors_andDoesNotCallService() {
        presenter.onSubmitClicked("not-an-email", "");
        assertFalse(view.lastErrors.isValid());
        assertNull(auth.pendingSignIn);
    }

    @Test
    public void signIn_showsLoading_thenNavigatesToHome() {
        presenter.onSubmitClicked(" ana@sipy.bg ", "pw");
        assertTrue(view.loading);
        assertEquals("ana@sipy.bg", auth.lastSignIn.email());
        auth.pendingSignIn.onSuccess();
        assertFalse(view.loading);
        assertTrue(view.navigated);
    }

    @Test
    public void secondSubmitWhileInFlight_isIgnored() {
        presenter.onSubmitClicked("ana@sipy.bg", "pw");
        presenter.onSubmitClicked("ana@sipy.bg", "pw");
        assertEquals(1, auth.signInCalls);
    }

    @Test
    public void failure_stopsLoading_andShowsMessage() {
        presenter.onSubmitClicked("ana@sipy.bg", "pw");
        auth.pendingSignIn.onFailure(AuthFailure.INVALID_CREDENTIALS);
        assertFalse(view.loading);
        assertEquals(AuthFailure.INVALID_CREDENTIALS, view.failure);
    }

    @Test
    public void unconfirmedAccount_goesToConfirmScreen_andKeepsTheCredentials() {
        presenter.onSubmitClicked("ana@sipy.bg", "Secret-1");
        auth.pendingSignIn.onFailure(AuthFailure.NOT_CONFIRMED);
        assertEquals("ana@sipy.bg", view.confirmEmail);
        assertNull(view.failure);
        assertSame(auth.lastSignIn, pending.forEmail("ana@sipy.bg"));
    }

    @Test
    public void resultAfterDetach_doesNotTouchView() {
        presenter.onSubmitClicked("ana@sipy.bg", "pw");
        presenter.detach();
        auth.pendingSignIn.onSuccess();
        assertFalse(view.navigated);
    }

    private static final class RecordingView implements LoginContract.View {
        ValidationResult lastErrors;
        boolean loading;
        AuthFailure failure;
        boolean navigated;
        String confirmEmail;

        @Override public void showFieldErrors(@NonNull ValidationResult result) { lastErrors = result; }
        @Override public void clearFieldErrors() { lastErrors = null; }
        @Override public void setLoading(boolean value) { loading = value; }
        @Override public void showAuthFailure(@NonNull AuthFailure shown) { failure = shown; }
        @Override public void navigateAfterSignIn() { navigated = true; }
        @Override public void navigateToConfirm(@NonNull String email) { confirmEmail = email; }
    }
}
