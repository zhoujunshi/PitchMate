package com.pitchmate.studio;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import com.pitchmate.studio.dsp.Coach;
import com.pitchmate.studio.dsp.Practice;
import java.util.Locale;

final class Meter extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Typeface face = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private final float d;
    private String note = "", hz = "", status = "";
    private double error = Double.NaN;
    private int tolerance, tint;

    Meter(Context context) {
        super(context);
        d = getResources().getDisplayMetrics().density;
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setTextAlign(Paint.Align.CENTER);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    void configure(Practice practice) {
        tolerance = practice.source == Practice.Source.FREE ? 0 : practice.tolerance;
        show(null, "正在准备");
    }

    void show(Coach.Frame frame, String state) {
        error = frame == null ? Double.NaN : frame.error;
        note = frame != null && frame.hz > 0 ? Practice.note(frame.hz) : "";
        hz = note.isEmpty() ? "" : String.format(Locale.ROOT, "%.1f Hz", frame.hz);
        tint = Double.isNaN(error) ? Ui.SUB : frame.state == Coach.State.HIGH || frame.state == Coach.State.LOW ? Ui.RUST : Ui.GREEN;
        status = state;
        setContentDescription(state + " " + note + " " + hz);
        invalidate();
    }

    private void label(Canvas c, String text, float x, float y, int size, int color, Typeface weight) {
        p.setTypeface(weight);
        p.setTextSize(Math.max(size, 12 * d / Math.min(d, getHeight() / 202f)));
        p.setColor(color);
        c.drawText(text, x, y, p);
    }

    @Override protected void onDraw(Canvas c) {
        float scale = Math.min(d, getHeight() / 202f);
        c.translate(getWidth() / 2f, getHeight() / 2f);
        c.scale(scale, scale);
        if (note.isEmpty()) {
            p.setColor(Ui.GREEN);
            p.setStrokeWidth(6);
            for (int i = -2; i <= 2; i++) {
                float h = 19 - 8 * Math.abs(i);
                c.drawLine(i * 10 + h * .2f, -64 - h, i * 10 - h * .2f, -64 + h, p);
            }
            label(c, status, 0, -1, 23, Ui.INK, Typeface.DEFAULT_BOLD);
        } else {
            label(c, note, 0, -34, 68, Ui.INK, Typeface.DEFAULT_BOLD);
            label(c, hz, 0, -8, 16, Ui.SUB, face);
            label(c, status, 0, 20, 18, tint, Typeface.DEFAULT_BOLD);
        }

        // Each tick spans 5 cents; keep the numeric readout unbounded for larger errors.
        float half = getWidth() / (2 * scale) - 18;
        float zone = half * tolerance / 100f;
        p.setColor(Ui.MINT);
        if (zone > 0) c.drawRoundRect(-zone, 39, zone, 73, 5, 5, p);
        for (int i = -20; i <= 20; i++) {
            boolean major = i % 5 == 0;
            p.setColor(Math.abs(i) * 5 <= tolerance ? Ui.GREEN : major ? Ui.SUB : 0xFF62676E);
            p.setStrokeWidth(major ? 2.6f : 1.6f);
            float x = half * i / 20, y = major ? 9 : 4;
            c.drawLine(x, 56 - y, x, 56 + y, p);
        }
        if (!Double.isNaN(error)) {
            float x = half * (float) Math.max(-1, Math.min(1, error / 100));
            p.setColor(Ui.BG);
            p.setStrokeWidth(7);
            c.drawLine(x, 37, x, 76, p);
            p.setColor(tint);
            p.setStrokeWidth(4);
            c.drawLine(x, 37, x, 76, p);
            c.drawCircle(x, 37, 4, p);
        }
        label(c, "偏低", -half, 96, 13, Ui.SUB, face);
        label(c, "0", 0, 96, 13, Ui.GREEN, face);
        label(c, "偏高", half, 96, 13, Ui.SUB, face);
    }
}

final class Trace extends View {
    private static final int N = 125;
    private final double[] mic = new double[N], ref = new double[N];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;
    private final Path path = new Path();
    private int next;
    private double center = 60;

    Trace(Context context) {
        super(context);
        d = getResources().getDisplayMetrics().density;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
    }

    void clear() {
        java.util.Arrays.fill(mic, 0);
        java.util.Arrays.fill(ref, 0);
        invalidate();
    }

    void add(Coach.Frame f, boolean fold) {
        ref[next] = f.target > 0 ? Practice.midi(f.target) : 0;
        mic[next] = f.hz > 0 ? Practice.midi(f.hz) : 0;
        if (fold && ref[next] > 0 && mic[next] > 0) mic[next] = ref[next] + f.error / 100;
        next = (next + 1) % N;
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        paint.setStrokeWidth(.65f * d);
        for (int i = 0; i <= 4; i++) {
            paint.setColor(i == 2 ? 0xFF414348 : Ui.LINE);
            c.drawLine(0, h * i / 4, w, h * i / 4, paint);
        }
        paint.setColor(0xFF25272B);
        for (int i = 1; i < 10; i++) {
            c.drawLine(w * i / 10, 0, w * i / 10, h, paint);
        }
        double lo = 200, hi = 0;
        for (int i = 0; i < N; i++) {
            if (mic[i] > 0) { lo = Math.min(lo, mic[i]); hi = Math.max(hi, mic[i]); }
            if (ref[i] > 0) { lo = Math.min(lo, ref[i]); hi = Math.max(hi, ref[i]); }
        }
        if (hi == 0) return;
        center = (hi + lo) / 2;
        double unit = h * 0.8 / Math.max(4, hi - lo);
        plot(c, ref, Ui.ORANGE, unit, 2);
        plot(c, mic, Ui.GREEN, unit, 2.8f);
    }

    private void plot(Canvas c, double[] values, int color, double unit, float thickness) {
        paint.setColor(color);
        paint.setStrokeWidth(d * thickness);
        path.rewind();
        double previous = 0;
        for (int i = 0; i < N; i++) {
            double value = values[(next + i) % N];
            if (value != 0) {
                float x = i * (getWidth() - 8 * d) / (N - 1) + 4 * d;
                float y = (float) (getHeight() / 2.0 - (value - center) * unit);
                if (previous == 0 || Math.abs(value - previous) > 7) path.moveTo(x, y);
                else path.lineTo(x, y);
                if (i == N - 1) c.drawCircle(x, y, 2 * d, paint);
            }
            previous = value;
        }
        c.drawPath(path, paint);
    }
}

final class ColorUtils {
    static int mix(int a, int b, float t) {
        return Color.rgb((int) (Color.red(a) * (1 - t) + Color.red(b) * t),
                (int) (Color.green(a) * (1 - t) + Color.green(b) * t),
                (int) (Color.blue(a) * (1 - t) + Color.blue(b) * t));
    }
}
