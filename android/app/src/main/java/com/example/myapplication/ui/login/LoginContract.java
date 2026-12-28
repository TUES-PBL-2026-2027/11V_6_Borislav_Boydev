package tues.sipy.app.ui.login;

import androidx.annotation.NonNull;

import tues.sipy.app.auth.AuthFailure;
import tues.sipy.app.auth.validation.ValidationResult;

public interface LoginContract {

    interface View {
        void showFieldErrors(@NonNull ValidationResult result);

        void clearFieldErrors();

        void setLoading(boolean loading);

        void showAuthFailure(@NonNull AuthFailure failure);

        void navigateAfterSignIn();

        void navigateToConfirm(@NonNull String email);
    }

    interface Presenter {
        void attach(@NonNull View view);

        void detach();

        void onSubmitClicked(@NonNull String email, @NonNull String password);
    }
}
