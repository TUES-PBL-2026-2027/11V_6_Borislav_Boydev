package tues.sipy.app.ui.climate;

import android.view.View;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;

import tues.sipy.app.AppContainer;
import tues.sipy.app.R;
import tues.sipy.app.domain.climate.ClimateHistory;
import tues.sipy.app.domain.climate.ClimateReading;
import tues.sipy.app.ui.common.PresenterHolder;
import tues.sipy.app.ui.common.Texts;
import tues.sipy.app.ui.device.DeviceTabFragment;
import tues.sipy.app.ui.device.DeviceTabPresenter;

import java.util.List;

public final class ClimateFragment extends DeviceTabFragment<ClimateView> implements ClimateView {

    private View cards;
    private View emptyText;
    private View temperatureCard;
    private View humidityCard;

    @Override
    protected int title() {
        return R.string.tab_climate;
    }

    @Override
    protected int contentLayout() {
        return R.layout.content_climate;
    }

    @Override
    protected void bindContent(@NonNull View content) {
        cards = content.findViewById(R.id.climate_cards);
        emptyText = content.findViewById(R.id.climate_empty);
        temperatureCard = content.findViewById(R.id.temperature_card);
        humidityCard = content.findViewById(R.id.humidity_card);
    }

    @NonNull
    @Override
    protected DeviceTabPresenter<ClimateView, ?> createPresenter(@NonNull AppContainer container) {
        return PresenterHolder.get(requireActivity(), ClimatePresenter.class, container::newClimatePresenter);
    }

    @NonNull
    @Override
    protected ClimateView self() {
        return this;
    }

    @Override
    public void showClimate(@NonNull ClimateHistory history) {
        showContentArea();
        List<ClimateReading> readings = history.readings();
        cards.setVisibility(readings.isEmpty() ? View.GONE : View.VISIBLE);
        emptyText.setVisibility(readings.isEmpty() ? View.VISIBLE : View.GONE);
        if (readings.isEmpty()) {
            return;
        }
        long[] times = new long[readings.size()];
        double[] temperatures = new double[readings.size()];
        double[] humidities = new double[readings.size()];
        for (int i = 0; i < readings.size(); i++) {
            times[i] = readings.get(i).measuredAt();
            temperatures[i] = readings.get(i).temperature();
            humidities[i] = readings.get(i).humidity();
        }
        showCard(temperatureCard, R.string.climate_temperature, R.color.sipy_heat, times, temperatures,
                value -> getString(R.string.value_temperature, Texts.decimal(value, 1)));
        showCard(humidityCard, R.string.climate_humidity, R.color.sipy_water, times, humidities,
                value -> getString(R.string.value_humidity, Texts.decimal(value, 0)));
    }

    private void showCard(View card, @StringRes int label, @ColorRes int color, long[] times, double[] values,
                          LineChartView.ValueFormat format) {
        double min = values[0];
        double max = values[0];
        for (double value : values) {
            min = Math.min(min, value);
            max = Math.max(max, value);
        }
        String range = getString(R.string.climate_range, format.format(min), format.format(max));
        ((TextView) card.findViewById(R.id.chart_label)).setText(label);
        ((TextView) card.findViewById(R.id.chart_value)).setText(format.format(values[values.length - 1]));
        ((TextView) card.findViewById(R.id.chart_range)).setText(range);
        LineChartView chart = card.findViewById(R.id.chart);
        chart.setData(times, values, ContextCompat.getColor(requireContext(), color),
                AppContainer.from(requireContext()).clock().timeZone(), format);
        chart.setContentDescription(getString(R.string.chart_description, getString(label), range));
    }
}
