package com.pitchmate.studio;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.BitmapDrawable;
import android.view.View;
import android.view.animation.LinearInterpolator;
import com.pitchmate.studio.dsp.Profile;

/** The reflection stays fixed while the printed label turns with playback. */
final class Turntable extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final BitmapDrawable disc;
    private final Typeface type = Typeface.create("sans-serif-black", Typeface.ITALIC);
    private final Path[] waves = new Path[32];
    private final ValueAnimator spin = ValueAnimator.ofFloat(0, 360);
    private int accent = Ui.GREEN;
    private boolean playing, visible;
    private float angle;

    Turntable(Context context) {
        super(context);
        disc = (BitmapDrawable) context.getDrawable(R.drawable.vinyl).mutate();
        disc.setMipMap(true);
        disc.setFilterBitmap(true);
        for (int i = 0; i < waves.length; i++) waves[i] = new Path();
        spin.setDuration(14000);
        spin.setRepeatCount(ValueAnimator.INFINITE);
        spin.setInterpolator(new LinearInterpolator());
        spin.addUpdateListener(a -> {
            angle = (float) a.getAnimatedValue();
            invalidate();
        });
    }

    void setProfile(Profile profile) {
        accent = switch (profile) {
            case VOCAL -> Ui.GREEN;
            case GUITAR -> Ui.ORANGE;
            case VIOLIN -> 0xFFCAB3FF;
            case FLUTE -> 0xFF75E6DF;
        };
        angle = 0;
        invalidate();
    }

    void setPlaying(boolean value) {
        playing = value;
        if (playing && visible && ValueAnimator.areAnimatorsEnabled()) {
            if (!spin.isStarted()) spin.start();
            if (spin.isPaused()) spin.resume();
        } else if (spin.isRunning()) spin.pause();
    }

    @Override public void onVisibilityAggregated(boolean shown) {
        super.onVisibilityAggregated(shown);
        visible = shown;
        setPlaying(playing);
    }

    @Override protected void onDetachedFromWindow() {
        spin.cancel();
        super.onDetachedFromWindow();
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        int r = Math.round(Math.min(w * .332f, h * .425f));
        disc.setBounds(-r, -r, r, r);
        float x = w * .5f;
        for (int i = 0; i < waves.length; i++) {
            float t = (float) i / (waves.length - 1);
            Path wave = waves[i];
            wave.rewind();
            wave.moveTo(-x, r * (-.32f + .9f * t));
            wave.cubicTo(-x * .63f, r * (-.88f + 1.08f * t), -x * .81f, r * (.87f - 1.62f * t),
                    -r * .55f, r * (.29f - .8f * t));
            wave.moveTo(x, r * (.47f - 1.08f * t));
            wave.cubicTo(x * .79f, r * (.07f - .85f * t), x * .73f, r * (-.64f + 1.37f * t),
                    r * .6f, r * (-.26f + .87f * t));
        }
    }

    @Override protected void onDraw(Canvas c) {
        c.translate(getWidth() / 2f, getHeight() / 2f);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(.65f * getResources().getDisplayMetrics().density);
        for (int i = 0; i < waves.length; i++) {
            float t = (float) i / (waves.length - 1);
            paint.setColor(ColorUtils.mix(accent, 0xFF70DCCD, t));
            paint.setAlpha(210 - 156 * i / waves.length);
            c.drawPath(waves[i], paint);
        }
        disc.draw(c);
        float scale = disc.getBounds().width() / 500f;
        c.scale(scale, scale);
        c.rotate(angle);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(accent);
        c.drawCircle(0, 0, 100, paint);
        paint.setColor(Ui.BG);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(19);
        paint.setTypeface(type);
        c.drawText("PitchMate", 0, -56, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2.8f);
        c.save();
        c.rotate(-21);
        for (int i = -5; i <= 5; i++) {
            float a = 43 - i * i * .36f;
            c.drawOval(i * 8 - a, -37, i * 8 + a, 37, paint);
        }
        c.restore();
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(4);
        for (int i = -2; i <= 2; i++) {
            int y = 9 - 4 * Math.abs(i);
            c.drawLine(i * 6 + y * .2f, 71 - y, i * 6 - y * .2f, 71 + y, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(accent);
        c.drawCircle(0, 0, 12, paint);
        paint.setColor(0xFF0B0C0E);
        c.drawCircle(0, 0, 8, paint);
    }
}
