package tues.sipy.app.ui.device;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.CallSuper;
import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;

import tues.sipy.app.AppContainer;
import tues.sipy.app.R;
import tues.sipy.app.data.DataError;
import tues.sipy.app.data.DeviceSelection;
import tues.sipy.app.domain.device.Device;
import tues.sipy.app.ui.click.DebouncedClickListener;
import tues.sipy.app.ui.common.ErrorMessages;
import tues.sipy.app.ui.settings.SettingsActivity;
import com.google.android.material.snackbar.Snackbar;

public abstract class DeviceTabFragment<V extends DeviceTabView> extends Fragment implements DeviceTabView {

    private static final long REFRESH_INTERVAL_MS = 60_000L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable periodicRefresh = this::refreshAndRepeat;
    private DeviceTabPresenter<V, ?> presenter;
    private TextView devicePicker;
    private View loading;
    private View empty;
    private View error;
    private TextView errorText;
    private View content;

    @StringRes
    protected abstract int title();

    @LayoutRes
    protected abstract int contentLayout();

    protected abstract void bindContent(@NonNull View content);

    @NonNull
    protected abstract DeviceTabPresenter<V, ?> createPresenter(@NonNull AppContainer container);

    @NonNull
    protected abstract V self();

    @Nullable
    @Override
    public final View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                                   @Nullable Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_device_tab, container, false);
        inflater.inflate(contentLayout(), root.findViewById(R.id.tab_content), true);
        return root;
    }

    @Override
    @CallSuper
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        ((TextView) view.findViewById(R.id.tab_title)).setText(title());
        devicePicker = view.findViewById(R.id.device_picker);
        loading = view.findViewById(R.id.tab_loading);
        empty = view.findViewById(R.id.tab_empty);
        error = view.findViewById(R.id.tab_error);
        errorText = view.findViewById(R.id.tab_error_text);
        content = view.findViewById(R.id.tab_scroll);
        view.findViewById(R.id.settings_button).setOnClickListener(DebouncedClickListener.wrap(
                v -> startActivity(new Intent(requireContext(), SettingsActivity.class))));
        view.findViewById(R.id.retry_button).setOnClickListener(v -> presenter.refresh());
        view.findViewById(R.id.empty_add_device_button).setOnClickListener(
                DebouncedClickListener.wrap(v -> openAddDevice()));
        bindContent(content);
        presenter = createPresenter(AppContainer.from(requireContext()));
        presenter.attach(self());
    }

    @Override
    public void onStart() {
        super.onStart();
        refreshAndRepeat();
    }

    @Override
    public void onStop() {
        handler.removeCallbacks(periodicRefresh);
        super.onStop();
    }

    @Override
    public void onDestroyView() {
        presenter.detach();
        super.onDestroyView();
    }

    private void refreshAndRepeat() {
        presenter.refresh();
        handler.postDelayed(periodicRefresh, REFRESH_INTERVAL_MS);
    }

    @Override
    public void showLoading() {
        showOnly(loading);
    }

    @Override
    public void showNoDevices() {
        devicePicker.setVisibility(View.GONE);
        showOnly(empty);
    }

    @Override
    public void showLoadError(@NonNull DataError dataError) {
        errorText.setText(new ErrorMessages(requireContext()).of(dataError));
        showOnly(error);
    }

    @Override
    public void showSelection(@NonNull DeviceSelection selection) {
        Device device = selection.selected();
        if (device == null) {
            return;
        }
        devicePicker.setVisibility(View.VISIBLE);
        devicePicker.setText(device.name());
        devicePicker.setContentDescription(getString(R.string.device_picker_description, device.name()));
        devicePicker.setOnClickListener(DebouncedClickListener.wrap(v ->
                DeviceSheet.show(requireContext(), selection, presenter::onDeviceChosen, this::openAddDevice)));
    }

    private void openAddDevice() {
        startActivity(AddDeviceActivity.intent(requireContext()));
    }

    @Override
    public void showMessage(@NonNull DataError dataError) {
        Snackbar.make(requireView(), new ErrorMessages(requireContext()).of(dataError), Snackbar.LENGTH_LONG).show();
    }

    protected final void showContentArea() {
        showOnly(content);
    }

    private void showOnly(View shown) {
        for (View state : new View[]{loading, empty, error, content}) {
            state.setVisibility(state == shown ? View.VISIBLE : View.GONE);
        }
    }
}
