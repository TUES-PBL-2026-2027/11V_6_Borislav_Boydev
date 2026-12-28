package tues.sipy.app.ui.signup;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;

import tues.sipy.app.auth.AuthFailure;
import tues.sipy.app.auth.Credentials;
import tues.sipy.app.auth.PendingCredentials;
import tues.sipy.app.auth.validation.EmailPasswordValidator;
import tues.sipy.app.auth.validation.ValidationError;
import tues.sipy.app.testing.MockAuthService;

import org.junit.Before;
import org.junit.Test;

public class ConfirmSignUpPresenterTest {

    private static final String EMAIL = "ana@sipy.bg";
    private static final String CODE = "123456";

    private MockAuthService auth;
    private PendingCredentials pending;
    private RecordingView view;
    private ConfirmSignUpPresenter presenter;

    @Before
    public void setUp() {
        auth = new MockAuthService();
        pending = new PendingCredentials();
        pending.remember(new Credentials(EMAIL, "Secret-12"));
        view = new RecordingView();
        presenter = new ConfirmSignUpPresenter(auth, new EmailPasswordValidator(), pending, EMAIL);
        presenter.attach(view);
    }

    @Test
    public void attach_showsTheEmail() {
        assertEquals(EMAIL, view.email);
    }

    @Test
    public void codeThatIsNotSixDigits_isRejectedLocally() {
        presenter.onConfirmClicked("12a45");
        assertEquals(ValidationError.INVALID_CODE, view.codeError);
        presenter.onConfirmClicked("");
        assertEquals(ValidationError.REQUIRED, view.codeError);
        assertEquals(0, auth.confirmCalls);
    }

    @Test
    public void confirm_thenSignsInAutomatically_andGoesHome() {
        presenter.onConfirmClicked(" " + CODE + " ");
        assertTrue(view.confirmLoading);
        assertEquals(EMAIL, auth.confirmedEmail);
        assertEquals(CODE, auth.confirmedCode);
        auth.pendingConfirm.onSuccess();
        assertEquals(EMAIL, auth.lastSignIn.email());
        assertEquals("Secret-12", auth.lastSignIn.password());
        auth.pendingSignIn.onSuccess();
        assertFalse(view.confirmLoading);
        assertTrue(view.navigatedHome);
        assertNull(pending.forEmail(EMAIL));
    }

    @Test
    public void wrongCode_isShownOnTheCodeField() {
        presenter.onConfirmClicked(CODE);
        auth.pendingConfirm.onFailure(AuthFailure.WRONG_CODE);
        assertFalse(view.confirmLoading);
        assertEquals(AuthFailure.WRONG_CODE, view.codeFailure);
        assertEquals(0, auth.signInCalls);
    }

    @Test
    public void withoutRememberedPassword_confirmGoesToSignIn() {
        pending.clear();
        presenter.onConfirmClicked(CODE);
        auth.pendingConfirm.onSuccess();
        assertEquals(0, auth.signInCalls);
        assertEquals(EMAIL, view.signInEmail);
    }

    @Test
    public void failedAutomaticSignIn_goesToSignIn() {
        presenter.onConfirmClicked(CODE);
        auth.pendingConfirm.onSuccess();
        auth.pendingSignIn.onFailure(AuthFailure.NETWORK);
        assertFalse(view.confirmLoading);
        assertEquals(EMAIL, view.signInEmail);
    }

    @Test
    public void resend_showsLoading_thenConfirmsTheNewCode() {
        presenter.onResendClicked();
        assertTrue(view.resendLoading);
        assertEquals(EMAIL, auth.resentEmail);
        presenter.onResendClicked();
        assertEquals(1, auth.resendCalls);
        auth.pendingResend.onSuccess();
        assertFalse(view.resendLoading);
        assertTrue(view.codeResent);
    }

    @Test
    public void resendFailure_isShownOnTheCodeField() {
        presenter.onResendClicked();
        auth.pendingResend.onFailure(AuthFailure.TOO_MANY_ATTEMPTS);
        assertEquals(AuthFailure.TOO_MANY_ATTEMPTS, view.codeFailure);
    }

    private static final class RecordingView implements ConfirmSignUpContract.View {
        String email;
        ValidationError codeError;
        AuthFailure codeFailure;
        boolean confirmLoading;
        boolean resendLoading;
        boolean codeResent;
        boolean navigatedHome;
        String signInEmail;

        @Override public void showEmail(@NonNull String shown) { email = shown; }
        @Override public void showCodeError(@NonNull ValidationError error) { codeError = error; }
        @Override public void showCodeFailure(@NonNull AuthFailure failure) { codeFailure = failure; }
        @Override public void clearCodeError() { codeError = null; codeFailure = null; }
        @Override public void setConfirmLoading(boolean loading) { confirmLoading = loading; }
        @Override public void setResendLoading(boolean loading) { resendLoading = loading; }
        @Override public void showCodeResent() { codeResent = true; }
        @Override public void navigateAfterSignIn() { navigatedHome = true; }
        @Override public void navigateToSignIn(@NonNull String shown) { signInEmail = shown; }
    }
}
