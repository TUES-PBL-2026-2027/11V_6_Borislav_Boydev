package tues.sipy.app.ui.device;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.data.DataError;
import tues.sipy.app.data.DeviceSelector;
import tues.sipy.app.domain.device.Device;
import tues.sipy.app.domain.validation.InputError;
import tues.sipy.app.testing.FakeSipyCloud;
import tues.sipy.app.testing.InMemorySelectedDevice;
import tues.sipy.app.testing.QueuedDispatcher;

import org.junit.Before;
import org.junit.Test;

import java.util.Collections;

public class AddDevicePresenterTest {

    private static final String CODE = "SIPY-47AC-C3PO";
    private static final Device GARDEN = new Device("SIPY-47AC", "SIPY-47AC", "Градина", Device.NEVER_SEEN, null);

    private final QueuedDispatcher dispatcher = QueuedDispatcher.queued();
    private final FakeSipyCloud cloud = new FakeSipyCloud(dispatcher);
    private final InMemorySelectedDevice selected = new InMemorySelectedDevice();
    private final RecordingView view = new RecordingView();
    private AddDevicePresenter presenter;

    @Before
    public void setUp() {
        cloud.makeClaimable(CODE, GARDEN);
        presenter = new AddDevicePresenter(new DeviceSelector(cloud, selected));
        presenter.attach(view);
    }

    @Test
    public void emptyCode_isRequired_andNothingIsSent() {
        presenter.onSubmitClicked("   ");
        assertEquals(InputError.REQUIRED, view.codeError);
        assertEquals(Collections.emptyList(), cloud.claimRequests());
    }

    @Test
    public void wrongFormat_isRejectedBeforeCalling() {
        presenter.onSubmitClicked("SIPY-47AC");
        assertEquals(InputError.INVALID_FORMAT, view.codeError);
        presenter.onSubmitClicked("SIPY-47AC-C3PO-1");
        assertEquals(InputError.INVALID_FORMAT, view.codeError);
        assertEquals(Collections.emptyList(), cloud.claimRequests());
    }

    @Test
    public void code_isTrimmedAndUppercased() {
        presenter.onSubmitClicked("  SIPY-47AC-C3PO ");
        assertNull(view.codeError);
        assertEquals(Collections.singletonList(CODE), cloud.claimRequests());
    }

    @Test
    public void success_selectsTheNewDevice_andCloses() {
        presenter.onSubmitClicked(CODE);
        assertTrue(view.loading);
        dispatcher.releaseAll();

        assertEquals(GARDEN.id(), selected.selectedDeviceId());
        assertTrue(view.finished);
    }

    @Test
    public void whileClaiming_furtherClicksAreIgnored() {
        presenter.onSubmitClicked(CODE);
        presenter.onSubmitClicked(CODE);
        assertEquals(1, cloud.claimRequests().size());
    }

    @Test
    public void badCode_showsTheServerMessage() {
        assertShowsServerError(DataError.withMessage(DataError.Kind.REJECTED, "invalid code format"));
    }

    @Test
    public void unknownDevice_showsTheServerMessage() {
        assertShowsServerError(DataError.withMessage(DataError.Kind.NOT_FOUND, "unknown device or wrong code"));
    }

    @Test
    public void alreadyClaimed_showsTheServerMessage() {
        assertShowsServerError(DataError.withMessage(DataError.Kind.REJECTED, "device already claimed"));
    }

    @Test
    public void failureSurvivesReattaching() {
        cloud.failNext(DataError.NETWORK);
        presenter.onSubmitClicked(CODE);
        presenter.detach();
        dispatcher.releaseAll();

        RecordingView recreated = new RecordingView();
        presenter.attach(recreated);
        assertEquals(DataError.NETWORK, recreated.claimError);
        assertFalse(recreated.loading);
    }

    @Test
    public void successWhileDetached_closesOnReattach() {
        presenter.onSubmitClicked(CODE);
        presenter.detach();
        dispatcher.releaseAll();

        RecordingView recreated = new RecordingView();
        presenter.attach(recreated);
        assertTrue(recreated.finished);
    }

    private void assertShowsServerError(DataError error) {
        cloud.failNext(error);
        presenter.onSubmitClicked(CODE);
        dispatcher.releaseAll();

        assertEquals(error, view.claimError);
        assertFalse(view.loading);
        assertFalse(view.finished);
        assertNull(selected.selectedDeviceId());
    }

    private static final class RecordingView implements AddDeviceView {
        @Nullable InputError codeError;
        @Nullable DataError claimError;
        boolean loading;
        boolean finished;

        @Override
        public void showCodeError(@Nullable InputError error) {
            codeError = error;
        }

        @Override
        public void showClaimError(@NonNull DataError error) {
            claimError = error;
        }

        @Override
        public void setLoading(boolean isLoading) {
            loading = isLoading;
        }

        @Override
        public void finishAdded() {
            finished = true;
        }
    }
}
