package tues.sipy.app.ui.schedule;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.data.DataError;
import tues.sipy.app.domain.schedule.RepeatInterval;
import tues.sipy.app.domain.validation.InputError;

public interface ScheduleEditView {

    void setFormLoading(boolean loading);

    void showName(@NonNull String name);

    void showTiming(int startMinute, @NonNull RepeatInterval interval, int durationMinutes);

    void showNameError(@Nullable InputError error);

    void setSaving(boolean saving);

    void showMessage(@NonNull DataError error);

    void close();

    void closeWithError(@NonNull DataError error);
}
