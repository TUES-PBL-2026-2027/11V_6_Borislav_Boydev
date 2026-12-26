package tues.sipy.app.ui.climate;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import tues.sipy.app.R;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public final class LineChartView extends View {

    private static final int X_LABELS = 5;

    public interface ValueFormat {
        @NonNull
        String format(double value);
    }

    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint wash = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint grid = new Paint();
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path linePath = new Path();
    private final Path washPath = new Path();
    private final SimpleDateFormat hours = new SimpleDateFormat("HH:mm", Locale.ROOT);
    private final int surfaceColor;

    private long[] times = new long[0];
    private double[] values = new double[0];
    private ValueFormat format = String::valueOf;
    private double axisMin;
    private double axisMax = 1;
    private double axisStep = 1;
    private int touched = -1;

    public LineChartView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        surfaceColor = ContextCompat.getColor(context, R.color.sipy_surface);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(dp(2));
        line.setStrokeJoin(Paint.Join.ROUND);
        line.setStrokeCap(Paint.Cap.ROUND);
        grid.setColor(ContextCompat.getColor(context, R.color.sipy_grid));
        grid.setStrokeWidth(dp(1));
        text.setColor(ContextCompat.getColor(context, R.color.sipy_text_muted));
        text.setTextSize(getResources().getDimension(R.dimen.chart_label));
    }

    public void setData(@NonNull long[] times, @NonNull double[] values, @ColorInt int color,
                        @NonNull TimeZone zone, @NonNull ValueFormat format) {
        this.times = times.clone();
        this.values = values.clone();
        this.format = format;
        hours.setTimeZone(zone);
        line.setColor(color);
        dot.setColor(color);
        wash.setColor(color);
        wash.setAlpha(26);
        touched = -1;
        chooseAxis();
        invalidate();
    }

    private void chooseAxis() {
        if (values.length == 0) {
            return;
        }
        double min = values[0];
        double max = values[0];
        for (double value : values) {
            min = Math.min(min, value);
            max = Math.max(max, value);
        }
        axisStep = 1;
        for (double step : new double[]{2, 5, 10, 20, 50}) {
            if ((max - min) / axisStep <= 3) {
                break;
            }
            axisStep = step;
        }
        axisMin = Math.floor(min / axisStep) * axisStep;
        axisMax = Math.max(Math.ceil(max / axisStep) * axisStep, axisMin + axisStep);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (values.length < 2) {
            return;
        }
        drawGrid(canvas);
        linePath.reset();
        for (int i = 0; i < values.length; i++) {
            if (i == 0) {
                linePath.moveTo(x(i), y(values[i]));
            } else {
                linePath.lineTo(x(i), y(values[i]));
            }
        }
        washPath.set(linePath);
        washPath.lineTo(right(), bottom());
        washPath.lineTo(left(), bottom());
        washPath.close();
        canvas.drawPath(washPath, wash);
        canvas.drawPath(linePath, line);
        if (touched >= 0) {
            canvas.drawLine(x(touched), top(), x(touched), bottom(), grid);
            drawReading(canvas);
        }
        drawDot(canvas, touched >= 0 ? touched : values.length - 1);
    }

    private void drawGrid(Canvas canvas) {
        text.setTextAlign(Paint.Align.LEFT);
        for (double value = axisMin; value <= axisMax + axisStep / 2; value += axisStep) {
            canvas.drawLine(left(), y(value), right(), y(value), grid);
            canvas.drawText(String.valueOf(Math.round(value)), 0, y(value) + text.getTextSize() / 3, text);
        }
        for (int i = 0; i < X_LABELS; i++) {
            int index = i * (times.length - 1) / (X_LABELS - 1);
            text.setTextAlign(i == 0 ? Paint.Align.LEFT : i == X_LABELS - 1 ? Paint.Align.RIGHT : Paint.Align.CENTER);
            canvas.drawText(hours.format(new Date(times[index])), x(index), getHeight() - dp(2), text);
        }
    }

    private void drawReading(Canvas canvas) {
        String reading = format.format(values[touched]) + " · " + hours.format(new Date(times[touched]));
        int muted = text.getColor();
        text.setColor(ContextCompat.getColor(getContext(), R.color.sipy_text));
        text.setTextAlign(Paint.Align.CENTER);
        float half = text.measureText(reading) / 2;
        float center = Math.max(left() + half, Math.min(right() - half, x(touched)));
        canvas.drawText(reading, center, text.getTextSize(), text);
        text.setColor(muted);
    }

    private void drawDot(Canvas canvas, int index) {
        int color = dot.getColor();
        dot.setColor(surfaceColor);
        canvas.drawCircle(x(index), y(values[index]), dp(6), dot);
        dot.setColor(color);
        canvas.drawCircle(x(index), y(values[index]), dp(4), dot);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (values.length < 2) {
            return super.onTouchEvent(event);
        }
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_MOVE:
                touched = nearest(event.getX());
                break;
            case MotionEvent.ACTION_UP:
                performClick();
                touched = -1;
                break;
            case MotionEvent.ACTION_CANCEL:
                touched = -1;
                break;
            default:
                return true;
        }
        invalidate();
        return true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private int nearest(float touchX) {
        int best = 0;
        for (int i = 1; i < times.length; i++) {
            if (Math.abs(x(i) - touchX) < Math.abs(x(best) - touchX)) {
                best = i;
            }
        }
        return best;
    }

    private float x(int index) {
        double part = (times[index] - times[0]) / (double) Math.max(1, times[times.length - 1] - times[0]);
        return left() + (float) part * (right() - left());
    }

    private float y(double value) {
        return bottom() - (float) ((value - axisMin) / (axisMax - axisMin)) * (bottom() - top());
    }

    private float left() {
        return text.getTextSize() * 2;
    }

    private float right() {
        return getWidth() - dp(6);
    }

    private float top() {
        return text.getTextSize() * 1.8f;
    }

    private float bottom() {
        return getHeight() - text.getTextSize() * 1.8f;
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
