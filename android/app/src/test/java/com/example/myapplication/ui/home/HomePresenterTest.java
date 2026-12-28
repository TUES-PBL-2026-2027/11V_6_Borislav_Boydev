package tues.sipy.app.ui.home;

import static tues.sipy.app.testing.TestTime.at;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;

import tues.sipy.app.data.DataError;
import tues.sipy.app.data.DeviceSelection;
import tues.sipy.app.data.DeviceSelector;
import tues.sipy.app.domain.climate.ClimateReading;
import tues.sipy.app.domain.device.Device;
import tues.sipy.app.domain.schedule.RepeatInterval;
import tues.sipy.app.domain.schedule.Schedule;
import tues.sipy.app.domain.schedule.ScheduleTimes;
import tues.sipy.app.testing.FakeClimateSource;
import tues.sipy.app.testing.FakeSipyCloud;
import tues.sipy.app.testing.FixedClock;
import tues.sipy.app.testing.InMemorySelectedDevice;
import tues.sipy.app.testing.QueuedDispatcher;
import tues.sipy.app.testing.Result;
import tues.sipy.app.testing.TestTime;

import org.junit.Before;
import org.junit.Test;

import java.util.Collections;

public class HomePresenterTest {

    private static final String GARDEN = "device-1";

    private final FixedClock clock = new FixedClock(at(2026, 6, 10, 6, 0));
    private final QueuedDispatcher dispatcher = QueuedDispatcher.queued();
    private final FakeSipyCloud cloud = new FakeSipyCloud(dispatcher);
    private final FakeClimateSource climate = new FakeClimateSource(dispatcher);
    private final FakeView view = new FakeView();
    private HomePresenter presenter;

    @Before
    public void setUp() {
        ClimateReading latest = new ClimateReading(clock.nowMillis(), 4.2, 61);
        cloud.addDevice(new Device(GARDEN, "SIPY-47AC", "Градина", clock.nowMillis(), latest));
        long today = new ScheduleTimes(TestTime.SOFIA).epochDay(clock.nowMillis());
        cloud.addSchedule(new Schedule(null, GARDEN, "Сутрин", 7 * 60, RepeatInterval.DAILY, 15, true, today));
        cloud.addSchedule(new Schedule(null, GARDEN, "Домати", 19 * 60 + 30, RepeatInterval.EVERY_2_DAYS, 10,
                true, today));
        presenter = newPresenter(cloud);
        presenter.attach(view);
    }

    private HomePresenter newPresenter(FakeSipyCloud source) {
        DeviceSelector selector = new DeviceSelector(source, new InMemorySelectedDevice());
        return new HomePresenter(selector, source, source, climate, clock);
    }

    private void load() {
        presenter.refresh();
        dispatcher.releaseAll();
    }

    @Test
    public void showsLoading_thenTheNextWatering() {
        assertEquals("loading", view.state);
        load();
        assertEquals("content", view.state);
        assertEquals(at(2026, 6, 10, 7, 0), view.home.next().startsAt());
        assertTrue(view.home.online());
        assertFalse(view.home.watering());
    }

    @Test
    public void withoutReadingsInTheLastDay_showsTheDevicesLatestReading() {
        load();
        assertEquals(4.2, view.home.latest().temperature(), 0.001);
    }

    @Test
    public void duringARun_saysWhenItEnds() {
        clock.set(at(2026, 6, 10, 7, 5));
        load();
        assertEquals(at(2026, 6, 10, 7, 15), view.home.wateringUntil());
        assertEquals(at(2026, 6, 10, 19, 30), view.home.next().startsAt());
    }

    @Test
    public void skip_storesASkipForTheNextRun_thatThePlanAlsoShows() {
        load();
        String scheduleId = view.home.next().schedule().requireId();
        long run = view.home.next().startsAt();
        presenter.onSkipClicked(view.home.next());
        assertTrue(view.home.changing());
        dispatcher.releaseAll();

        assertEquals(Collections.singletonList("skip " + scheduleId + " " + run), cloud.runSkipRequests());
        assertTrue(cloud.skipRequests().isEmpty());
        assertFalse(view.home.changing());
        assertTrue(view.home.nextSkipped());
        assertTrue(view.home.skipUndoable());
        assertTrue(view.home.next().schedule().isSkipped(run));
    }

    @Test
    public void skippedNextRun_canBeUndoneFromHome() {
        load();
        presenter.onSkipClicked(view.home.next());
        dispatcher.releaseAll();
        String scheduleId = view.home.next().schedule().requireId();
        long run = view.home.next().startsAt();

        presenter.onSkipClicked(view.home.next());
        dispatcher.releaseAll();

        assertEquals("undo " + scheduleId + " " + run, cloud.runSkipRequests().get(1));
        assertFalse(view.home.nextSkipped());
    }

    @Test
    public void nextRunSkippedInThePlan_showsAsSkippedOnHome() {
        load();
        cloud.skipRun(view.home.next().schedule(), view.home.next().startsAt(), new Result<>());
        load();

        assertTrue(view.home.nextSkipped());
        assertTrue(view.home.skipUndoable());
    }

    @Test
    public void scheduleThatCannotSkipOneRun_fallsBackToSkipNext_withoutUndo() {
        clock.set(at(2026, 6, 10, 8, 0));
        load();
        assertEquals(RepeatInterval.EVERY_2_DAYS, view.home.next().schedule().interval());

        presenter.onSkipClicked(view.home.next());
        dispatcher.releaseAll();
        assertEquals(Collections.singletonList(GARDEN), cloud.skipRequests());
        assertTrue(cloud.runSkipRequests().isEmpty());
        assertTrue(view.home.nextSkipped());
        assertFalse(view.home.skipUndoable());

        presenter.onSkipClicked(view.home.next());
        dispatcher.releaseAll();
        assertEquals(1, cloud.skipRequests().size());
    }

    @Test
    public void skipRejected_showsTheServerMessage_andKeepsTheRun() {
        load();
        DataError rejected = DataError.withMessage(DataError.Kind.REJECTED, "device has no schedules");
        cloud.failNext(rejected);
        presenter.onSkipClicked(view.home.next());
        dispatcher.releaseAll();
        assertEquals(rejected, view.message);
        assertFalse(view.home.nextSkipped());
        assertFalse(view.home.changing());
    }

    @Test
    public void loadStartedBeforeAChange_doesNotOverwriteIt() {
        load();
        presenter.refresh();
        presenter.onSkipClicked(view.home.next());
        dispatcher.releaseAll();
        assertTrue(view.home.nextSkipped());
    }

    @Test
    public void withoutDevices_showsTheEmptyState() {
        presenter = newPresenter(new FakeSipyCloud(dispatcher));
        presenter.attach(view);
        load();
        assertEquals("empty", view.state);
    }

    @Test
    public void loadError_isShown_andRetryWorks() {
        cloud.failNext(DataError.NETWORK);
        load();
        assertEquals("error", view.state);
        assertEquals(DataError.NETWORK, view.loadError);
        load();
        assertEquals("content", view.state);
    }

    @Test
    public void choosingAnotherDevice_replacesTheContent() {
        cloud.addDevice(new Device("device-2", "SIPY-9B1C", "Балкон", clock.nowMillis(), null));
        load();
        assertEquals("Градина", view.selection.selected().name());
        presenter.onDeviceChosen("device-2");
        assertEquals("loading", view.state);
        dispatcher.releaseAll();
        assertEquals("Балкон", view.selection.selected().name());
        assertNull(view.home.next());
    }

    @Test
    public void resultAfterDetach_doesNotTouchView_butIsKept() {
        presenter.refresh();
        presenter.detach();
        dispatcher.releaseAll();
        assertEquals("loading", view.state);
        presenter.attach(view);
        assertEquals("content", view.state);
    }

    private static final class FakeView implements HomeView {
        String state;
        HomeState home;
        DeviceSelection selection;
        DataError loadError;
        DataError message;

        @Override public void showLoading() { state = "loading"; }
        @Override public void showNoDevices() { state = "empty"; }
        @Override public void showLoadError(@NonNull DataError error) {
            state = "error";
            loadError = error;
        }
        @Override public void showSelection(@NonNull DeviceSelection shown) { selection = shown; }
        @Override public void showMessage(@NonNull DataError error) { message = error; }
        @Override public void showHome(@NonNull HomeState shown) {
            state = "content";
            home = shown;
        }
    }
}
