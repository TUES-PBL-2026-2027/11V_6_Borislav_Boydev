package tues.sipy.app;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.auth.CurrentUser;
import tues.sipy.app.auth.FakeAuthService;
import tues.sipy.app.auth.InMemorySession;
import tues.sipy.app.auth.validation.EmailPasswordValidator;
import tues.sipy.app.core.Clock;
import tues.sipy.app.core.MainThreadDispatcher;
import tues.sipy.app.core.ResultDispatcher;
import tues.sipy.app.core.SystemClock;
import tues.sipy.app.data.ClimateSource;
import tues.sipy.app.data.DeviceSelector;
import tues.sipy.app.data.PreferencesSelectedDeviceStore;
import tues.sipy.app.data.fake.DemoData;
import tues.sipy.app.data.fake.FakeClimateSource;
import tues.sipy.app.data.fake.FakeSipyCloud;
import tues.sipy.app.ui.climate.ClimatePresenter;
import tues.sipy.app.ui.device.AddDevicePresenter;
import tues.sipy.app.ui.home.HomePresenter;
import tues.sipy.app.ui.login.LoginContract;
import tues.sipy.app.ui.login.LoginPresenter;
import tues.sipy.app.ui.plan.PlanPresenter;
import tues.sipy.app.ui.schedule.ScheduleEditPresenter;
import tues.sipy.app.ui.settings.SettingsPresenter;

public final class AppContainer {

    private static final long FAKE_LATENCY_MS = 600L;

    private static final String DEMO_EMAIL = "demo@sipy.bg";
    private static final String DEMO_PASSWORD = "sipy1234";

    private final Clock clock = new SystemClock();
    private final InMemorySession session = new InMemorySession();
    private final FakeAuthService authService;
    private final FakeSipyCloud cloud;
    private final ClimateSource climate;
    private final DeviceSelector deviceSelector;

    public AppContainer(@NonNull Context context) {
        ResultDispatcher dispatcher = new MainThreadDispatcher(new Handler(Looper.getMainLooper()), FAKE_LATENCY_MS);
        authService = new FakeAuthService(session, dispatcher);
        authService.addAccount(DEMO_EMAIL, DEMO_PASSWORD);
        cloud = new FakeSipyCloud(session, clock, dispatcher);
        DemoData.fill(cloud, DEMO_EMAIL, clock);
        climate = new FakeClimateSource(clock, dispatcher);
        deviceSelector = new DeviceSelector(cloud, new PreferencesSelectedDeviceStore(context));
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
        return new HomePresenter(deviceSelector, cloud, cloud, climate, clock);
    }

    @NonNull
    public PlanPresenter newPlanPresenter() {
        return new PlanPresenter(deviceSelector, cloud, cloud, clock);
    }

    @NonNull
    public ClimatePresenter newClimatePresenter() {
        return new ClimatePresenter(deviceSelector, climate);
    }

    @NonNull
    public AddDevicePresenter newAddDevicePresenter() {
        return new AddDevicePresenter(cloud, deviceSelector);
    }

    @NonNull
    public ScheduleEditPresenter newScheduleEditPresenter(@NonNull String deviceId, @Nullable String scheduleId) {
        return new ScheduleEditPresenter(cloud, cloud, clock, deviceId, scheduleId);
    }

    @NonNull
    public SettingsPresenter newSettingsPresenter() {
        return new SettingsPresenter(session, deviceSelector, cloud);
    }
}
