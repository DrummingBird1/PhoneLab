package com.sensolab.devicemonitor;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;
import com.google.android.material.color.MaterialColors;

/** A compass dial: the card turns under a fixed mark that shows where the top of the phone points. */
public class CompassView extends View {

    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tick = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint letter = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint north = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mark = new Path();
    private final int textColor, northColor;
    private float heading = Float.NaN;

    public CompassView(Context c, AttributeSet a) {
        super(c, a);
        textColor = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface);
        northColor = MaterialColors.getColor(this, androidx.appcompat.R.attr.colorError);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(dp(2));
        ring.setColor(MaterialColors.getColor(this, com.google.android.material.R.attr.colorOutlineVariant));
        tick.setStrokeWidth(dp(1.5f));
        tick.setColor(MaterialColors.getColor(this, com.google.android.material.R.attr.colorOutline));
        letter.setTextAlign(Paint.Align.CENTER);
        letter.setTypeface(Typeface.DEFAULT_BOLD);
        letter.setTextSize(dp(20));
        north.setColor(MaterialColors.getColor(this, androidx.appcompat.R.attr.colorPrimary));
    }

    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }

    /** Degrees clockwise from north, or NaN before the first reading. */
    public void setHeading(float degrees) {
        heading = degrees;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float r = Math.min(cx, cy) - dp(14);
        if (r <= 0) return;
        canvas.drawCircle(cx, cy, r, ring);
        mark.reset();
        mark.moveTo(cx - dp(9), cy - r - dp(13));
        mark.lineTo(cx + dp(9), cy - r - dp(13));
        mark.lineTo(cx, cy - r + dp(4));
        mark.close();
        canvas.drawPath(mark, north);

        float turn = Float.isNaN(heading) ? 0f : heading;
        canvas.save();
        canvas.rotate(-turn, cx, cy);
        for (int deg = 0; deg < 360; deg += 15) {
            float length = deg % 90 == 0 ? dp(14) : dp(7);
            canvas.save();
            canvas.rotate(deg, cx, cy);
            canvas.drawLine(cx, cy - r + dp(6), cx, cy - r + dp(6) + length, tick);
            canvas.restore();
        }
        String[] names = {"N", "E", "S", "W"};
        for (int i = 0; i < 4; i++) {
            canvas.save();
            canvas.rotate(i * 90, cx, cy);
            letter.setColor(i == 0 ? northColor : textColor);
            canvas.drawText(names[i], cx, cy - r + dp(44), letter);
            canvas.restore();
        }
        canvas.restore();
    }
}
