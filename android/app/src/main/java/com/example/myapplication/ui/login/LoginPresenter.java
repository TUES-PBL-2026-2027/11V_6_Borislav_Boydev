package tues.sipy.app.ui.login;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.auth.AuthCallback;
import tues.sipy.app.auth.AuthFailure;
import tues.sipy.app.auth.AuthService;
import tues.sipy.app.auth.Credentials;
import tues.sipy.app.auth.PendingCredentials;
import tues.sipy.app.auth.validation.CredentialsValidator;
import tues.sipy.app.auth.validation.ValidationResult;

public final class LoginPresenter implements LoginContract.Presenter {

    private final AuthService authService;
    private final CredentialsValidator validator;
    private final PendingCredentials pending;
    @Nullable private LoginContract.View view;
    private boolean requestInFlight;

    public LoginPresenter(@NonNull AuthService authService, @NonNull CredentialsValidator validator,
                          @NonNull PendingCredentials pending) {
        this.authService = authService;
        this.validator = validator;
        this.pending = pending;
    }

    @Override
    public void attach(@NonNull LoginContract.View view) {
        this.view = view;
        view.setLoading(requestInFlight);
    }

    @Override
    public void detach() {
        view = null;
    }

    @Override
    public void onSubmitClicked(@NonNull String email, @NonNull String password) {
        if (requestInFlight || view == null) {
            return;
        }
        ValidationResult result = validator.validateSignIn(email, password);
        if (!result.isValid()) {
            view.showFieldErrors(result);
            return;
        }
        view.clearFieldErrors();
        setInFlight(true);
        Credentials credentials = new Credentials(email.trim(), password);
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
                if (failure.kind() == AuthFailure.Kind.NOT_CONFIRMED) {
                    pending.remember(credentials);
                    if (view != null) {
                        view.navigateToConfirm(credentials.email());
                    }
                } else if (view != null) {
                    view.showAuthFailure(failure);
                }
            }
        });
    }

    private void setInFlight(boolean inFlight) {
        requestInFlight = inFlight;
        if (view != null) {
            view.setLoading(inFlight);
        }
    }
}
