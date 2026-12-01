package com.example.myapplication;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.example.myapplication.auth.AuthService;
import com.example.myapplication.auth.FakeAuthService;
import com.example.myapplication.auth.validation.CredentialsValidator;
import com.example.myapplication.auth.validation.EmailPasswordValidator;
import com.example.myapplication.ui.login.LoginContract;
import com.example.myapplication.ui.login.LoginPresenter;

public final class AppContainer {
    private final AuthService authService = new FakeAuthService(new Handler(Looper.getMainLooper()));
    private final CredentialsValidator credentialsValidator = new EmailPasswordValidator();
    @NonNull
    public LoginContract.Presenter newLoginPresenter() {
        return new LoginPresenter(authService, credentialsValidator);
    }
}
