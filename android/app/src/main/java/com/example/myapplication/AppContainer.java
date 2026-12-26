package tues.sipy.app;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.auth.CognitoAuthService;
import tues.sipy.app.auth.CurrentUser;
import tues.sipy.app.auth.PreferencesTokenStore;
import tues.sipy.app.auth.TokenSession;
import tues.sipy.app.auth.TokenStore;
import tues.sipy.app.auth.validation.EmailPasswordValidator;
import tues.sipy.app.core.Clock;
import tues.sipy.app.core.MainThreadDispatcher;
import tues.sipy.app.core.ResultDispatcher;
import tues.sipy.app.core.SystemClock;
import tues.sipy.app.data.DeviceSelector;
import tues.sipy.app.data.PreferencesSelectedDeviceStore;
import tues.sipy.app.data.remote.AuthInterceptor;
import tues.sipy.app.data.remote.RemoteClimateSource;
import tues.sipy.app.data.remote.RemoteDeviceSource;
import tues.sipy.app.data.remote.RemoteScheduleRepository;
import tues.sipy.app.data.remote.SipyApi;
import tues.sipy.app.ui.climate.ClimatePresenter;
import tues.sipy.app.ui.home.HomePresenter;
import tues.sipy.app.ui.login.LoginActivity;
import tues.sipy.app.ui.login.LoginContract;
import tues.sipy.app.ui.login.LoginPresenter;
import tues.sipy.app.ui.plan.PlanPresenter;
import tues.sipy.app.ui.schedule.ScheduleEditPresenter;
import tues.sipy.app.ui.settings.SettingsPresenter;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import okhttp3.OkHttpClient;

public final class AppContainer {

    private static final long TIMEOUT_SECONDS = 20L;

    private final Context context;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final AtomicBoolean returningToLogin = new AtomicBoolean();
    private final Clock clock = new SystemClock();
    private final TokenSession session;
    private final CognitoAuthService authService;
    private final RemoteScheduleRepository schedules;
    private final RemoteClimateSource climate;
    private final DeviceSelector deviceSelector;

    public AppContainer(@NonNull Context context) {
        this.context = context.getApplicationContext();
        ResultDispatcher dispatcher = new MainThreadDispatcher(mainHandler);
        TokenStore tokens = new PreferencesTokenStore(this.context);
        session = new TokenSession(tokens);
        OkHttpClient plainHttp = new OkHttpClient.Builder()
                .callTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .build();
        authService = new CognitoAuthService(plainHttp, BuildConfig.COGNITO_URL, BuildConfig.COGNITO_CLIENT_ID,
                tokens, dispatcher);
        OkHttpClient apiHttp = plainHttp.newBuilder()
                .addInterceptor(new AuthInterceptor(tokens, this::returnToLogin))
                .build();
        SipyApi api = new SipyApi(apiHttp, BuildConfig.API_URL, dispatcher);
        schedules = new RemoteScheduleRepository(api, clock);
        climate = new RemoteClimateSource(api);
        deviceSelector = new DeviceSelector(new RemoteDeviceSource(api), new PreferencesSelectedDeviceStore(this.context));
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
    public CurrentUser currentUser() {
        return session;
    }

    @NonNull
    public LoginContract.Presenter newLoginPresenter() {
        return new LoginPresenter(authService, new EmailPasswordValidator());
    }

    @NonNull
    public HomePresenter newHomePresenter() {
        return new HomePresenter(deviceSelector, schedules, schedules, climate, clock);
    }

    @NonNull
    public PlanPresenter newPlanPresenter() {
        return new PlanPresenter(deviceSelector, schedules, schedules, clock);
    }

    @NonNull
    public ClimatePresenter newClimatePresenter() {
        return new ClimatePresenter(deviceSelector, climate);
    }

    @NonNull
    public ScheduleEditPresenter newScheduleEditPresenter(@NonNull String deviceId, @Nullable String scheduleId) {
        return new ScheduleEditPresenter(schedules, schedules, clock, deviceId, scheduleId);
    }

    @NonNull
    public SettingsPresenter newSettingsPresenter() {
        return new SettingsPresenter(session, deviceSelector);
    }

    private void returnToLogin() {
        if (!returningToLogin.compareAndSet(false, true)) {
            return;
        }
        mainHandler.post(() -> {
            returningToLogin.set(false);
            context.startActivity(LoginActivity.fresh(context));
        });
    }
}
