package tues.sipy.app.auth;

import androidx.annotation.NonNull;

public interface AuthService {

    void signIn(@NonNull Credentials credentials, @NonNull AuthCallback callback);

    void signUp(@NonNull Credentials credentials, @NonNull SignUpCallback callback);

    void confirmSignUp(@NonNull String email, @NonNull String code, @NonNull AuthCallback callback);

    void resendCode(@NonNull String email, @NonNull AuthCallback callback);
}
