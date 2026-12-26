package tues.sipy.app.ui.login;

import androidx.annotation.NonNull;

import tues.sipy.app.auth.AuthFailure;
import tues.sipy.app.auth.validation.ValidationResult;

public interface LoginContract {
    interface View {
        void renderMode(@NonNull AuthMode mode);
        void showFieldErrors(@NonNull ValidationResult result);
        void clearFieldErrors();
        void setLoading(boolean loading);
        void showAuthFailure(@NonNull AuthFailure failure);
        void navigateAfterAuth(@NonNull AuthMode completedMode);
    }
    interface Presenter {
        void attach(@NonNull View view);
        void detach();
        void onSwitchModeClicked();
        void onSubmitClicked(@NonNull String email, @NonNull String password, @NonNull String confirmation);
    }
}
