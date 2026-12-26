package tues.sipy.app.ui.schedule;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import tues.sipy.app.AppContainer;
import tues.sipy.app.R;
import tues.sipy.app.data.DataError;
import tues.sipy.app.domain.schedule.Durations;
import tues.sipy.app.domain.schedule.RepeatInterval;
import tues.sipy.app.domain.validation.InputError;
import tues.sipy.app.ui.button.SipyPrimaryButton;
import tues.sipy.app.ui.click.DebouncedClickListener;
import tues.sipy.app.ui.common.ErrorMessages;
import tues.sipy.app.ui.common.KeyboardAvoidance;
import tues.sipy.app.ui.common.PresenterHolder;
import tues.sipy.app.ui.common.ScheduleTexts;
import tues.sipy.app.ui.common.SignedIn;
import tues.sipy.app.ui.common.Texts;
import tues.sipy.app.ui.common.WindowInsets;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

public final class ScheduleEditActivity extends AppCompatActivity implements ScheduleEditView {

    private static final String EXTRA_DEVICE_ID = "device_id";
    private static final String EXTRA_SCHEDULE_ID = "schedule_id";
    private static final String TIME_PICKER = "time_picker";

    @Nullable private ScheduleEditPresenter presenter;
    private ScheduleTexts texts;
    private ErrorMessages messages;
    private ScrollView root;
    private View form;
    private View loadingIndicator;
    private TextInputLayout nameLayout;
    private TextInputEditText nameInput;
    private TextView startButton;
    private View startRow;
    private TextView intervalText;
    private View intervalShorter;
    private View intervalLonger;
    private TextView durationText;
    private View durationShorter;
    private View durationLonger;
    private SipyPrimaryButton saveButton;
    private View deleteButton;
    private int shownStartMinute;

    @NonNull
    public static Intent forNew(@NonNull Context context, @NonNull String deviceId) {
        return new Intent(context, ScheduleEditActivity.class).putExtra(EXTRA_DEVICE_ID, deviceId);
    }

    @NonNull
    public static Intent forExisting(@NonNull Context context, @NonNull String deviceId, @NonNull String scheduleId) {
        return forNew(context, deviceId).putExtra(EXTRA_SCHEDULE_ID, scheduleId);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!SignedIn.orGoToLogin(this)) {
            return;
        }
        WindowInsets.drawBehindSystemBars(this);
        setContentView(R.layout.activity_schedule_edit);
        bindViews();
        KeyboardAvoidance.install(root, saveButton);
        AppContainer container = AppContainer.from(this);
        texts = new ScheduleTexts(this, container.clock());
        messages = new ErrorMessages(this);
        String deviceId = getIntent().getStringExtra(EXTRA_DEVICE_ID);
        String scheduleId = getIntent().getStringExtra(EXTRA_SCHEDULE_ID);
        if (deviceId == null) {
            throw new IllegalStateException("Open this screen with forNew() or forExisting()");
        }
        ((TextView) findViewById(R.id.edit_title)).setText(
                scheduleId == null ? R.string.schedule_new_title : R.string.schedule_edit_title);
        deleteButton.setVisibility(scheduleId == null ? View.GONE : View.VISIBLE);
        ScheduleEditPresenter shown = PresenterHolder.get(this, ScheduleEditPresenter.class,
                () -> container.newScheduleEditPresenter(deviceId, scheduleId));
        presenter = shown;
        findViewById(R.id.back_button).setOnClickListener(v -> finish());
        startRow.setOnClickListener(DebouncedClickListener.wrap(v -> pickStart(shown)));
        intervalShorter.setOnClickListener(v -> shown.onShorterInterval());
        intervalLonger.setOnClickListener(v -> shown.onLongerInterval());
        durationShorter.setOnClickListener(v -> shown.onShorterDuration());
        durationLonger.setOnClickListener(v -> shown.onLongerDuration());
        saveButton.setOnClickListener(DebouncedClickListener.wrap(v -> {
            KeyboardAvoidance.hideKeyboard(root);
            shown.onSaveClicked(Texts.of(nameInput));
        }));
        deleteButton.setOnClickListener(DebouncedClickListener.wrap(v -> confirmDelete(shown)));
        MaterialTimePicker open = (MaterialTimePicker) getSupportFragmentManager().findFragmentByTag(TIME_PICKER);
        if (open != null) {
            listenTo(open, shown);
        }
        shown.attach(this);
    }

    @Override
    protected void onDestroy() {
        if (presenter != null) {
            presenter.detach();
        }
        super.onDestroy();
    }

    private void bindViews() {
        root = findViewById(R.id.schedule_edit_root);
        form = findViewById(R.id.schedule_form);
        loadingIndicator = findViewById(R.id.form_loading);
        nameLayout = findViewById(R.id.name_layout);
        nameInput = findViewById(R.id.name_input);
        startRow = findViewById(R.id.start_row);
        startButton = findViewById(R.id.start_value);
        intervalText = findViewById(R.id.interval_value);
        intervalShorter = findViewById(R.id.interval_shorter);
        intervalLonger = findViewById(R.id.interval_longer);
        durationText = findViewById(R.id.duration_value);
        durationShorter = findViewById(R.id.duration_shorter);
        durationLonger = findViewById(R.id.duration_longer);
        saveButton = findViewById(R.id.save_button);
        deleteButton = findViewById(R.id.delete_button);
    }

    private void pickStart(ScheduleEditPresenter shown) {
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(shownStartMinute / 60)
                .setMinute(shownStartMinute % 60)
                .setTitleText(R.string.schedule_start)
                .setPositiveButtonText(R.string.action_choose)
                .setNegativeButtonText(R.string.action_back)
                .build();
        listenTo(picker, shown);
        picker.show(getSupportFragmentManager(), TIME_PICKER);
    }

    private static void listenTo(MaterialTimePicker picker, ScheduleEditPresenter shown) {
        picker.addOnPositiveButtonClickListener(v -> shown.onStartChosen(picker.getHour() * 60 + picker.getMinute()));
    }

    private void confirmDelete(ScheduleEditPresenter shown) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.schedule_delete_question)
                .setMessage(R.string.schedule_delete_explanation)
                .setNegativeButton(R.string.action_back, null)
                .setPositiveButton(R.string.action_delete, (dialog, which) -> shown.onDeleteConfirmed())
                .show();
    }

    @Override
    public void setFormLoading(boolean loading) {
        form.setVisibility(loading ? View.GONE : View.VISIBLE);
        loadingIndicator.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    @Override
    public void showName(@NonNull String name) {
        nameInput.setText(name);
    }

    @Override
    public void showTiming(int startMinute, @NonNull RepeatInterval interval, int durationMinutes) {
        shownStartMinute = startMinute;
        startButton.setText(texts.timeOfDay(startMinute));
        intervalText.setText(texts.interval(interval));
        intervalShorter.setEnabled(interval.canBeShorter());
        intervalLonger.setEnabled(interval.canBeLonger());
        durationText.setText(texts.duration(durationMinutes));
        durationShorter.setEnabled(Durations.canBeShorter(durationMinutes));
        durationLonger.setEnabled(Durations.canBeLonger(durationMinutes));
    }

    @Override
    public void showNameError(@Nullable InputError error) {
        nameLayout.setError(messages.of(error));
    }

    @Override
    public void setSaving(boolean saving) {
        saveButton.setLoading(saving);
        nameLayout.setEnabled(!saving);
        deleteButton.setEnabled(!saving);
    }

    @Override
    public void showMessage(@NonNull DataError error) {
        Snackbar.make(root, messages.of(error), Snackbar.LENGTH_LONG).show();
    }

    @Override
    public void close() {
        finish();
    }

    @Override
    public void closeWithError(@NonNull DataError error) {
        Toast.makeText(this, messages.of(error), Toast.LENGTH_LONG).show();
        finish();
    }
}
