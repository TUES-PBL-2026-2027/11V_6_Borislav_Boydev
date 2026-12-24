package tues.sipy.app.ui.schedule;

import static tues.sipy.app.testing.TestTime.at;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.auth.InMemorySession;
import tues.sipy.app.data.DataError;
import tues.sipy.app.data.fake.DemoData;
import tues.sipy.app.data.fake.FakeSipyCloud;
import tues.sipy.app.domain.schedule.RepeatInterval;
import tues.sipy.app.domain.schedule.Schedule;
import tues.sipy.app.domain.validation.InputError;
import tues.sipy.app.testing.FixedClock;
import tues.sipy.app.testing.QueuedDispatcher;
import tues.sipy.app.testing.Result;

import org.junit.Before;
import org.junit.Test;

import java.util.List;

public class ScheduleEditPresenterTest {

    private static final String DEVICE = "SIPY-4F2A";

    private final InMemorySession session = new InMemorySession();
    private final FixedClock clock = new FixedClock(at(2026, 6, 10, 6, 0));
    private final FakeSipyCloud cloud = new FakeSipyCloud(session, clock, QueuedDispatcher.immediate());
    private final FakeView view = new FakeView();

    @Before
    public void setUp() {
        session.start("ana@sipy.bg");
        DemoData.fill(cloud, "ana@sipy.bg", clock);
    }

    private List<Schedule> stored() {
        Result<List<Schedule>> all = new Result<>();
        cloud.getSchedules(DEVICE, all);
        return all.value;
    }

    private ScheduleEditPresenter open(@Nullable String scheduleId) {
        ScheduleEditPresenter presenter = new ScheduleEditPresenter(cloud, cloud, clock, DEVICE, scheduleId);
        presenter.attach(view);
        return presenter;
    }

    @Test
    public void newSchedule_isSaved() {
        ScheduleEditPresenter presenter = open(null);
        presenter.onStartChosen(20 * 60);
        presenter.onLongerInterval();
        presenter.onShorterDuration();
        presenter.onSaveClicked(" Рози ");
        assertTrue(view.closed);
        Schedule saved = stored().get(2);
        assertEquals("Рози", saved.name());
        assertEquals(20 * 60, saved.startMinute());
        assertEquals(RepeatInterval.EVERY_2_DAYS, saved.interval());
        assertEquals(5, saved.durationMinutes());
        assertTrue(saved.enabled());
    }

    @Test
    public void blankName_isRejected() {
        open(null).onSaveClicked("  ");
        assertEquals(InputError.REQUIRED, view.nameError);
        assertFalse(view.closed);
        assertEquals(2, stored().size());
    }

    @Test
    public void renaming_keepsACancelledRun_butNewTimesClearIt() {
        String id = stored().get(0).requireId();
        long run = at(2026, 6, 10, 7, 0);
        cloud.setSkippedOccurrence(id, run, new Result<>());

        open(id).onSaveClicked("Ново име");
        assertEquals(run, stored().get(0).skippedOccurrence());

        ScheduleEditPresenter presenter = open(id);
        assertEquals("Ново име", view.name);
        presenter.onStartChosen(8 * 60);
        presenter.onSaveClicked("Ново име");
        assertEquals(Schedule.NOT_SKIPPED, stored().get(0).skippedOccurrence());
    }

    @Test
    public void delete_removesIt() {
        open(stored().get(0).requireId()).onDeleteConfirmed();
        assertTrue(view.closed);
        assertEquals(1, stored().size());
    }

    @Test
    public void missingSchedule_closesWithAnError() {
        open("gone");
        assertEquals(DataError.NOT_FOUND, view.closeError);
    }

    private static final class FakeView implements ScheduleEditView {
        String name;
        InputError nameError;
        boolean closed;
        DataError closeError;

        @Override public void setFormLoading(boolean loading) { }
        @Override public void showName(@NonNull String shown) { name = shown; }
        @Override public void showTiming(int start, @NonNull RepeatInterval interval, int duration) { }
        @Override public void showNameError(@Nullable InputError error) { nameError = error; }
        @Override public void setSaving(boolean saving) { }
        @Override public void showMessage(@NonNull DataError error) { }
        @Override public void close() { closed = true; }
        @Override public void closeWithError(@NonNull DataError error) { closeError = error; }
    }
}
