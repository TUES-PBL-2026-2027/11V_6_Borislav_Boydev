package tues.sipy.app.ui.plan;

import static tues.sipy.app.testing.TestTime.at;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;

import tues.sipy.app.data.DataError;
import tues.sipy.app.data.DeviceSelection;
import tues.sipy.app.data.DeviceSelector;
import tues.sipy.app.domain.device.Device;
import tues.sipy.app.domain.schedule.RepeatInterval;
import tues.sipy.app.domain.schedule.Schedule;
import tues.sipy.app.domain.schedule.ScheduleTimes;
import tues.sipy.app.domain.schedule.UpcomingRun;
import tues.sipy.app.testing.FakeSipyCloud;
import tues.sipy.app.testing.FixedClock;
import tues.sipy.app.testing.InMemorySelectedDevice;
import tues.sipy.app.testing.QueuedDispatcher;
import tues.sipy.app.testing.TestTime;

import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class PlanPresenterTest {

    private static final String GARDEN = "device-1";

    private final FixedClock clock = new FixedClock(at(2026, 6, 10, 6, 0));
    private final QueuedDispatcher dispatcher = QueuedDispatcher.queued();
    private final FakeSipyCloud cloud = new FakeSipyCloud(dispatcher);
    private final RecordingView view = new RecordingView();
    private Schedule morning;
    private PlanPresenter presenter;

    @Before
    public void setUp() {
        cloud.addDevice(new Device(GARDEN, "SIPY-47AC", "Градина", clock.nowMillis(), null));
        long today = new ScheduleTimes(TestTime.SOFIA).epochDay(clock.nowMillis());
        morning = cloud.addSchedule(new Schedule(null, GARDEN, "Сутрин", 7 * 60, RepeatInterval.DAILY, 5, true, today));
        cloud.addSchedule(new Schedule(null, GARDEN, "Домати", 19 * 60 + 30, RepeatInterval.EVERY_2_DAYS, 10,
                true, today));
        presenter = new PlanPresenter(new DeviceSelector(cloud, new InMemorySelectedDevice()), cloud, cloud, clock);
        presenter.attach(view);
        load();
    }

    private void load() {
        presenter.refresh();
        dispatcher.releaseAll();
    }

    private PlanItem item(String name) {
        for (PlanItem item : view.items) {
            if (item.schedule().name().equals(name)) {
                return item;
            }
        }
        throw new AssertionError("No plan item " + name);
    }

    private UpcomingRun firstRunOfMorning() {
        return item("Сутрин").skippableRuns().get(0);
    }

    @Test
    public void dailySchedule_offersItsNextRunsForSkipping() {
        List<UpcomingRun> runs = item("Сутрин").skippableRuns();
        assertEquals(PlanPresenter.UPCOMING_RUNS_SHOWN, runs.size());
        assertEquals(Arrays.asList(at(2026, 6, 10, 7, 0), at(2026, 6, 11, 7, 0), at(2026, 6, 12, 7, 0)),
                Arrays.asList(runs.get(0).startsAt(), runs.get(1).startsAt(), runs.get(2).startsAt()));
    }

    @Test
    public void multiDaySchedule_offersNoSingleRunSkip() {
        assertTrue(item("Домати").skippableRuns().isEmpty());
        assertEquals(at(2026, 6, 10, 19, 30), item("Домати").next().startsAt());
    }

    @Test
    public void skip_sendsTheRun_andShowsItAsSkipped() {
        presenter.onSkipRunClicked(firstRunOfMorning());
        assertTrue(view.changing);
        dispatcher.releaseAll();

        assertEquals(Collections.singletonList("skip " + morning.requireId() + " " + at(2026, 6, 10, 7, 0)),
                cloud.runSkipRequests());
        assertFalse(view.changing);
        UpcomingRun first = firstRunOfMorning();
        assertTrue(first.schedule().isSkipped(first.startsAt()));
    }

    @Test
    public void undo_removesTheSkip() {
        presenter.onSkipRunClicked(firstRunOfMorning());
        dispatcher.releaseAll();
        presenter.onUndoSkipClicked(firstRunOfMorning());
        dispatcher.releaseAll();

        assertEquals("undo " + morning.requireId() + " " + at(2026, 6, 10, 7, 0), cloud.runSkipRequests().get(1));
        UpcomingRun first = firstRunOfMorning();
        assertFalse(first.schedule().isSkipped(first.startsAt()));
    }

    @Test
    public void whileChanging_otherSkipsAreIgnored() {
        presenter.onSkipRunClicked(firstRunOfMorning());
        presenter.onSkipRunClicked(item("Сутрин").skippableRuns().get(1));
        dispatcher.releaseAll();
        assertEquals(1, cloud.runSkipRequests().size());
    }

    @Test
    public void undoOfARunThatIsNotSkipped_sendsNothing() {
        presenter.onUndoSkipClicked(firstRunOfMorning());
        assertTrue(cloud.runSkipRequests().isEmpty());
    }

    @Test
    public void failedSkip_showsTheMessage_andKeepsTheRun() {
        DataError rejected = DataError.withMessage(DataError.Kind.REJECTED, "run is in the past");
        cloud.failNext(rejected);
        presenter.onSkipRunClicked(firstRunOfMorning());
        dispatcher.releaseAll();

        assertEquals(rejected, view.message);
        assertFalse(view.changing);
        UpcomingRun first = firstRunOfMorning();
        assertFalse(first.schedule().isSkipped(first.startsAt()));
    }

    private static final class RecordingView implements PlanView {
        List<PlanItem> items = Collections.emptyList();
        boolean changing;
        DataError message;

        @Override public void showLoading() { }
        @Override public void showNoDevices() { }
        @Override public void showLoadError(@NonNull DataError error) { }
        @Override public void showSelection(@NonNull DeviceSelection selection) { }
        @Override public void showMessage(@NonNull DataError error) { message = error; }
        @Override public void showPlan(@NonNull String deviceId, @NonNull List<PlanItem> shown, boolean isChanging) {
            items = shown;
            changing = isChanging;
        }
    }
}
