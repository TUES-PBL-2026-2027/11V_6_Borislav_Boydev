package tues.sipy.app.ui.climate;

import android.view.View;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;

import tues.sipy.app.AppContainer;
import tues.sipy.app.R;
import tues.sipy.app.core.Clock;
import tues.sipy.app.domain.climate.ClimateHistory;
import tues.sipy.app.domain.climate.ClimateReading;
import tues.sipy.app.domain.climate.ClimateStats;
import tues.sipy.app.ui.common.PresenterHolder;
import tues.sipy.app.ui.common.ScheduleTexts;
import tues.sipy.app.ui.common.Texts;
import tues.sipy.app.ui.device.DeviceTabFragment;
import tues.sipy.app.ui.device.DeviceTabPresenter;

import java.util.List;

public final class ClimateFragment extends DeviceTabFragment<ClimateView> implements ClimateView {

    private static final ChartSeries.Bounds TEMPERATURE_BOUNDS =
            new ChartSeries.Bounds(5, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY);
    private static final ChartSeries.Bounds HUMIDITY_BOUNDS = new ChartSeries.Bounds(10, 0, 100);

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
                TEMPERATURE_BOUNDS, statsOr(history.temperature(), temperatures),
                value -> getString(R.string.value_temperature, Texts.decimal(value, 1)),
                value -> getString(R.string.value_temperature, Texts.decimal(value, 0)));
        showCard(humidityCard, R.string.climate_humidity, R.color.sipy_water, times, humidities,
                HUMIDITY_BOUNDS, statsOr(history.humidity(), humidities),
                value -> getString(R.string.value_humidity, Texts.decimal(value, 0)),
                value -> getString(R.string.value_humidity, Texts.decimal(value, 0)));
    }

    private static ClimateStats statsOr(@Nullable ClimateStats fromServer, double[] values) {
        if (fromServer != null) {
            return fromServer;
        }
        double min = values[0];
        double max = values[0];
        double sum = 0;
        for (double value : values) {
            min = Math.min(min, value);
            max = Math.max(max, value);
            sum += value;
        }
        return new ClimateStats(min, sum / values.length, max);
    }

    private void showCard(View card, @StringRes int label, @ColorRes int color, long[] times, double[] values,
                          ChartSeries.Bounds bounds, ClimateStats stats, LineChartView.ValueFormat format,
                          LineChartView.ValueFormat axisFormat) {
        Clock clock = AppContainer.from(requireContext()).clock();
        String range = getString(R.string.climate_range, format.format(stats.min()),
                format.format(stats.average()), format.format(stats.max()));
        ScheduleTexts texts = new ScheduleTexts(requireContext(), clock);
        TextView value = card.findViewById(R.id.chart_value);
        TextView measuredAt = card.findViewById(R.id.chart_measured_at);
        int latest = values.length - 1;
        ((TextView) card.findViewById(R.id.chart_label)).setText(label);
        showReading(value, measuredAt, texts, format.format(values[latest]), times[latest]);
        showStat(card.findViewById(R.id.stat_min), R.string.climate_min, format.format(stats.min()));
        showStat(card.findViewById(R.id.stat_average), R.string.climate_average, format.format(stats.average()));
        showStat(card.findViewById(R.id.stat_max), R.string.climate_max, format.format(stats.max()));
        LineChartView chart = card.findViewById(R.id.chart);
        chart.setData(ChartSeries.of(times, values, clock.nowMillis(), clock.timeZone(), bounds),
                ContextCompat.getColor(requireContext(), color), clock.timeZone(), axisFormat);
        chart.setSelectionListener(index -> {
            int shown = index < 0 ? latest : index;
            showReading(value, measuredAt, texts, format.format(values[shown]), times[shown]);
        });
        chart.setContentDescription(getString(R.string.chart_description, getString(label), range));
    }

    private void showReading(TextView value, TextView measuredAt, ScheduleTexts texts, String reading, long time) {
        value.setText(reading);
        measuredAt.setText(getString(R.string.climate_measured_at, texts.dayAndTime(time)));
    }

    private static void showStat(View stat, @StringRes int label, String value) {
        ((TextView) stat.findViewById(R.id.stat_label)).setText(label);
        ((TextView) stat.findViewById(R.id.stat_value)).setText(value);
    }
}
