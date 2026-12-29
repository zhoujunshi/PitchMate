package com.pitchmate.studio.dsp;

import org.apache.commons.math3.transform.DftNormalization;
import org.apache.commons.math3.transform.FastFourierTransformer;
import org.apache.commons.math3.transform.TransformType;

/** One instance per input. No allocations proportional to the length of the session. */
public final class PitchDetector {
    public static final int RATE = 48000, STEP = 1920, STEP_MS = 40;
    private static final int DECIMATE = 4, SAMPLE_RATE = RATE / DECIMATE;
    private static final int WINDOW = 1024, HOP = STEP / DECIMATE, FFT = 4096;
    private static final double BIN = SAMPLE_RATE / (double) FFT;
    private final boolean playback;
    private final double minHz, maxHz;
    private final double[] samples = new double[WINDOW], hann = new double[WINDOW];
    private final double[][] fft = new double[2][FFT];
    private final double[] energy = new double[WINDOW + 1], nsdf = new double[WINDOW];
    private final double[] power = new double[FFT / 2], scores = new double[FFT / 2];
    private int filled;
    private double level, lastPeak, dc, lowPass;

    public PitchDetector(Profile profile, boolean playback) {
        this.playback = playback;
        minHz = playback ? 78 : Practice.hz(profile.bottom - 2);
        maxHz = playback ? 1250 : Practice.hz(profile.top + 2);
        for (int i = 0; i < WINDOW; i++) hann[i] = 0.5 - 0.5 * Math.cos(2 * Math.PI * i / (WINDOW - 1));
    }

    public double level() { return level; }

    /** Exactly STEP mono 16-bit PCM frames. Zero denotes missing/ambiguous pitch. */
    public double detect(short[] pcm) {
        System.arraycopy(samples, HOP, samples, 0, WINDOW - HOP);
        double rms = 0;
        for (int i = 0; i < HOP; i++) {
            double sample = 0;
            for (int k = 0; k < DECIMATE; k++) {
                double x = pcm[i * DECIMATE + k] / 32768.0;
                dc += 0.007 * (x - dc);
                lowPass += 0.42 * (x - dc - lowPass);
                sample += lowPass;
            }
            sample /= DECIMATE;
            samples[WINDOW - HOP + i] = sample;
            rms += sample * sample;
        }
        filled = Math.min(WINDOW, filled + HOP);
        level = Math.sqrt(rms / HOP);
        if (filled < WINDOW || level < (playback ? 0.0006 : 0.003)) {
            lastPeak = 0;
            return 0;
        }
        for (int i = 0; i < WINDOW; i++) {
            double x = samples[i];
            fft[0][i] = playback ? x * hann[i] : x;
            energy[i + 1] = energy[i] + x * x;
        }
        java.util.Arrays.fill(fft[0], WINDOW, FFT, 0);
        java.util.Arrays.fill(fft[1], 0);
        FastFourierTransformer.transformInPlace(fft, DftNormalization.STANDARD, TransformType.FORWARD);
        return playback ? melody() : monophonic();
    }

    private double monophonic() {
        // McLeod's normalized square difference via FFT autocorrelation.
        for (int i = 0; i < FFT; i++) {
            fft[0][i] = fft[0][i] * fft[0][i] + fft[1][i] * fft[1][i];
            fft[1][i] = 0;
        }
        FastFourierTransformer.transformInPlace(fft, DftNormalization.STANDARD, TransformType.INVERSE);
        int limit = (int) Math.ceil(SAMPLE_RATE / minHz);
        double best = 0;
        boolean crossed = false;
        int first = 0;
        for (int lag = 0; lag <= limit + 1; lag++) {
            nsdf[lag] = 2 * fft[0][lag] / (energy[WINDOW - lag] + energy[WINDOW] - energy[lag] + 1e-15);
            if (!crossed && nsdf[lag] <= 0) { crossed = true; first = lag; }
            if (crossed) best = Math.max(best, nsdf[lag]);
        }
        if (best < 0.72) return 0;
        for (int i = first + 1; i <= limit; i++) {
            if (nsdf[i] < best * 0.9 || nsdf[i] <= nsdf[i - 1] || nsdf[i] < nsdf[i + 1]) continue;
            double period = i + interpolate(nsdf, i);
            // Very short periods have few samples; refine over several whole cycles.
            if (period < 20) {
                int cycles = (int) Math.round(30 / period);
                int j = (int) Math.round(period * cycles);
                if (j < limit && nsdf[j] >= best * 0.8 && nsdf[j] >= nsdf[j - 1] && nsdf[j] >= nsdf[j + 1]) {
                    period = (j + interpolate(nsdf, j)) / cycles;
                }
            }
            double hz = SAMPLE_RATE / period;
            return hz < minHz || hz > maxHz ? 0 : hz;
        }
        return 0;
    }

    private double melody() {
        // Estimate a dominant harmonic series, not an isolated vocal stem. Abstain on competing peaks.
        double total = 0;
        int first = (int) Math.ceil(minHz / BIN), end = (int) (maxHz / BIN);
        for (int i = 0; i < power.length; i++) {
            power[i] = fft[0][i] * fft[0][i] + fft[1][i] * fft[1][i];
            if (i >= first) total += power[i];
        }
        int winner = 0;
        double best = 0;
        for (int i = first; i <= end; i++) {
            scores[i] = 0;
            if (power[i] < total * 0.005 || power[i] < power[i - 1] || power[i] <= power[i + 1]) continue;
            double bin = i + interpolate(power, i);
            double score = Math.sqrt(power[i]);
            for (int h = 2; h <= 6; h++) {
                int k = (int) Math.round(h * bin);
                if (k + 2 >= power.length) break;
                double local = Math.max(power[k], Math.max(power[k - 1], power[k + 1]));
                score += Math.sqrt(local / h);
            }
            if (bin * BIN < 125) score *= 0.72;
            if (Math.abs(lastPeak - bin) < bin * 0.04) score *= 1.10;
            scores[i] = score;
            if (score > best) { best = score; winner = i; }
        }
        if (winner == 0 || best * best < total * 0.047) return lastPeak = 0;
        double bin = winner + interpolate(power, winner);
        for (int i = first; i <= end; i++) {
            if (i == winner || scores[i] < best * 0.80) continue;
            double ratio = (i + interpolate(power, i)) / bin;
            if (ratio < 1.9 || Math.abs(ratio - Math.rint(ratio)) > 0.035) return lastPeak = 0;
        }
        boolean stable = lastPeak > 0 && Math.abs(Practice.cents(bin, lastPeak, false)) < 85;
        lastPeak = bin;
        return stable ? bin * BIN : 0;
    }

    private static double interpolate(double[] values, int i) {
        double denominator = values[i - 1] - 2 * values[i] + values[i + 1];
        return Math.abs(denominator) < 1e-15 ? 0 : 0.5 * (values[i - 1] - values[i + 1]) / denominator;
    }
}
