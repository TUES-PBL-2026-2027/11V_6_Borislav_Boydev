package tues.sipy.app.ui.home;

import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;

import tues.sipy.app.AppContainer;
import tues.sipy.app.R;
import tues.sipy.app.domain.climate.ClimateReading;
import tues.sipy.app.domain.schedule.UpcomingRun;
import tues.sipy.app.ui.button.SipyToggleButton;
import tues.sipy.app.ui.common.PresenterHolder;
import tues.sipy.app.ui.common.ScheduleTexts;
import tues.sipy.app.ui.common.Texts;
import tues.sipy.app.ui.device.DeviceTabFragment;
import tues.sipy.app.ui.device.DeviceTabPresenter;

public final class HomeFragment extends DeviceTabFragment<HomeView> implements HomeView {

    private HomePresenter presenter;
    private ScheduleTexts texts;
    private TextView status;
    private TextView watering;
    private TextView nextTime;
    private TextView nextDetails;
    private SipyToggleButton skipButton;
    private View climateCard;
    private TextView temperature;
    private TextView humidity;

    @Override
    protected int title() {
        return R.string.tab_home;
    }

    @Override
    protected int contentLayout() {
        return R.layout.content_home;
    }

    @Override
    protected void bindContent(@NonNull View content) {
        texts = new ScheduleTexts(requireContext(), AppContainer.from(requireContext()).clock());
        status = content.findViewById(R.id.device_status);
        watering = content.findViewById(R.id.watering_now);
        nextTime = content.findViewById(R.id.next_time);
        nextDetails = content.findViewById(R.id.next_details);
        skipButton = content.findViewById(R.id.skip_button);
        climateCard = content.findViewById(R.id.climate_card);
        temperature = content.findViewById(R.id.temperature_value);
        humidity = content.findViewById(R.id.humidity_value);
    }

    @NonNull
    @Override
    protected DeviceTabPresenter<HomeView, ?> createPresenter(@NonNull AppContainer container) {
        presenter = PresenterHolder.get(requireActivity(), HomePresenter.class, container::newHomePresenter);
        return presenter;
    }

    @NonNull
    @Override
    protected HomeView self() {
        return this;
    }

    @Override
    public void showHome(@NonNull HomeState state) {
        showContentArea();
        status.setText(state.online() ? R.string.device_online : R.string.device_offline);
        status.setCompoundDrawablesRelativeWithIntrinsicBounds(
                state.online() ? R.drawable.dot_online : R.drawable.dot_offline, 0, 0, 0);
        watering.setVisibility(state.watering() ? View.VISIBLE : View.GONE);
        if (state.watering()) {
            watering.setText(getString(R.string.home_watering_until, texts.time(state.wateringUntil())));
        }
        showNext(state.next(), state.nextSkipped(), state.skipUndoable(), state.changing());
        ClimateReading latest = state.latest();
        climateCard.setVisibility(latest == null ? View.GONE : View.VISIBLE);
        if (latest != null) {
            temperature.setText(getString(R.string.value_temperature, Texts.decimal(latest.temperature(), 1)));
            humidity.setText(getString(R.string.value_humidity, Texts.decimal(latest.humidity(), 0)));
        }
    }

    private void showNext(UpcomingRun next, boolean skipped, boolean undoable, boolean changing) {
        skipButton.setVisibility(next == null ? View.GONE : View.VISIBLE);
        if (next == null) {
            nextTime.setText(R.string.home_nothing_planned);
            nextDetails.setText(R.string.home_nothing_planned_hint);
            return;
        }
        nextTime.setText(texts.dayAndTime(next.startsAt()));
        String details = getString(R.string.two_parts, next.schedule().name(),
                texts.duration(next.schedule().durationMinutes()));
        nextDetails.setText(skipped ? getString(R.string.home_next_cancelled, details) : details);
        skipButton.setChecked(skipped);
        skipButton.setEnabled(!changing && (!skipped || undoable));
        skipButton.setOnClickListener(v -> presenter.onSkipClicked(next));
    }
}
