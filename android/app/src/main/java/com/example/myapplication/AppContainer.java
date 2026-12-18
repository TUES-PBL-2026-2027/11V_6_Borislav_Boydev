package com.example.myapplication;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.example.myapplication.auth.FakeAuthService;
import com.example.myapplication.auth.InMemorySession;
import com.example.myapplication.auth.validation.EmailPasswordValidator;
import com.example.myapplication.core.Clock;
import com.example.myapplication.core.MainThreadDispatcher;
import com.example.myapplication.core.ResultDispatcher;
import com.example.myapplication.core.SystemClock;
import com.example.myapplication.ui.login.LoginContract;
import com.example.myapplication.ui.login.LoginPresenter;

/**
 * The composition root: the one place that picks concrete classes. Everything else receives
 * interfaces through its constructor (Dependency Inversion).
 *
 * <p>New features plug in here: build the implementation of a {@code data} interface
 * (e.g. {@code DeviceSource}, {@code ScheduleSource}) once, then add a {@code newXPresenter()}
 * factory for the screen. Moving to AWS means replacing the fakes built here with Cognito and
 * REST implementations; no screen changes.
 */
public final class AppContainer {

    /** Long enough to see the loading states, short enough not to annoy. */
    private static final long FAKE_LATENCY_MS = 600L;

    /** Account that exists on every start, until real sign-in replaces the fake. */
    private static final String DEMO_EMAIL = "demo@sipy.bg";
    private static final String DEMO_PASSWORD = "sipy1234";

    private final Clock clock = new SystemClock();
    private final InMemorySession session = new InMemorySession();
    private final FakeAuthService authService;

    public AppContainer(@NonNull Context context) {
        ResultDispatcher dispatcher = new MainThreadDispatcher(new Handler(Looper.getMainLooper()), FAKE_LATENCY_MS);
        authService = new FakeAuthService(session, dispatcher);
        authService.addAccount(DEMO_EMAIL, DEMO_PASSWORD);
    }

    @NonNull
    public static AppContainer from(@NonNull Context context) {
        return ((SipyApplication) context.getApplicationContext()).container();
    }

    @NonNull
    public Clock clock() {
        return clock;
    }

    @NonNull
    public LoginContract.Presenter newLoginPresenter() {
        return new LoginPresenter(authService, new EmailPasswordValidator());
    }
}
