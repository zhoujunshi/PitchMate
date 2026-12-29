package com.pitchmate.studio.dsp;

import org.junit.Test;
import java.util.Random;
import static org.junit.Assert.*;
import static com.pitchmate.studio.dsp.Practice.*;
import static com.pitchmate.studio.dsp.Practice.Source.*;
import static com.pitchmate.studio.dsp.Profile.*;
import static com.pitchmate.studio.dsp.Coach.State.*;
import static com.pitchmate.studio.dsp.PitchDetector.*;

public class AudioTest {
    private double tone(Profile p, boolean playback, double f, double other, double mix) {
        PitchDetector d = new PitchDetector(p, playback);
        short[] block = new short[STEP];
        double pitch = 0;
        for (int t = 0; t < 8; t++) {
            for (int i = 0; i < STEP; i++) {
                double phase = 2 * Math.PI * (t * STEP + i) / RATE;
                block[i] = (short) (11000 * (Math.sin(f * phase) + mix * Math.sin(other * phase)));
            }
            pitch = d.detect(block);
        }
        return pitch;
    }

    @Test public void tracksVoiceAndInstrumentRanges() {
        for (Profile p : Profile.values()) {
            for (int m = p.bottom; m <= p.top; m += 3) {
                double f = hz(m);
                double result = tone(p, false, f, f * 2, 0.3);
                assertEquals(p + " " + name(m), 0.0, cents(result, f, false), 6);
            }
        }
    }

    @Test public void dominantToneWithQuietAccompaniment() {
        for (double f : new double[]{110, 196, 261.63, 329.63, 440, 880}) {
            assertEquals(0.0, cents(tone(VOCAL, true, f, 146.83, 0.22), f, false), 5);
        }
    }

    @Test public void noGuessForCompetingPitches() {
        assertEquals(0, tone(VOCAL, true, 220, 330, 1), 0);
    }

    @Test public void noiseAndSilenceUnscored() {
        Random r = new Random(13);
        for (boolean reference : new boolean[]{true, false}) {
            PitchDetector d = new PitchDetector(VOCAL, reference);
            short[] block = new short[STEP];
            for (int i = 0; i < 6; i++) assertEquals(0, d.detect(block), 0);
            for (int i = 0; i < 25; i++) {
                for (int n = 0; n < STEP; n++) block[n] = (short) r.nextInt(30000);
                assertEquals(0, d.detect(block), 0);
            }
        }
    }

    @Test public void timeAlignmentAndDropout() {
        Coach c = new Coach(new Practice(VOCAL, PLAYBACK, 60, 160, 35, true));
        c.reference(1000, 440, 0.2);
        c.reference(1040, 330, 0.2);
        assertEquals(GOOD, c.input(1162, 220, 0.2).state);
        assertEquals(HIGH, c.input(1199, 360, 0.2).state);
        assertEquals(UNCLEAR, c.input(1290, 330, 0.2).state);
        assertEquals(WAIT_MUSIC, c.input(2500, 330, 0.2).state);
        assertEquals(2, c.input(2600, 0, 0).scored);
    }

    @Test public void adviceAndOctaves() {
        for (Profile p : Profile.values()) {
            Coach c = new Coach(new Practice(p, FIXED, 69, 0, p.tolerance, true));
            assertEquals(LOW, c.input(0, 220, 1).state);
            for (int i = 1; i < 20; i++) c.input(i * 40, 470, 0.3);
            assertTrue(c.summary().contains(p.high));
            assertEquals("5%", c.input(800, 440, 1).rate());
        }
    }

    @Test public void freeModeNeverScoresAgainstSong() {
        Coach c = new Coach(new Practice(VOCAL, FREE, 60, 0, 30, false));
        for (int i = 0; i < 20; i++) assertEquals(0, c.input(i * 40, 442, 0.3).scored);
        assertEquals("A4", note(442));
        assertTrue(c.summary().contains("自由"));
    }

    @Test public void localClockResamplingAndBounds() {
        GuideBuffer guide = new GuideBuffer();
        for (int n = 0; n < 44100; n++) guide.append((short) (Math.sin(2 * Math.PI * n * 440 / 44100) * 13000), 44100);
        assertEquals(1000, guide.duration());
        assertEquals(440, guide.at(100, 1000, 1, 1500), 1);
        assertEquals(0, guide.at(0, 1000, 0, 1550), 0);
        assertEquals(0, guide.at(990, 1000, 1, 1010), 0);
        assertEquals(0, guide.at(-1, 1000, 1, 1300), 0);
        assertEquals(0, guide.at(100, 1000, 2, 1500), 0);
    }

    @Test public void localReferenceStopsAfterPlaybackGap() {
        Coach c = new Coach(new Practice(VOCAL, LOCAL, 60, 0, 35, true));
        c.reference(9000, 440, 1);
        assertEquals(GOOD, c.input(9000, 220, 1).state);
        c.reference(9040, 0, 0);
        assertEquals(1, c.input(9040, 220, 1).scored);
        assertEquals(WAIT_MUSIC, c.input(10000, 220, 1).state);
    }

    @Test public void continuousPcmToCoaching() {
        Coach c = new Coach(new Practice(VOCAL, PLAYBACK, 60, 160, 35, true));
        PitchDetector vocal = new PitchDetector(VOCAL, false), mix = new PitchDetector(VOCAL, true);
        short[] mic = new short[STEP], media = new short[STEP];
        Coach.Frame f = null;
        for (int k = 0; k < 100; k++) {
            for (int i = 0; i < STEP; i++) {
                double t = (k * STEP + i) * 2.0 * Math.PI / RATE;
                mic[i] = (short) (10000 * Math.sin((k < 40 ? 220 : 210) * t));
                media[i] = (short) (12000 * Math.sin(440 * t) + 2700 * Math.sin(146.83 * t));
            }
            c.reference(k * 40, mix.detect(media), mix.level());
            f = c.input(k * 40, vocal.detect(mic), vocal.level());
            if (k == 39) assertEquals("100%", f.rate());
        }
        assertEquals(LOW, f.state);
        assertEquals(-80.5, f.error, 2);
        assertTrue(f.tip.contains(VOCAL.low));
    }
}
