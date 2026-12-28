package tues.sipy.app.testing;

import androidx.annotation.NonNull;

import tues.sipy.app.auth.AuthCallback;
import tues.sipy.app.auth.AuthService;
import tues.sipy.app.auth.Credentials;
import tues.sipy.app.auth.SignUpCallback;

public final class MockAuthService implements AuthService {

    public int signInCalls;
    public Credentials lastSignIn;
    public AuthCallback pendingSignIn;

    public int signUpCalls;
    public Credentials lastSignUp;
    public SignUpCallback pendingSignUp;

    public int confirmCalls;
    public String confirmedEmail;
    public String confirmedCode;
    public AuthCallback pendingConfirm;

    public int resendCalls;
    public String resentEmail;
    public AuthCallback pendingResend;

    @Override
    public void signIn(@NonNull Credentials credentials, @NonNull AuthCallback callback) {
        signInCalls++;
        lastSignIn = credentials;
        pendingSignIn = callback;
    }

    @Override
    public void signUp(@NonNull Credentials credentials, @NonNull SignUpCallback callback) {
        signUpCalls++;
        lastSignUp = credentials;
        pendingSignUp = callback;
    }

    @Override
    public void confirmSignUp(@NonNull String email, @NonNull String code, @NonNull AuthCallback callback) {
        confirmCalls++;
        confirmedEmail = email;
        confirmedCode = code;
        pendingConfirm = callback;
    }

    @Override
    public void resendCode(@NonNull String email, @NonNull AuthCallback callback) {
        resendCalls++;
        resentEmail = email;
        pendingResend = callback;
    }
}
