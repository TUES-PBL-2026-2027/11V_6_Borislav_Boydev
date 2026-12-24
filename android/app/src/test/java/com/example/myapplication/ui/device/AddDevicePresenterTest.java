package tues.sipy.app.ui.device;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.auth.InMemorySession;
import tues.sipy.app.data.DataError;
import tues.sipy.app.data.DeviceSelector;
import tues.sipy.app.data.fake.DemoData;
import tues.sipy.app.data.fake.FakeSipyCloud;
import tues.sipy.app.domain.validation.InputError;
import tues.sipy.app.testing.FixedClock;
import tues.sipy.app.testing.InMemorySelectedDevice;
import tues.sipy.app.testing.QueuedDispatcher;

import org.junit.Before;
import org.junit.Test;

public class AddDevicePresenterTest {

    private final InMemorySession session = new InMemorySession();
    private final FixedClock clock = new FixedClock(0);
    private final FakeSipyCloud cloud = new FakeSipyCloud(session, clock, QueuedDispatcher.immediate());
    private final InMemorySelectedDevice selected = new InMemorySelectedDevice();
    private final AddDevicePresenter presenter =
            new AddDevicePresenter(cloud, new DeviceSelector(cloud, selected));
    private final FakeView view = new FakeView();

    @Before
    public void setUp() {
        DemoData.fill(cloud, "demo@sipy.bg", clock);
        session.start("ana@sipy.bg");
        presenter.attach(view);
    }

    @Test
    public void validCode_addsAndSelectsTheDevice() {
        presenter.onAddClicked("sipy 9b1c 2d4e", "Балкон");
        assertTrue(view.closed);
        assertEquals("SIPY-9B1C", selected.selectedDeviceId());
    }

    @Test
    public void badInput_isFlaggedPerField() {
        presenter.onAddClicked("hello", "");
        assertEquals(InputError.INVALID_FORMAT, view.codeError);
        assertEquals(InputError.REQUIRED, view.nameError);
        presenter.onAddClicked("", "Балкон");
        assertEquals(InputError.REQUIRED, view.codeError);
        assertNull(view.nameError);
    }

    @Test
    public void rejectedCode_isShownOnTheCodeField() {
        presenter.onAddClicked("SIPY-4F2A-7K3M", "Чуждо");
        assertEquals(DataError.DEVICE_ALREADY_CLAIMED, view.rejected);
        assertFalse(view.closed);
        assertFalse(view.loading);
    }

    private static final class FakeView implements AddDeviceView {
        InputError codeError;
        InputError nameError;
        DataError rejected;
        boolean loading;
        boolean closed;

        @Override public void showFieldErrors(@Nullable InputError code, @Nullable InputError name) {
            codeError = code;
            nameError = name;
        }
        @Override public void showCodeRejected(@NonNull DataError error) { rejected = error; }
        @Override public void setLoading(boolean value) { loading = value; }
        @Override public void showMessage(@NonNull DataError error) { }
        @Override public void close() { closed = true; }
    }
}
