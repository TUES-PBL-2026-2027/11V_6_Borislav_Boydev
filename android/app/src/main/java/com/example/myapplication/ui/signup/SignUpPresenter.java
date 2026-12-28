package tues.sipy.app.ui.signup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.auth.AuthCallback;
import tues.sipy.app.auth.AuthFailure;
import tues.sipy.app.auth.AuthService;
import tues.sipy.app.auth.Credentials;
import tues.sipy.app.auth.PendingCredentials;
import tues.sipy.app.auth.SignUpCallback;
import tues.sipy.app.auth.validation.CredentialsValidator;
import tues.sipy.app.auth.validation.ValidationResult;

public final class SignUpPresenter implements SignUpContract.Presenter {

    private final AuthService authService;
    private final CredentialsValidator validator;
    private final PendingCredentials pending;
    @Nullable private SignUpContract.View view;
    private boolean requestInFlight;

    public SignUpPresenter(@NonNull AuthService authService, @NonNull CredentialsValidator validator,
                           @NonNull PendingCredentials pending) {
        this.authService = authService;
        this.validator = validator;
        this.pending = pending;
    }

    @Override
    public void attach(@NonNull SignUpContract.View view) {
        this.view = view;
        view.setLoading(requestInFlight);
    }

    @Override
    public void detach() {
        view = null;
    }

    @Override
    public void onSubmitClicked(@NonNull String email, @NonNull String password, @NonNull String repeat) {
        if (requestInFlight || view == null) {
            return;
        }
        ValidationResult result = validator.validateSignUp(email, password, repeat);
        if (!result.isValid()) {
            view.showFieldErrors(result);
            return;
        }
        view.clearFieldErrors();
        setInFlight(true);
        Credentials credentials = new Credentials(email.trim(), password);
        authService.signUp(credentials, new SignUpCallback() {
            @Override
            public void onSignedUp(boolean confirmed) {
                if (confirmed) {
                    signIn(credentials);
                    return;
                }
                setInFlight(false);
                pending.remember(credentials);
                if (view != null) {
                    view.navigateToConfirm(credentials.email());
                }
            }

            @Override
            public void onFailure(@NonNull AuthFailure failure) {
                setInFlight(false);
                showFailure(failure);
            }
        });
    }

    private void signIn(Credentials credentials) {
        authService.signIn(credentials, new AuthCallback() {
            @Override
            public void onSuccess() {
                setInFlight(false);
                if (view != null) {
                    view.navigateAfterSignIn();
                }
            }

            @Override
            public void onFailure(@NonNull AuthFailure failure) {
                setInFlight(false);
                showFailure(failure);
            }
        });
    }

    private void showFailure(AuthFailure failure) {
        if (view == null) {
            return;
        }
        switch (failure.kind()) {
            case ACCOUNT_EXISTS:
                view.showEmailFailure(failure);
                break;
            case INVALID_PASSWORD:
                view.showPasswordFailure(failure);
                break;
            default:
                view.showAuthFailure(failure);
        }
    }

    private void setInFlight(boolean inFlight) {
        requestInFlight = inFlight;
        if (view != null) {
            view.setLoading(inFlight);
        }
    }
}
