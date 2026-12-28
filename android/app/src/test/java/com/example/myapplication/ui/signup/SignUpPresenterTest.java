package tues.sipy.app.ui.signup;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;

import tues.sipy.app.auth.AuthFailure;
import tues.sipy.app.auth.PendingCredentials;
import tues.sipy.app.auth.validation.EmailPasswordValidator;
import tues.sipy.app.auth.validation.ValidationError;
import tues.sipy.app.auth.validation.ValidationResult;
import tues.sipy.app.testing.MockAuthService;

import org.junit.Before;
import org.junit.Test;

public class SignUpPresenterTest {

    private static final String EMAIL = "ana@sipy.bg";
    private static final String PASSWORD = "Secret-12";

    private MockAuthService auth;
    private PendingCredentials pending;
    private RecordingView view;
    private SignUpPresenter presenter;

    @Before
    public void setUp() {
        auth = new MockAuthService();
        pending = new PendingCredentials();
        view = new RecordingView();
        presenter = new SignUpPresenter(auth, new EmailPasswordValidator(), pending);
        presenter.attach(view);
    }

    @Test
    public void weakPassword_andMismatch_showErrors_withoutCallingCognito() {
        presenter.onSubmitClicked("ana@", "secret", "other");
        assertEquals(ValidationError.INVALID_EMAIL, view.lastErrors.email());
        assertEquals(ValidationError.WEAK_PASSWORD, view.lastErrors.password());
        assertEquals(ValidationError.PASSWORDS_MISMATCH, view.lastErrors.repeat());
        assertEquals(0, auth.signUpCalls);
    }

    @Test
    public void signUp_sendsTrimmedEmail_thenGoesToConfirm_andKeepsTheCredentials() {
        presenter.onSubmitClicked(" " + EMAIL + " ", PASSWORD, PASSWORD);
        assertTrue(view.loading);
        assertEquals(EMAIL, auth.lastSignUp.email());
        auth.pendingSignUp.onSignedUp(false);
        assertFalse(view.loading);
        assertEquals(EMAIL, view.confirmEmail);
        assertSame(auth.lastSignUp, pending.forEmail(EMAIL));
        assertEquals(0, auth.signInCalls);
    }

    @Test
    public void alreadyConfirmedAccount_signsInStraightAway() {
        presenter.onSubmitClicked(EMAIL, PASSWORD, PASSWORD);
        auth.pendingSignUp.onSignedUp(true);
        assertTrue(view.loading);
        assertEquals(EMAIL, auth.lastSignIn.email());
        auth.pendingSignIn.onSuccess();
        assertFalse(view.loading);
        assertTrue(view.navigatedHome);
        assertNull(view.confirmEmail);
    }

    @Test
    public void existingAccount_isShownOnTheEmailField() {
        presenter.onSubmitClicked(EMAIL, PASSWORD, PASSWORD);
        auth.pendingSignUp.onFailure(AuthFailure.ACCOUNT_EXISTS);
        assertEquals(AuthFailure.ACCOUNT_EXISTS, view.emailFailure);
        assertNull(view.confirmEmail);
        assertNull(pending.forEmail(EMAIL));
    }

    @Test
    public void cognitoPasswordRules_areShownOnThePasswordField() {
        AuthFailure rules = AuthFailure.withMessage(AuthFailure.Kind.INVALID_PASSWORD,
                "Password did not conform with policy: Password must have symbol characters");
        presenter.onSubmitClicked(EMAIL, PASSWORD, PASSWORD);
        auth.pendingSignUp.onFailure(rules);
        assertEquals(rules, view.passwordFailure);
    }

    @Test
    public void otherFailures_areShownAsMessage() {
        presenter.onSubmitClicked(EMAIL, PASSWORD, PASSWORD);
        auth.pendingSignUp.onFailure(AuthFailure.NETWORK);
        assertFalse(view.loading);
        assertEquals(AuthFailure.NETWORK, view.failure);
    }

    @Test
    public void secondSubmitWhileInFlight_isIgnored() {
        presenter.onSubmitClicked(EMAIL, PASSWORD, PASSWORD);
        presenter.onSubmitClicked(EMAIL, PASSWORD, PASSWORD);
        assertEquals(1, auth.signUpCalls);
    }

    private static final class RecordingView implements SignUpContract.View {
        ValidationResult lastErrors;
        AuthFailure emailFailure;
        AuthFailure passwordFailure;
        AuthFailure failure;
        boolean loading;
        String confirmEmail;
        boolean navigatedHome;

        @Override public void showFieldErrors(@NonNull ValidationResult result) { lastErrors = result; }
        @Override public void clearFieldErrors() { lastErrors = null; }
        @Override public void showEmailFailure(@NonNull AuthFailure shown) { emailFailure = shown; }
        @Override public void showPasswordFailure(@NonNull AuthFailure shown) { passwordFailure = shown; }
        @Override public void showAuthFailure(@NonNull AuthFailure shown) { failure = shown; }
        @Override public void setLoading(boolean value) { loading = value; }
        @Override public void navigateToConfirm(@NonNull String email) { confirmEmail = email; }
        @Override public void navigateAfterSignIn() { navigatedHome = true; }
    }
}
