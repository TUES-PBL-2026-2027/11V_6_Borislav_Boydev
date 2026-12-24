package tues.sipy.app.ui.home;

import static tues.sipy.app.testing.TestTime.at;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;

import tues.sipy.app.auth.InMemorySession;
import tues.sipy.app.data.DataError;
import tues.sipy.app.data.DeviceSelection;
import tues.sipy.app.data.DeviceSelector;
import tues.sipy.app.data.fake.DemoData;
import tues.sipy.app.data.fake.FakeClimateSource;
import tues.sipy.app.data.fake.FakeSipyCloud;
import tues.sipy.app.domain.device.DeviceCode;
import tues.sipy.app.testing.FixedClock;
import tues.sipy.app.testing.InMemorySelectedDevice;
import tues.sipy.app.testing.QueuedDispatcher;
import tues.sipy.app.testing.Result;

import org.junit.Before;
import org.junit.Test;

public class HomePresenterTest {

    private static final String USER = "ana@sipy.bg";

    private final InMemorySession session = new InMemorySession();
    private final FixedClock clock = new FixedClock(at(2026, 6, 10, 6, 0));
    private final QueuedDispatcher dispatcher = QueuedDispatcher.queued();
    private final FakeSipyCloud cloud = new FakeSipyCloud(session, clock, dispatcher);
    private final DeviceSelector selector = new DeviceSelector(cloud, new InMemorySelectedDevice());
    private final HomePresenter presenter = new HomePresenter(selector, cloud, cloud,
            new FakeClimateSource(clock, dispatcher), clock);
    private final FakeView view = new FakeView();

    @Before
    public void setUp() {
        session.start(USER);
        DemoData.fill(cloud, USER, clock);
        presenter.attach(view);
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
    public void duringARun_saysWhenItEnds() {
        clock.set(at(2026, 6, 10, 7, 5));
        load();
        assertEquals(at(2026, 6, 10, 7, 15), view.home.wateringUntil());
        assertEquals(at(2026, 6, 10, 19, 30), view.home.next().startsAt());
    }

    @Test
    public void skip_cancelsTheRun_andAgainBringsItBack() {
        load();
        presenter.onSkipClicked(view.home.next());
        assertTrue(view.home.changing());
        dispatcher.releaseAll();
        assertFalse(view.home.changing());
        assertTrue(view.home.next().skipped());

        presenter.onSkipClicked(view.home.next());
        dispatcher.releaseAll();
        assertFalse(view.home.next().skipped());
    }

    @Test
    public void loadStartedBeforeAChange_doesNotOverwriteIt() {
        load();
        presenter.refresh();
        presenter.onSkipClicked(view.home.next());
        dispatcher.releaseAll();
        assertTrue(view.home.next().skipped());
    }

    @Test
    public void withoutDevices_offersToAddOne() {
        session.start("ivan@sipy.bg");
        load();
        assertEquals("empty", view.state);
    }

    @Test
    public void loadError_isShown_andRetryWorks() {
        session.end();
        load();
        assertEquals("error", view.state);
        session.start(USER);
        load();
        assertEquals("content", view.state);
    }

    @Test
    public void choosingAnotherDevice_replacesTheContent() {
        cloud.claimDevice(DeviceCode.parse("SIPY-9B1C-2D4E"), "Балкон", new Result<>());
        load();
        assertEquals("Градина", view.selection.selected().name());
        presenter.onDeviceChosen("SIPY-9B1C");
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

        @Override public void showLoading() { state = "loading"; }
        @Override public void showNoDevices() { state = "empty"; }
        @Override public void showLoadError(@NonNull DataError error) { state = "error"; }
        @Override public void showSelection(@NonNull DeviceSelection shown) { selection = shown; }
        @Override public void showMessage(@NonNull DataError error) { }
        @Override public void showHome(@NonNull HomeState shown) {
            state = "content";
            home = shown;
        }
    }
}
