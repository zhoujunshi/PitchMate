package com.pitchmate.studio.dsp;

import static com.pitchmate.studio.dsp.PitchDetector.*;

/** Session-only reference, built from downmixed PCM at the decoder's sample rate. */
public final class GuideBuffer {
    public static final int MAX_MS = 15 * 60 * 1000;
    private final float[] frames = new float[MAX_MS / STEP_MS];
    private final PitchDetector detector = new PitchDetector(Profile.VOCAL, true);
    private final short[] block = new short[STEP];
    private int size, phase, count;

    public void append(short mono, int rate) {
        if (rate < 8000 || rate > 192000) throw new IllegalArgumentException("无效采样率");
        phase += RATE;
        while (phase >= rate) {
            phase -= rate;
            block[size++] = mono;
            if (size == STEP) {
                if (count == frames.length) throw new IllegalArgumentException("超过 15 分钟");
                frames[count++] = (float) detector.detect(block);
                size = 0;
            }
        }
    }

    public long duration() { return (long) count * STEP_MS; }

    public double at(long positionMs, long stamp, float speed, long now) {
        if (positionMs < 0 || stamp <= 0 || speed <= 0 || !Float.isFinite(speed)) return 0;
        long position = positionMs + Math.round((now - stamp) * (double) speed);
        if (position < 0 || position >= duration()) return 0;
        return frames[(int) (position / STEP_MS)];
    }
}
