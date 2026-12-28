package com.sensolab.devicemonitor;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.util.DisplayMetrics;
import android.view.View;
import com.google.android.material.color.MaterialColors;

/**
 * A ruler at physical size: centimetres down the left edge, inches down the right. Screens
 * report their density only roughly, so {@link #setCorrection} lets the user match it to a
 * real ruler.
 */
public class RulerView extends View {

    private final Paint tick = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float correction = 1f;

    public RulerView(Context c, AttributeSet a) {
        super(c, a);
        DisplayMetrics dm = getResources().getDisplayMetrics();
        tick.setStrokeWidth(dm.density);
        tick.setColor(MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface));
        text.setColor(tick.getColor());
        text.setTextSize(14 * dm.scaledDensity);
    }

    public void setCorrection(float factor) {
        correction = factor;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float density = getResources().getDisplayMetrics().density;
        float pxPerInch = getResources().getDisplayMetrics().ydpi * correction;
        float pxPerMm = pxPerInch / 25.4f;
        float unit = 8 * density;
        for (int mm = 0; mm * pxPerMm <= getHeight(); mm++) {
            float y = mm * pxPerMm;
            float length = unit * (mm % 10 == 0 ? 4 : mm % 5 == 0 ? 3 : 2);
            canvas.drawLine(0, y, length, y, tick);
            if (mm % 10 == 0 && mm > 0) {
                canvas.drawText(String.valueOf(mm / 10), length + 4 * density, y + text.getTextSize() / 3f, text);
            }
        }
        float pxPerSixteenth = pxPerInch / 16f;
        for (int n = 0; n * pxPerSixteenth <= getHeight(); n++) {
            float y = n * pxPerSixteenth;
            float length = unit * (n % 16 == 0 ? 4 : n % 8 == 0 ? 3 : n % 4 == 0 ? 2 : 1);
            canvas.drawLine(getWidth() - length, y, getWidth(), y, tick);
            if (n % 16 == 0 && n > 0) {
                String label = n / 16 + " in";
                canvas.drawText(label, getWidth() - length - 4 * density - text.measureText(label),
                        y + text.getTextSize() / 3f, text);
            }
        }
    }
}
