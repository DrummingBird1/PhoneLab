package com.sensolab.devicemonitor;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import com.google.android.material.color.MaterialColors;
import java.util.Locale;

/** A GPS route seen from above, north up, the same scale both ways. No map, no network. */
public class TrackView extends View {

    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final int startColor, endColor;
    private float[] north = new float[0], east = new float[0];

    public TrackView(Context c, AttributeSet a) {
        super(c, a);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(dp(3));
        line.setStrokeJoin(Paint.Join.ROUND);
        line.setColor(MaterialColors.getColor(this, androidx.appcompat.R.attr.colorPrimary));
        startColor = MaterialColors.getColor(this, com.google.android.material.R.attr.colorTertiary);
        endColor = MaterialColors.getColor(this, androidx.appcompat.R.attr.colorError);
        text.setColor(MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurfaceVariant));
        text.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 11,
                getResources().getDisplayMetrics()));
    }

    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }

    /** Metres north and east of the first fix, one pair per point. */
    public void setRoute(float[] northMetres, float[] eastMetres) {
        north = northMetres;
        east = eastMetres;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        int n = Math.min(north.length, east.length);
        if (n < 2) return;
        float minN = north[0], maxN = north[0], minE = east[0], maxE = east[0];
        for (int i = 1; i < n; i++) {
            minN = Math.min(minN, north[i]);
            maxN = Math.max(maxN, north[i]);
            minE = Math.min(minE, east[i]);
            maxE = Math.max(maxE, east[i]);
        }
        float pad = dp(20);
        float width = getWidth() - 2 * pad, height = getHeight() - 2 * pad;
        float span = Math.max(Math.max(maxE - minE, maxN - minN), 10f); // never magnify jitter
        float scale = Math.min(width, height) / span;
        float cx = getWidth() / 2f - (minE + maxE) / 2f * scale;
        float cy = getHeight() / 2f + (minN + maxN) / 2f * scale;
        path.reset();
        for (int i = 0; i < n; i++) {
            float x = cx + east[i] * scale, y = cy - north[i] * scale;
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        canvas.drawPath(path, line);
        dot.setColor(startColor);
        canvas.drawCircle(cx + east[0] * scale, cy - north[0] * scale, dp(6), dot);
        dot.setColor(endColor);
        canvas.drawCircle(cx + east[n - 1] * scale, cy - north[n - 1] * scale, dp(6), dot);
        canvas.drawText(String.format(Locale.US, "N \u2191   %.0f m", span), dp(4), getHeight() - dp(4), text);
    }
}
