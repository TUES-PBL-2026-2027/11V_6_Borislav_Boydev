package tues.sipy.app.ui.schedule;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.core.Clock;
import tues.sipy.app.data.DataCallback;
import tues.sipy.app.data.DataError;
import tues.sipy.app.data.ScheduleEditing;
import tues.sipy.app.data.ScheduleSource;
import tues.sipy.app.domain.schedule.Durations;
import tues.sipy.app.domain.schedule.RepeatInterval;
import tues.sipy.app.domain.schedule.Schedule;
import tues.sipy.app.domain.schedule.ScheduleTimes;
import tues.sipy.app.domain.validation.InputError;
import tues.sipy.app.domain.validation.NameRules;
import tues.sipy.app.ui.common.BasePresenter;

public final class ScheduleEditPresenter extends BasePresenter<ScheduleEditView> {

    private static final int DEFAULT_START_MINUTE = 7 * 60;

    private final ScheduleSource source;
    private final ScheduleEditing editing;
    private final Clock clock;
    private final String deviceId;
    @Nullable private final String scheduleId;

    @Nullable private Schedule original;
    private int startMinute = DEFAULT_START_MINUTE;
    private RepeatInterval interval = RepeatInterval.DAILY;
    private int durationMinutes = Durations.DEFAULT;
    private boolean loadStarted;
    private boolean saving;
    private boolean finished;

    public ScheduleEditPresenter(@NonNull ScheduleSource source, @NonNull ScheduleEditing editing,
                                 @NonNull Clock clock, @NonNull String deviceId, @Nullable String scheduleId) {
        this.source = source;
        this.editing = editing;
        this.clock = clock;
        this.deviceId = deviceId;
        this.scheduleId = scheduleId;
    }

    @Override
    protected void onAttach(@NonNull ScheduleEditView view) {
        if (finished) {
            view.close();
            return;
        }
        if (original != null) {
            view.showName(original.name());
        }
        view.setFormLoading(isLoading());
        view.showTiming(startMinute, interval, durationMinutes);
        view.setSaving(saving);
        if (scheduleId != null && !loadStarted) {
            loadStarted = true;
            load(scheduleId);
        }
    }

    public void onStartChosen(int minuteOfDay) {
        startMinute = minuteOfDay;
        showTiming();
    }

    public void onLongerInterval() {
        interval = interval.longer();
        showTiming();
    }

    public void onShorterInterval() {
        interval = interval.shorter();
        showTiming();
    }

    public void onLongerDuration() {
        durationMinutes = Durations.longer(durationMinutes);
        showTiming();
    }

    public void onShorterDuration() {
        durationMinutes = Durations.shorter(durationMinutes);
        showTiming();
    }

    public void onSaveClicked(@NonNull String name) {
        if (saving || isLoading()) {
            return;
        }
        InputError nameError = NameRules.check(name);
        withView(view -> view.showNameError(nameError));
        if (nameError != null) {
            return;
        }
        setSaving(true);
        editing.saveSchedule(build(name.trim()), closeWhenDone());
    }

    public void onDeleteConfirmed() {
        if (saving || scheduleId == null) {
            return;
        }
        setSaving(true);
        editing.deleteSchedule(scheduleId, closeWhenDone());
    }

    private Schedule build(String name) {
        boolean sameTiming = original != null && original.startMinute() == startMinute
                && original.interval() == interval;
        long anchor = sameTiming ? original.anchorDay()
                : new ScheduleTimes(clock.timeZone()).anchorFor(startMinute, interval, clock.nowMillis());
        long skipped = sameTiming ? original.skippedOccurrence() : Schedule.NOT_SKIPPED;
        boolean enabled = original == null || original.enabled();
        return new Schedule(scheduleId, deviceId, name, startMinute, interval, durationMinutes,
                enabled, anchor, skipped);
    }

    private void load(String id) {
        source.getSchedule(id, new DataCallback<Schedule>() {
            @Override
            public void onSuccess(@Nullable Schedule loaded) {
                if (loaded == null) {
                    onError(DataError.NOT_FOUND);
                    return;
                }
                original = loaded;
                startMinute = loaded.startMinute();
                interval = loaded.interval();
                durationMinutes = loaded.durationMinutes();
                withView(view -> {
                    view.showName(loaded.name());
                    view.setFormLoading(false);
                });
                showTiming();
            }

            @Override
            public void onError(@NonNull DataError error) {
                finished = true;
                withView(view -> view.closeWithError(error));
            }
        });
    }

    private <T> DataCallback<T> closeWhenDone() {
        return new DataCallback<T>() {
            @Override
            public void onSuccess(@Nullable T value) {
                finished = true;
                withView(ScheduleEditView::close);
            }

            @Override
            public void onError(@NonNull DataError error) {
                setSaving(false);
                withView(view -> view.showMessage(error));
            }
        };
    }

    private boolean isLoading() {
        return scheduleId != null && original == null;
    }

    private void setSaving(boolean value) {
        saving = value;
        withView(view -> view.setSaving(value));
    }

    private void showTiming() {
        withView(view -> view.showTiming(startMinute, interval, durationMinutes));
    }
}
