package tues.sipy.app.ui.signup;

import androidx.annotation.NonNull;

import tues.sipy.app.auth.AuthFailure;
import tues.sipy.app.auth.validation.ValidationResult;

public interface SignUpContract {

    interface View {
        void showFieldErrors(@NonNull ValidationResult result);

        void clearFieldErrors();

        void showEmailFailure(@NonNull AuthFailure failure);

        void showPasswordFailure(@NonNull AuthFailure failure);

        void showAuthFailure(@NonNull AuthFailure failure);

        void setLoading(boolean loading);

        void navigateToConfirm(@NonNull String email);

        void navigateAfterSignIn();
    }

    interface Presenter {
        void attach(@NonNull View view);

        void detach();

        void onSubmitClicked(@NonNull String email, @NonNull String password, @NonNull String repeat);
    }
}
