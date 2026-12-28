package tues.sipy.app.ui.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.auth.TokenSession;
import tues.sipy.app.auth.TokenStore;
import tues.sipy.app.data.DataError;
import tues.sipy.app.data.DeviceSelector;
import tues.sipy.app.domain.device.Device;
import tues.sipy.app.testing.FakeSipyCloud;
import tues.sipy.app.testing.InMemorySelectedDevice;
import tues.sipy.app.testing.InMemoryTokenStore;
import tues.sipy.app.testing.QueuedDispatcher;

import org.junit.Before;
import org.junit.Test;

public class SettingsPresenterTest {

    private static final Device GARDEN = new Device("d1", "SIPY-47AC", "Градина", Device.NEVER_SEEN, null);
    private static final Device BALCONY = new Device("d2", "SIPY-12BD", "Балкон", Device.NEVER_SEEN, null);

    private final QueuedDispatcher dispatcher = QueuedDispatcher.queued();
    private final FakeSipyCloud cloud = new FakeSipyCloud(dispatcher);
    private final InMemorySelectedDevice selected = new InMemorySelectedDevice();
    private final RecordingView view = new RecordingView();
    private SettingsPresenter presenter;

    @Before
    public void setUp() {
        InMemoryTokenStore tokens = new InMemoryTokenStore();
        tokens.save("ana@sipy.bg", "id-1", "refresh-1", TokenStore.UNKNOWN_EXPIRY);
        cloud.addDevice(GARDEN);
        cloud.addDevice(BALCONY);
        selected.select(GARDEN.id());
        presenter = new SettingsPresenter(new TokenSession(tokens), new DeviceSelector(cloud, selected));
        presenter.attach(view);
        dispatcher.releaseAll();
    }

    @Test
    public void remove_asksForConfirmationFirst() {
        presenter.onRemoveClicked();
        assertEquals(GARDEN, view.confirming);
        assertTrue(cloud.hasDevice(GARDEN.id()));
    }

    @Test
    public void confirmedRemove_releasesTheDevice_andShowsTheNextOne() {
        presenter.onRemoveConfirmed();
        assertTrue(view.removing);
        dispatcher.releaseAll();

        assertFalse(cloud.hasDevice(GARDEN.id()));
        assertFalse(view.removing);
        assertEquals(GARDEN, view.removed);
        assertEquals(BALCONY, view.device);
    }

    @Test
    public void removingTheLastDevice_showsNoDevice() {
        presenter.onRemoveConfirmed();
        dispatcher.releaseAll();
        presenter.onRemoveConfirmed();
        dispatcher.releaseAll();

        assertNull(view.device);
        assertNull(selected.selectedDeviceId());
    }

    @Test
    public void failedRemove_keepsTheDevice_andShowsTheError() {
        cloud.failNext(DataError.NETWORK);
        presenter.onRemoveConfirmed();
        dispatcher.releaseAll();

        assertTrue(cloud.hasDevice(GARDEN.id()));
        assertEquals(GARDEN, view.device);
        assertEquals(DataError.NETWORK, view.message);
        assertFalse(view.removing);
    }

    private static final class RecordingView implements SettingsView {
        @Nullable Device device;
        @Nullable Device confirming;
        @Nullable Device removed;
        @Nullable DataError message;
        boolean removing;

        @Override
        public void showAccount(@NonNull String email) {
        }

        @Override
        public void showDevice(@Nullable Device shown) {
            device = shown;
        }

        @Override
        public void confirmRemove(@NonNull Device asked) {
            confirming = asked;
        }

        @Override
        public void setRemoving(boolean isRemoving) {
            removing = isRemoving;
        }

        @Override
        public void showDeviceRemoved(@NonNull Device gone) {
            removed = gone;
        }

        @Override
        public void showMessage(@NonNull DataError error) {
            message = error;
        }

        @Override
        public void goToLogin() {
        }
    }
}
