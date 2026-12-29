package com.sensolab.devicemonitor;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import com.google.android.material.color.MaterialColors;
import java.util.Locale;

/**
 * Line graph with a labelled value axis, up to two series, pinch to zoom and drag to
 * scroll along time. All sizes are in dp/sp so it reads the same on every density.
 */
public class GraphView extends View {

    private float[] first = new float[0];
    private float[] second = new float[0];
    private float[] marks = new float[0];
    private long seconds;

    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint other = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint grid = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    private float zoom = 1f;
    private float offset = 1f; // 1 = newest data at the right edge
    private float lastX;
    private final ScaleGestureDetector scale;

    public GraphView(Context c) { this(c, null); }

    public GraphView(Context c, AttributeSet a) {
        super(c, a);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(dp(2));
        line.setStrokeJoin(Paint.Join.ROUND);
        line.setColor(MaterialColors.getColor(this, androidx.appcompat.R.attr.colorPrimary));
        other.set(line);
        other.setColor(MaterialColors.getColor(this, com.google.android.material.R.attr.colorTertiary));
        grid.setStrokeWidth(dp(1));
        grid.setColor(MaterialColors.getColor(this, com.google.android.material.R.attr.colorOutlineVariant));
        text.setColor(MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurfaceVariant));
        text.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 11,
                getResources().getDisplayMetrics()));
        scale = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector d) {
                zoom = Math.max(1f, Math.min(20f, zoom * d.getScaleFactor()));
                invalidate();
                return true;
            }
        });
    }

    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }

    public void setData(float[] values) { setData(values, new float[0]); }

    public void setData(float[] values, float[] compare) {
        first = values == null ? new float[0] : values;
        second = compare == null ? new float[0] : compare;
        marks = new float[0];
        seconds = 0;
        float[] all = first;
        setContentDescription(describe(all));
        invalidate();
    }

    /**
     * Adds a time axis and vertical lines, for a saved recording. Call after {@link #setData}.
     *
     * @param length    how long the data lasts, in seconds
     * @param positions marked moments, 0 (start) to 1 (end)
     */
    public void setTimeline(long length, float[] positions) {
        seconds = length;
        marks = positions;
        invalidate();
    }

    private String describe(float[] v) {
        if (v.length == 0) return getResources().getString(R.string.graph_empty);
        float min = v[0], max = v[0];
        for (float f : v) { min = Math.min(min, f); max = Math.max(max, f); }
        return getResources().getString(R.string.graph_summary, format(min), format(max), format(v[v.length - 1]));
    }

    private static String format(float v) {
        float a = Math.abs(v);
        return String.format(Locale.US, a >= 100 ? "%.0f" : a >= 1 ? "%.2f" : "%.3f", v);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        scale.onTouchEvent(e);
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            lastX = e.getX();
        } else if (e.getActionMasked() == MotionEvent.ACTION_MOVE && !scale.isInProgress() && zoom > 1f) {
            float dx = e.getX() - lastX;
            lastX = e.getX();
            offset = Math.max(0f, Math.min(1f, offset - dx / (getWidth() * (zoom - 1f))));
            getParent().requestDisallowInterceptTouchEvent(true);
            invalidate();
        }
        return true;
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float left = dp(48), top = dp(8), right = getWidth() - dp(4);
        float bottom = getHeight() - dp(8) - (seconds > 0 ? text.getTextSize() + dp(4) : 0);
        if (right <= left || bottom <= top) return;
        float min = Float.MAX_VALUE, max = -Float.MAX_VALUE;
        for (float f : first) { min = Math.min(min, f); max = Math.max(max, f); }
        for (float f : second) { min = Math.min(min, f); max = Math.max(max, f); }
        if (min > max) { min = 0; max = 1; }
        if (max - min < 0.001f) { max += 0.5f; min -= 0.5f; }

        int decimals = GraphMath.labelDecimals(max - min);
        for (int i = 0; i <= 4; i++) {
            float y = top + (bottom - top) * i / 4f;
            canvas.drawLine(left, y, right, y, grid);
            canvas.drawText(String.format(Locale.US, "%." + decimals + "f", max - (max - min) * i / 4f), dp(2), y + text.getTextSize() / 3f, text);
        }
        canvas.save();
        canvas.clipRect(left, 0, right, getHeight());
        draw(canvas, first, line, left, top, right, bottom, min, max);
        draw(canvas, second, other, left, top, right, bottom, min, max);
        float width = (right - left) * zoom;
        float start = left - (width - (right - left)) * offset;
        for (float mark : marks) {
            float x = start + mark * width;
            canvas.drawLine(x, top, x, bottom, other);
        }
        canvas.restore();
        if (seconds > 0) {
            // Times of the left edge, middle and right edge of what is on screen.
            float y = getHeight() - dp(2);
            for (int i = 0; i <= 2; i++) {
                float x = left + (right - left) * i / 2f;
                String at = Formatters.duration(Math.round(seconds * (x - start) / width));
                float w = text.measureText(at);
                canvas.drawText(at, Math.min(right - w, Math.max(left, x - w / 2f)), y, text);
            }
        }
    }

    private void draw(Canvas canvas, float[] v, Paint paint, float left, float top, float right,
                      float bottom, float min, float max) {
        if (v.length < 2) return;
        float width = (right - left) * zoom;
        float start = left - (width - (right - left)) * offset;
        float step = width / (v.length - 1);
        // Draw at most about two points per pixel; long recordings would otherwise stall.
        int[] shown = GraphMath.thin(v, (int) (width * 2));
        path.reset();
        for (int k = 0; k < shown.length; k++) {
            int i = shown[k];
            float x = start + i * step;
            float y = top + (1f - (v[i] - min) / (max - min)) * (bottom - top);
            if (k == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        canvas.drawPath(path, paint);
    }
}
