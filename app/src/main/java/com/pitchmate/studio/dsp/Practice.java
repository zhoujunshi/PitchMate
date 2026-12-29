package com.pitchmate.studio.dsp;

import java.util.Locale;

public final class Practice {
    public enum Source {
        PLAYBACK("跟随原曲"), LOCAL("本地对照"), FIXED("固定音"), FREE("自由练习");
        public final String label;
        Source(String label) { this.label = label; }
    }

    public final Profile profile;
    public final Source source;
    public final int midi, delayMs, tolerance;
    public final boolean fold;
    private static final String[] NAMES = {"C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"};

    public Practice(Profile profile, Source source, int midi, int delayMs, int tolerance, boolean fold) {
        this.profile = profile;
        this.source = source;
        this.midi = Math.min(profile.top, Math.max(profile.bottom, midi));
        this.delayMs = Math.min(600, Math.max(0, delayMs));
        this.tolerance = Math.min(50, Math.max(10, tolerance));
        this.fold = fold && usesSong();
    }

    public boolean usesSong() { return source == Source.PLAYBACK || source == Source.LOCAL; }

    public String reference() {
        return source == Source.FIXED ? "固定音 · " + name(midi) : source.label;
    }

    public static double hz(double midi) { return 440 * Math.pow(2, (midi - 69) / 12.0); }
    public static double midi(double hz) { return 69 + 12 * Math.log(hz / 440) / Math.log(2); }
    public static String name(int midi) { return NAMES[midi % 12] + (midi / 12 - 1); }
    public static String note(double hz) { return hz > 0 ? name((int) Math.round(midi(hz))) : "--"; }
    public static double cents(double hz, double reference, boolean fold) {
        double diff = 100 * (midi(hz) - midi(reference));
        return fold ? Math.IEEEremainder(diff, 1200) : diff;
    }

    public static String duration(long seconds) {
        return String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60);
    }
}
