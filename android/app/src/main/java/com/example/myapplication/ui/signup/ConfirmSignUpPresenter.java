package tues.sipy.app.ui.signup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.auth.AuthCallback;
import tues.sipy.app.auth.AuthFailure;
import tues.sipy.app.auth.AuthService;
import tues.sipy.app.auth.Credentials;
import tues.sipy.app.auth.PendingCredentials;
import tues.sipy.app.auth.validation.CredentialsValidator;
import tues.sipy.app.auth.validation.ValidationError;

public final class ConfirmSignUpPresenter implements ConfirmSignUpContract.Presenter {

    private final AuthService authService;
    private final CredentialsValidator validator;
    private final PendingCredentials pending;
    private final String email;
    @Nullable private ConfirmSignUpContract.View view;
    private boolean confirming;
    private boolean resending;

    public ConfirmSignUpPresenter(@NonNull AuthService authService, @NonNull CredentialsValidator validator,
                                  @NonNull PendingCredentials pending, @NonNull String email) {
        this.authService = authService;
        this.validator = validator;
        this.pending = pending;
        this.email = email;
    }

    @Override
    public void attach(@NonNull ConfirmSignUpContract.View view) {
        this.view = view;
        view.showEmail(email);
        view.setConfirmLoading(confirming);
        view.setResendLoading(resending);
    }

    @Override
    public void detach() {
        view = null;
    }

    @Override
    public void onConfirmClicked(@NonNull String code) {
        if (confirming || view == null) {
            return;
        }
        ValidationError error = validator.validateCode(code);
        if (error != null) {
            view.showCodeError(error);
            return;
        }
        view.clearCodeError();
        setConfirming(true);
        authService.confirmSignUp(email, code.trim(), new AuthCallback() {
            @Override
            public void onSuccess() {
                signInAfterConfirmation();
            }

            @Override
            public void onFailure(@NonNull AuthFailure failure) {
                setConfirming(false);
                if (view != null) {
                    view.showCodeFailure(failure);
                }
            }
        });
    }

    @Override
    public void onResendClicked() {
        if (resending || view == null) {
            return;
        }
        setResending(true);
        authService.resendCode(email, new AuthCallback() {
            @Override
            public void onSuccess() {
                setResending(false);
                if (view != null) {
                    view.clearCodeError();
                    view.showCodeResent();
                }
            }

            @Override
            public void onFailure(@NonNull AuthFailure failure) {
                setResending(false);
                if (view != null) {
                    view.showCodeFailure(failure);
                }
            }
        });
    }

    private void signInAfterConfirmation() {
        Credentials credentials = pending.forEmail(email);
        if (credentials == null) {
            finishWithManualSignIn();
            return;
        }
        authService.signIn(credentials, new AuthCallback() {
            @Override
            public void onSuccess() {
                pending.clear();
                setConfirming(false);
                if (view != null) {
                    view.navigateAfterSignIn();
                }
            }

            @Override
            public void onFailure(@NonNull AuthFailure failure) {
                finishWithManualSignIn();
            }
        });
    }

    private void finishWithManualSignIn() {
        pending.clear();
        setConfirming(false);
        if (view != null) {
            view.navigateToSignIn(email);
        }
    }

    private void setConfirming(boolean value) {
        confirming = value;
        if (view != null) {
            view.setConfirmLoading(value);
        }
    }

    private void setResending(boolean value) {
        resending = value;
        if (view != null) {
            view.setResendLoading(value);
        }
    }
}
