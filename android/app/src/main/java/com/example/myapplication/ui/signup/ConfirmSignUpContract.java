package tues.sipy.app.ui.signup;

import androidx.annotation.NonNull;

import tues.sipy.app.auth.AuthFailure;
import tues.sipy.app.auth.validation.ValidationError;

public interface ConfirmSignUpContract {

    interface View {
        void showEmail(@NonNull String email);

        void showCodeError(@NonNull ValidationError error);

        void showCodeFailure(@NonNull AuthFailure failure);

        void clearCodeError();

        void setConfirmLoading(boolean loading);

        void setResendLoading(boolean loading);

        void showCodeResent();

        void navigateAfterSignIn();

        void navigateToSignIn(@NonNull String email);
    }

    interface Presenter {
        void attach(@NonNull View view);

        void detach();

        void onConfirmClicked(@NonNull String code);

        void onResendClicked();
    }
}
