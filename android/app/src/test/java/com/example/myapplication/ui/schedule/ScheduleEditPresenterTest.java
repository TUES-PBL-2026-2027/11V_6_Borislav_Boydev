package tues.sipy.app.ui.schedule;

import static tues.sipy.app.testing.TestTime.at;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.data.DataError;
import tues.sipy.app.domain.schedule.RepeatInterval;
import tues.sipy.app.domain.schedule.Schedule;
import tues.sipy.app.domain.validation.InputError;
import tues.sipy.app.testing.FakeSipyCloud;
import tues.sipy.app.testing.FixedClock;
import tues.sipy.app.testing.QueuedDispatcher;
import tues.sipy.app.testing.Result;

import org.junit.Before;
import org.junit.Test;

import java.util.List;

public class ScheduleEditPresenterTest {

    private static final String DEVICE = "device-1";

    private final FixedClock clock = new FixedClock(at(2026, 6, 10, 6, 0));
    private final FakeSipyCloud cloud = new FakeSipyCloud(QueuedDispatcher.immediate());
    private final FakeView view = new FakeView();

    @Before
    public void setUp() {
        cloud.addSchedule(new Schedule(null, DEVICE, "Сутрин", 7 * 60, RepeatInterval.DAILY, 15, true, 0));
        cloud.addSchedule(new Schedule(null, DEVICE, "Домати", 19 * 60 + 30, RepeatInterval.EVERY_2_DAYS, 10,
                true, 0));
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
    public void existingSchedule_isLoaded_andUpdated() {
        String id = stored().get(0).requireId();
        ScheduleEditPresenter presenter = open(id);
        assertEquals("Сутрин", view.name);
        presenter.onStartChosen(8 * 60);
        presenter.onSaveClicked("Ново име");
        assertTrue(view.closed);
        assertEquals("Ново име", stored().get(0).name());
        assertEquals(8 * 60, stored().get(0).startMinute());
    }

    @Test
    public void rejectedSave_showsTheServerMessage_andStaysOpen() {
        DataError rejected = DataError.withMessage(DataError.Kind.REJECTED, "duration_min must be 1-60");
        cloud.failNext(rejected);
        open(null).onSaveClicked("Рози");
        assertEquals(rejected, view.message);
        assertFalse(view.closed);
        assertFalse(view.saving);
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
        boolean saving;
        DataError message;
        DataError closeError;

        @Override public void setFormLoading(boolean loading) { }
        @Override public void showName(@NonNull String shown) { name = shown; }
        @Override public void showTiming(int start, @NonNull RepeatInterval interval, int duration) { }
        @Override public void showNameError(@Nullable InputError error) { nameError = error; }
        @Override public void setSaving(boolean value) { saving = value; }
        @Override public void showMessage(@NonNull DataError error) { message = error; }
        @Override public void close() { closed = true; }
        @Override public void closeWithError(@NonNull DataError error) { closeError = error; }
    }
}
