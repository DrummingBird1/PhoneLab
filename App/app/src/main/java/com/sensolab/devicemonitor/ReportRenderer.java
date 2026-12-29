package com.sensolab.devicemonitor;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.os.Build;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextDirectionHeuristics;
import android.text.TextPaint;
import android.view.View;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.text.DateFormat;
import java.util.Date;

/** Draws the device-check report once, to be saved as a picture or as a one-page PDF. */
final class ReportRenderer {
    private ReportRenderer() {}

    private static final int WIDTH = 595, MARGIN = 36; // A4 width in points
    private static final int PNG_SCALE = 2;

    static File png(Context c) throws IOException {
        int height = draw(c, new Canvas());
        Bitmap bitmap = Bitmap.createBitmap(WIDTH * PNG_SCALE, height * PNG_SCALE, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.scale(PNG_SCALE, PNG_SCALE);
        draw(c, canvas);
        File file = target(c, "png");
        try (OutputStream out = new FileOutputStream(file)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        } finally {
            bitmap.recycle();
        }
        return file;
    }

    static File pdf(Context c) throws IOException {
        int height = draw(c, new Canvas());
        PdfDocument document = new PdfDocument();
        try {
            PdfDocument.Page page = document.startPage(
                    new PdfDocument.PageInfo.Builder(WIDTH, Math.max(height, 842), 1).create());
            draw(c, page.getCanvas());
            document.finishPage(page);
            File file = target(c, "pdf");
            try (OutputStream out = new FileOutputStream(file)) {
                document.writeTo(out);
            }
            return file;
        } finally {
            document.close();
        }
    }

    private static File target(Context c, String extension) throws IOException {
        File dir = Recordings.dir(c);
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Cannot create " + dir);
        return new File(dir, "Senstrument_Report." + extension);
    }

    /** Draws onto {@code canvas} and returns the height used. */
    private static int draw(Context c, Canvas canvas) {
        boolean rtl = c.getResources().getConfiguration().getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
        canvas.drawColor(Color.WHITE);
        TextPaint title = paint(22, Color.BLACK, true);
        TextPaint body = paint(11, Color.DKGRAY, false);
        TextPaint row = paint(12, Color.BLACK, false);
        int y = MARGIN;
        y += text(canvas, c.getString(R.string.diag_report_title), title, y, Layout.Alignment.ALIGN_NORMAL, rtl);

        int pass = 0, fail = 0, skipped = 0, notRun = 0;
        for (DiagTest t : DiagTest.values()) {
            DiagnosticsStore.Result r = DiagnosticsStore.result(c, t);
            if (r == DiagnosticsStore.Result.PASS) pass++;
            else if (r == DiagnosticsStore.Result.FAIL) fail++;
            else if (r == DiagnosticsStore.Result.SKIPPED) skipped++;
            else notRun++;
        }
        long last = DiagnosticsStore.lastRunMs(c);
        StringBuilder head = new StringBuilder(Build.MANUFACTURER).append(' ').append(Build.MODEL)
                .append(" · Android ").append(Build.VERSION.RELEASE);
        if (last > 0) {
            head.append('\n').append(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                    .format(new Date(last)));
        }
        // The used-phone check lists the battery with its other measurements below.
        if (DiagnosticsStore.deviceSummary(c).isEmpty()) {
            head.append('\n').append(DiagnosticsReport.batteryNote(c, BatteryInfo.read(c)));
        }
        y += 6 + text(canvas, head.toString(), body, y + 6, Layout.Alignment.ALIGN_NORMAL, rtl);

        int score = DiagHistory.score(pass, fail);
        y += 10;
        if (score >= 0) {
            y += text(canvas, c.getString(R.string.diag_score, score, pass, pass + fail),
                    paint(18, Color.rgb(0, 107, 94), true), y, Layout.Alignment.ALIGN_NORMAL, rtl) + 4;
            y += text(canvas, c.getString(R.string.diag_summary, pass, fail, skipped, notRun),
                    body, y, Layout.Alignment.ALIGN_NORMAL, rtl) + 10;
        }

        Paint line = new Paint();
        line.setColor(Color.LTGRAY);
        String device = DiagnosticsStore.deviceSummary(c);
        if (!device.isEmpty()) {
            canvas.drawLine(MARGIN, y, WIDTH - MARGIN, y, line);
            y += 6;
            y += text(canvas, device, row, y, Layout.Alignment.ALIGN_NORMAL, rtl) + 8;
        }
        for (DiagTest t : DiagTest.values()) {
            DiagnosticsStore.Result r = DiagnosticsStore.result(c, t);
            if (r == DiagnosticsStore.Result.NOT_RUN) continue;
            canvas.drawLine(MARGIN, y, WIDTH - MARGIN, y, line);
            y += 5;
            int h = text(canvas, c.getString(t.title), row, y, Layout.Alignment.ALIGN_NORMAL, rtl);
            int color = r == DiagnosticsStore.Result.PASS ? Color.rgb(30, 122, 68)
                    : r == DiagnosticsStore.Result.FAIL ? Color.rgb(186, 26, 26) : Color.GRAY;
            text(canvas, c.getString(r.label), paint(12, color, true), y, Layout.Alignment.ALIGN_OPPOSITE, rtl);
            y += h;
            String note = DiagnosticsStore.note(c, t);
            if (!note.isEmpty()) y += text(canvas, note, body, y, Layout.Alignment.ALIGN_NORMAL, rtl);
            y += 5;
        }
        y += 14 + text(canvas, c.getString(R.string.diag_report_footer, BuildConfig.VERSION_NAME),
                body, y + 14, Layout.Alignment.ALIGN_NORMAL, rtl);
        return y + MARGIN;
    }

    private static TextPaint paint(int size, int color, boolean bold) {
        TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        p.setTextSize(size);
        p.setColor(color);
        if (bold) p.setTypeface(Typeface.DEFAULT_BOLD);
        return p;
    }

    private static int text(Canvas canvas, String s, TextPaint paint, int y, Layout.Alignment align, boolean rtl) {
        StaticLayout layout = StaticLayout.Builder.obtain(s, 0, s.length(), paint, WIDTH - 2 * MARGIN)
                .setAlignment(align)
                .setTextDirection(rtl ? TextDirectionHeuristics.RTL : TextDirectionHeuristics.LTR)
                .build();
        canvas.save();
        canvas.translate(MARGIN, y);
        layout.draw(canvas);
        canvas.restore();
        return layout.getHeight();
    }
}
