package com.pitchmate.studio.dsp;

import static com.pitchmate.studio.dsp.Practice.Source.*;

public final class Coach {
    public enum State { WAIT_MUSIC, UNCLEAR, LISTEN, LOW, HIGH, GOOD, FREE_NOTE }

    public static final class Frame {
        public final State state;
        public final double hz, target, error, level;
        public final String tip;
        public final int voiced, scored, good, high, low;
        public final double meanError;

        private Frame(Coach c, State state, double hz, double target, double error, double level, String tip) {
            this.state = state;
            this.hz = hz;
            this.target = target;
            this.error = error;
            this.level = level;
            this.tip = tip;
            voiced = c.voiced;
            scored = c.scored;
            good = c.good;
            high = c.high;
            low = c.low;
            meanError = scored == 0 ? Double.NaN : c.totalError / scored;
        }

        public String rate() { return scored < 13 ? "--" : Math.round(100.0 * good / scored) + "%"; }
    }

    private final Practice practice;
    private final long[] times = new long[24];
    private final double[] pitches = new double[24];
    private int next, voiced, scored, good, low, high, run, jitterCount, stablePairs;
    private long soundUntil;
    private double totalError, lastHz, lastTarget;
    private State lastState;
    private String feedback;

    public Coach(Practice practice) {
        this.practice = practice;
        this.feedback = practice.profile.warmup;
        java.util.Arrays.fill(times, -10000);
    }

    public synchronized void reference(long ms, double hz, double level) {
        times[next] = ms;
        pitches[next] = hz;
        next = (next + 1) % times.length;
        if (level > 0.0006) soundUntil = ms + 600;
    }

    private double target(long ms, double hz) {
        if (practice.source == FREE) return hz == 0 ? 0 : Practice.hz(Math.round(Practice.midi(hz)));
        if (practice.source == FIXED) return Practice.hz(practice.midi);
        long nearest = 61;
        double target = 0;
        for (int i = 0; i < times.length; i++) {
            long diff = Math.abs(times[i] - (ms - practice.delayMs));
            if (diff < nearest) { nearest = diff; target = pitches[i]; }
        }
        return target;
    }

    public synchronized Frame input(long ms, double hz, double level) {
        double target = target(ms, hz);
        double error = hz > 0 && target > 0 ? Practice.cents(hz, target, practice.fold) : Double.NaN;
        if (hz > 0) voiced++;
        State state;
        if (target == 0 && practice.usesSong()) {
            state = ms < soundUntil ? State.UNCLEAR : State.WAIT_MUSIC;
        } else if (hz == 0) {
            state = State.LISTEN;
        } else if (practice.source == FREE) {
            state = State.FREE_NOTE;
        } else {
            scored++;
            totalError += Math.abs(error);
            if (error > practice.tolerance) { high++; state = State.HIGH; }
            else if (error < -practice.tolerance) { low++; state = State.LOW; }
            else { good++; state = State.GOOD; }
        }
        boolean sameNote = target > 0 && lastTarget > 0 && Math.abs(Practice.cents(target, lastTarget, false)) < 50;
        if (sameNote && hz > 0 && lastHz > 0) {
            double motion = Math.abs(Practice.cents(hz, lastHz, false));
            if (motion < 90) {
                stablePairs++;
                if (motion > 22) jitterCount++;
            }
        }
        lastHz = hz;
        lastTarget = target;
        run = lastState == state ? run + 1 : 1;
        lastState = state;
        Profile p = practice.profile;
        if (run == 8 || run == 25) {
            feedback = switch (state) {
                case HIGH -> p.high;
                case LOW -> p.low;
                case GOOD -> "音高已对准。" + p.steady;
                case FREE_NOTE -> p.steady;
                default -> p.warmup;
            };
        }
        String advice = switch (state) {
            case WAIT_MUSIC -> practice.source == LOCAL ? "等待同一首歌曲的播放进度，当前不计分。" : run < 65 ? "等待播放音频，当前不计分。" : "未收到音乐。请确认正在播放；若播放器限制采集，可改用本地对照。";
            case UNCLEAR -> "原曲主音不够清晰，暂不评分。等主旋律突出后再跟进。";
            case LISTEN -> p.warmup;
            default -> feedback;
        };
        return new Frame(this, state, hz, target, error, level, advice);
    }

    public synchronized String summary() {
        Profile p = practice.profile;
        if (voiced < 13) return "有效输入太短。靠近麦克风，试着保持一个持续的单音。";
        if (practice.source != FREE && scored < 13) return "可对照的片段不足，未计算命中率。可以换一段主音清晰的音乐或改练固定音。";
        if (high > scored * 0.25 && high > low * 1.4) return "本次偏高较多。" + p.high;
        if (low > scored * 0.25 && low > high * 1.4) return "本次偏低较多。" + p.low;
        if (stablePairs >= 15 && jitterCount > stablePairs * 0.2) return "持续音的波动较大。" + p.steady;
        if (practice.source == FREE) return "自由练习仅参照最近的十二平均律音，不评原曲。" + p.steady;
        return good >= scored * 0.8 ? "多数片段已对准。" + p.steady : "偏高和偏低交替出现。" + p.warmup;
    }
}
