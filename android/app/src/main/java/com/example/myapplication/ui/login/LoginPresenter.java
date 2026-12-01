package com.example.myapplication.ui.login;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.auth.AuthCallback;
import com.example.myapplication.auth.AuthFailure;
import com.example.myapplication.auth.AuthService;
import com.example.myapplication.auth.Credentials;
import com.example.myapplication.auth.validation.CredentialsValidator;
import com.example.myapplication.auth.validation.ValidationResult;

public final class LoginPresenter implements LoginContract.Presenter {
    private final AuthService authService;
    private final CredentialsValidator validator;
    @Nullable private LoginContract.View view;
    private AuthMode mode = AuthMode.SIGN_IN;
    private boolean requestInFlight;
    public LoginPresenter(@NonNull AuthService authService, @NonNull CredentialsValidator validator) {
        this.authService = authService;
        this.validator = validator;
    }
    @Override
    public void attach(@NonNull LoginContract.View view) {
        this.view = view;
        view.renderMode(mode);
        view.setLoading(requestInFlight);
    }
    @Override
    public void detach() {
        view = null;
    }
    @Override
    public void onSwitchModeClicked() {
        if (requestInFlight || view == null) {
            return;
        }
        mode = mode.opposite();
        view.clearFieldErrors();
        view.renderMode(mode);
    }
    @Override
    public void onSubmitClicked(@NonNull String email, @NonNull String password, @NonNull String confirmation) {
        if (requestInFlight || view == null) {
            return;
        }
        ValidationResult result = mode == AuthMode.SIGN_IN
                ? validator.validateSignIn(email, password)
                : validator.validateSignUp(email, password, confirmation);
        if (!result.isValid()) {
            view.showFieldErrors(result);
            return;
        }
        view.clearFieldErrors();
        setInFlight(true);
        Credentials credentials = new Credentials(email.trim(), password);
        AuthCallback callback = callbackFor(mode);
        if (mode == AuthMode.SIGN_IN) {
            authService.signIn(credentials, callback);
        } else {
            authService.signUp(credentials, callback);
        }
    }
    private AuthCallback callbackFor(AuthMode submittedMode) {
        return new AuthCallback() {
            @Override
            public void onSuccess() {
                setInFlight(false);
                if (view != null) {
                    view.navigateAfterAuth(submittedMode);
                }
            }
            @Override
            public void onFailure(@NonNull AuthFailure failure) {
                setInFlight(false);
                if (view != null) {
                    view.showAuthFailure(failure);
                }
            }
        };
    }
    private void setInFlight(boolean inFlight) {
        requestInFlight = inFlight;
        if (view != null) {
            view.setLoading(inFlight);
        }
    }
}
