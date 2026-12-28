package tues.sipy.app.ui.climate;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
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

    private static final int WASH_TOP_ALPHA = 70;
    private static final float LINE_WIDTH_DP = 2.5f;
    private static final float DOT_RADIUS_DP = 4.5f;
    private static final float DOT_RING_DP = 2.5f;
    private static final float LONE_DOT_RADIUS_DP = 3f;
    private static final float GUTTER_GAP_DP = 10f;
    private static final float LABEL_GAP_DP = 8f;
    private static final float EDGE_DP = 4f;
    private static final float DASH_DP = 5f;
    private static final float DASH_GAP_DP = 5f;
    private static final int NONE = -1;

    public interface ValueFormat {
        @NonNull
        String format(double value);
    }

    public interface SelectionListener {
        void onSelectionChanged(int index);
    }

    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gapLine = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint wash = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint grid = new Paint();
    private final Paint guide = new Paint();
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path linePath = new Path();
    private final Path washPath = new Path();
    private final Path gapPath = new Path();
    private final SimpleDateFormat hours = new SimpleDateFormat("HH:mm", Locale.ROOT);

    @Nullable private ChartSeries series;
    private String[] axisLabels = new String[0];
    private double[] axisValues = new double[0];
    private String[] tickLabels = new String[0];
    private long[] ticks = new long[0];
    private float gutter;
    @ColorInt private int color;
    @Nullable private SelectionListener listener;
    private int touched = NONE;

    public LineChartView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(dp(LINE_WIDTH_DP));
        line.setStrokeJoin(Paint.Join.ROUND);
        line.setStrokeCap(Paint.Cap.ROUND);
        gapLine.set(line);
        gapLine.setPathEffect(new DashPathEffect(new float[]{dp(DASH_DP), dp(DASH_GAP_DP)}, 0));
        ring.setColor(ContextCompat.getColor(context, R.color.sipy_surface));
        grid.setColor(ContextCompat.getColor(context, R.color.sipy_grid));
        grid.setStrokeWidth(dp(1));
        guide.setColor(ContextCompat.getColor(context, R.color.sipy_outline_strong));
        guide.setStrokeWidth(dp(1));
        text.setColor(ContextCompat.getColor(context, R.color.sipy_text_muted));
        text.setTextSize(getResources().getDimension(R.dimen.chart_label));
    }

    public void setSelectionListener(@Nullable SelectionListener listener) {
        this.listener = listener;
    }

    public void setData(@NonNull ChartSeries series, @ColorInt int color, @NonNull TimeZone zone,
                        @NonNull ValueFormat axisFormat) {
        this.series = series;
        this.color = color;
        hours.setTimeZone(zone);
        line.setColor(color);
        gapLine.setColor(color);
        dot.setColor(color);
        int count = (int) Math.round((series.axisMax() - series.axisMin()) / series.axisStep()) + 1;
        axisValues = new double[count];
        axisLabels = new String[count];
        gutter = 0;
        for (int i = 0; i < count; i++) {
            axisValues[i] = series.axisMin() + i * series.axisStep();
            axisLabels[i] = axisFormat.format(axisValues[i]);
            gutter = Math.max(gutter, text.measureText(axisLabels[i]));
        }
        gutter += dp(GUTTER_GAP_DP);
        ticks = series.ticks();
        tickLabels = new String[ticks.length];
        for (int i = 0; i < ticks.length; i++) {
            tickLabels[i] = hours.format(new Date(ticks[i]));
        }
        touched = NONE;
        updateWash();
        invalidate();
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        updateWash();
    }

    private void updateWash() {
        int top = Color.argb(WASH_TOP_ALPHA, Color.red(color), Color.green(color), Color.blue(color));
        int bottom = Color.argb(0, Color.red(color), Color.green(color), Color.blue(color));
        wash.setShader(new LinearGradient(0, top(), 0, bottom(), top, bottom, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (series == null) {
            return;
        }
        drawAxes(canvas);
        drawLine(canvas);
        int highlighted = touched == NONE ? series.size() - 1 : touched;
        if (touched != NONE) {
            canvas.drawLine(x(touched), top(), x(touched), bottom(), guide);
        }
        canvas.drawCircle(x(highlighted), y(series.value(highlighted)), dp(DOT_RADIUS_DP + DOT_RING_DP), ring);
        canvas.drawCircle(x(highlighted), y(series.value(highlighted)), dp(DOT_RADIUS_DP), dot);
    }

    private void drawAxes(Canvas canvas) {
        text.setTextAlign(Paint.Align.RIGHT);
        float centerOffset = (text.descent() + text.ascent()) / 2;
        for (int i = 0; i < axisValues.length; i++) {
            float y = y(axisValues[i]);
            canvas.drawLine(left(), y, right(), y, grid);
            canvas.drawText(axisLabels[i], gutter - dp(GUTTER_GAP_DP), y - centerOffset, text);
        }
        text.setTextAlign(Paint.Align.CENTER);
        float baseline = getHeight() - text.descent();
        float previousEnd = Float.NEGATIVE_INFINITY;
        for (int i = 0; i < ticks.length; i++) {
            float x = xOf(ticks[i]);
            float half = text.measureText(tickLabels[i]) / 2;
            if (x - half < 0 || x + half > getWidth() || x - half < previousEnd + dp(LABEL_GAP_DP)) {
                continue;
            }
            canvas.drawText(tickLabels[i], x, baseline, text);
            previousEnd = x + half;
        }
    }

    private void drawLine(Canvas canvas) {
        int last = series.size() - 1;
        washPath.reset();
        washPath.moveTo(x(0), bottom());
        for (int i = 0; i <= last; i++) {
            washPath.lineTo(x(i), y(series.value(i)));
        }
        washPath.lineTo(x(last), bottom());
        washPath.close();
        canvas.drawPath(washPath, wash);
        linePath.reset();
        gapPath.reset();
        int previousEnd = -1;
        for (int[] segment : series.segments()) {
            if (previousEnd >= 0) {
                gapPath.moveTo(x(previousEnd), y(series.value(previousEnd)));
                gapPath.lineTo(x(segment[0]), y(series.value(segment[0])));
            }
            linePath.moveTo(x(segment[0]), y(series.value(segment[0])));
            for (int i = segment[0] + 1; i <= segment[1]; i++) {
                linePath.lineTo(x(i), y(series.value(i)));
            }
            if (segment[0] == segment[1]) {
                canvas.drawCircle(x(segment[0]), y(series.value(segment[0])), dp(LONE_DOT_RADIUS_DP), dot);
            }
            previousEnd = segment[1];
        }
        canvas.drawPath(gapPath, gapLine);
        canvas.drawPath(linePath, line);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (series == null) {
            return super.onTouchEvent(event);
        }
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_MOVE:
                getParent().requestDisallowInterceptTouchEvent(true);
                select(nearest(event.getX()));
                break;
            case MotionEvent.ACTION_UP:
                performClick();
                select(NONE);
                break;
            case MotionEvent.ACTION_CANCEL:
                select(NONE);
                break;
            default:
                return true;
        }
        return true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private void select(int index) {
        if (index == touched) {
            return;
        }
        touched = index;
        if (listener != null) {
            listener.onSelectionChanged(index);
        }
        invalidate();
    }

    private int nearest(float touchX) {
        int best = 0;
        for (int i = 1; i < series.size(); i++) {
            if (Math.abs(x(i) - touchX) < Math.abs(x(best) - touchX)) {
                best = i;
            }
        }
        return best;
    }

    private float x(int index) {
        return xOf(series.time(index));
    }

    private float xOf(long time) {
        double part = (time - series.start()) / (double) Math.max(1, series.end() - series.start());
        return left() + (float) part * (right() - left());
    }

    private float y(double value) {
        double part = (value - series.axisMin()) / (series.axisMax() - series.axisMin());
        return bottom() - (float) part * (bottom() - top());
    }

    private float left() {
        return gutter;
    }

    private float right() {
        return getWidth() - dp(DOT_RADIUS_DP + DOT_RING_DP);
    }

    private float top() {
        return dp(DOT_RADIUS_DP + DOT_RING_DP);
    }

    private float bottom() {
        return getHeight() - (text.descent() - text.ascent()) - dp(EDGE_DP);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
