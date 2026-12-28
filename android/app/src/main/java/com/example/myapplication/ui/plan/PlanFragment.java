package tues.sipy.app.ui.plan;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;

import tues.sipy.app.AppContainer;
import tues.sipy.app.R;
import tues.sipy.app.domain.schedule.Schedule;
import tues.sipy.app.domain.schedule.UpcomingRun;
import tues.sipy.app.ui.click.DebouncedClickListener;
import tues.sipy.app.ui.common.PresenterHolder;
import tues.sipy.app.ui.common.ScheduleTexts;
import tues.sipy.app.ui.device.DeviceTabFragment;
import tues.sipy.app.ui.device.DeviceTabPresenter;
import tues.sipy.app.ui.schedule.ScheduleEditActivity;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.List;

public final class PlanFragment extends DeviceTabFragment<PlanView> implements PlanView {

    private PlanPresenter presenter;
    private ScheduleTexts texts;
    private ViewGroup list;
    private View emptyText;
    private View newButton;

    @Override
    protected int title() {
        return R.string.tab_plan;
    }

    @Override
    protected int contentLayout() {
        return R.layout.content_plan;
    }

    @Override
    protected void bindContent(@NonNull View content) {
        texts = new ScheduleTexts(requireContext(), AppContainer.from(requireContext()).clock());
        list = content.findViewById(R.id.schedule_list);
        emptyText = content.findViewById(R.id.plan_empty);
        newButton = content.findViewById(R.id.new_schedule_button);
    }

    @NonNull
    @Override
    protected DeviceTabPresenter<PlanView, ?> createPresenter(@NonNull AppContainer container) {
        presenter = PresenterHolder.get(requireActivity(), PlanPresenter.class, container::newPlanPresenter);
        return presenter;
    }

    @NonNull
    @Override
    protected PlanView self() {
        return this;
    }

    @Override
    public void showPlan(@NonNull String deviceId, @NonNull List<PlanItem> items, boolean changing) {
        showContentArea();
        emptyText.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        newButton.setOnClickListener(DebouncedClickListener.wrap(
                v -> startActivity(ScheduleEditActivity.forNew(requireContext(), deviceId))));
        list.removeAllViews();
        for (PlanItem item : items) {
            list.addView(rowFor(item, changing));
        }
    }

    private View rowFor(PlanItem item, boolean changing) {
        Schedule schedule = item.schedule();
        View row = LayoutInflater.from(requireContext()).inflate(R.layout.item_schedule, list, false);
        ((TextView) row.findViewById(R.id.schedule_time)).setText(texts.timeOfDay(schedule.startMinute()));
        ((TextView) row.findViewById(R.id.schedule_name)).setText(schedule.name());
        ((TextView) row.findViewById(R.id.schedule_details)).setText(getString(R.string.two_parts,
                texts.interval(schedule.interval()), texts.duration(schedule.durationMinutes())));
        TextView next = row.findViewById(R.id.schedule_next);
        next.setText(nextText(item.next()));
        next.setVisibility(item.skippableRuns().isEmpty() ? View.VISIBLE : View.GONE);
        ViewGroup runs = row.findViewById(R.id.schedule_runs);
        runs.setVisibility(item.skippableRuns().isEmpty() ? View.GONE : View.VISIBLE);
        for (UpcomingRun run : item.skippableRuns()) {
            runs.addView(runRowFor(runs, run, changing));
        }
        MaterialSwitch enabled = row.findViewById(R.id.schedule_enabled);
        enabled.setChecked(schedule.enabled());
        enabled.setContentDescription(getString(R.string.schedule_enabled_description, schedule.name()));
        enabled.setOnCheckedChangeListener((button, isChecked) -> presenter.onEnabledChanged(schedule, isChecked));
        row.setOnClickListener(DebouncedClickListener.wrap(v -> startActivity(
                ScheduleEditActivity.forExisting(requireContext(), schedule.deviceId(), schedule.requireId()))));
        return row;
    }

    private View runRowFor(ViewGroup parent, UpcomingRun run, boolean changing) {
        View row = LayoutInflater.from(requireContext()).inflate(R.layout.item_run, parent, false);
        boolean skipped = run.schedule().isSkipped(run.startsAt());
        String when = texts.dayAndTime(run.startsAt());
        ((TextView) row.findViewById(R.id.run_time)).setText(
                skipped ? getString(R.string.plan_run_skipped, when) : when);
        TextView action = row.findViewById(R.id.run_action);
        action.setText(skipped ? R.string.plan_undo_skip : R.string.plan_skip_run);
        action.setContentDescription(getString(
                skipped ? R.string.plan_undo_skip_description : R.string.plan_skip_run_description, when));
        action.setEnabled(!changing);
        action.setOnClickListener(DebouncedClickListener.wrap(v -> {
            if (skipped) {
                presenter.onUndoSkipClicked(run);
            } else {
                presenter.onSkipRunClicked(run);
            }
        }));
        return row;
    }

    private String nextText(UpcomingRun next) {
        if (next == null) {
            return getString(R.string.schedule_off);
        }
        return getString(R.string.schedule_next,
                texts.dayAndTime(next.startsAt()));
    }
}
