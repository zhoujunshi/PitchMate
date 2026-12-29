package com.pitchmate.studio;

import android.Manifest;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.text.LineBreaker;
import android.media.*;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import com.pitchmate.studio.dsp.Coach;
import com.pitchmate.studio.dsp.Practice;
import com.pitchmate.studio.dsp.Practice.Source;
import com.pitchmate.studio.dsp.Profile;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.function.IntFunction;

public final class MainActivity extends Ui {
    private static final int MIC = 10, NOTICES = 11, CAPTURE = 12, AUDIO = 13;
    private final Handler main = new Handler(Looper.getMainLooper());
    private SharedPreferences prefs;
    private Practice config;
    private PracticeService.Live shown;
    private Coach.Frame previous;
    private TextView voice, instrument, title, artist, mode, go, advice, refLabel, target,
            error, rate, rateLabel, legend, timer, adviceTitle;
    private ImageView settings, sourceIcon, liveIcon;
    private LinearLayout segment, track, reference, liveTrack, stats, traceHead;
    private TextView liveTitle, liveSubtitle;
    private View trackGap, traceGap;
    private Turntable turntable;
    private Meter meter;
    private Trace trace;
    private AudioTrack tone;
    private boolean pending;
    private long refreshAt;
    private String guideTitle, guidePlayer;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) {
            guideTitle = state.getString("guideTitle");
            guidePlayer = state.getString("guidePlayer");
        }
        prefs = getSharedPreferences("config", MODE_PRIVATE);
        config = load(Profile.valueOf(prefs.getString("profile", "VOCAL")));
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
        LinearLayout root = line(true);
        root.setBackgroundColor(BG);
        if (Build.VERSION.SDK_INT >= 30) root.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets b = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(b.left, b.top, b.right, b.bottom);
            return insets;
        });
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        int width = getResources().getConfiguration().screenWidthDp > 560 ? 540 : FULL;
        int height = getResources().getConfiguration().screenHeightDp;
        boolean compact = height < 770;
        boolean largeText = getResources().getConfiguration().fontScale > 1.15f;
        int inset = getResources().getConfiguration().screenWidthDp < 360 ? 16 : 23;
        put(root, scroll, width, 0, 1);
        LinearLayout body = line(true);
        scroll.addView(body, new ScrollView.LayoutParams(FULL, WRAP));
        pad(body, inset, 0);
        body.setClipToPadding(false);

        LinearLayout top = line(false);
        put(body, top, FULL, compact ? 58 : 72, 0);
        LinearLayout.LayoutParams bar = (LinearLayout.LayoutParams) top.getLayoutParams();
        bar.leftMargin = -dp(5);
        bar.rightMargin = -dp(10);
        put(top, new ImageView(this), 40, 40, 0).setImageResource(R.drawable.logo);
        gap(top, 5);
        put(top, text("音循", 23, INK, true), 0, WRAP, 1);
        put(top, icon(R.drawable.ic_history, "练习记录", INK, this::history), 48, 48, 0);
        settings = put(top, icon(R.drawable.ic_sliders_horizontal, "练习设置", INK, this::options), 48, 48, 0);

        segment = line(false);
        segment.setBackground(shape(SURFACE, 30));
        pad(segment, 4, 4);
        add(body, segment);
        voice = put(segment, action("人声跟唱", 0, RAISED, INK, () -> select(Profile.VOCAL)), 0, WRAP, 1);
        instrument = put(segment, action("乐器练习", 0, RAISED, INK, this::instruments), 0, WRAP, 1);
        voice.setMinHeight(dp(44));
        instrument.setMinHeight(dp(44));

        int minArtwork = compact ? (largeText ? 104 : 145) : 220;
        turntable = put(body, new Turntable(this), FULL, minArtwork, 1);
        LinearLayout.LayoutParams art = (LinearLayout.LayoutParams) turntable.getLayoutParams();
        art.leftMargin = art.rightMargin = -dp(inset);
        track = line(true);
        track.setGravity(Gravity.CENTER_HORIZONTAL);
        touch(track, Color.TRANSPARENT, 8);
        track.setOnClickListener(v -> player());
        title = single("", 25, INK, true);
        title.setGravity(Gravity.CENTER);
        add(track, title);
        artist = single("", 14, GREEN, false);
        artist.setCompoundDrawablePadding(dp(6));
        artist.setGravity(Gravity.CENTER);
        put(track, artist, WRAP, WRAP, 0);
        artist.setMinHeight(dp(38));
        add(body, track);
        trackGap = put(body, new Space(this), FULL, compact ? 8 : 16, .13f);

        reference = line(false);
        touch(reference, SURFACE, 8);
        reference.setOnClickListener(v -> references());
        pad(reference, 15, 8);
        reference.setMinimumHeight(dp(compact ? 52 : 58));
        sourceIcon = put(reference, icon(R.drawable.ic_headphones, null, INK, null), 21, 21, 0);
        gap(reference, 10);
        put(reference, text("练习参照", 15, INK, true), 0, WRAP, 1);
        mode = put(reference, text("", 15, BODY, false), 0, WRAP, 1.4f);
        mode.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        mode.setCompoundDrawables(null, null, symbol(R.drawable.ic_chevron_down, 17, SUB), null);
        mode.setCompoundDrawablePadding(dp(8));
        add(body, reference);

        buildLive(body, compact);

        LinearLayout coach = line(true);
        coach.setPadding(dp(3), dp(compact ? 14 : 23), dp(3), dp(compact ? 4 : 9));
        LinearLayout label = line(false);
        put(label, icon(R.drawable.ic_sparkles, null, GREEN, null), 19, 19, 0);
        gap(label, 8);
        adviceTitle = put(label, text("跟唱建议", 15, INK, true), 0, WRAP, 1);
        add(coach, label);
        gap(coach, 8);
        advice = text("", 15, BODY, false);
        advice.setBreakStrategy(LineBreaker.BREAK_STRATEGY_BALANCED);
        advice.setLineSpacing(dp(4), 1);
        advice.setMinLines(2);
        advice.setGravity(Gravity.TOP);
        add(coach, advice);
        add(body, coach);
        put(body, new Space(this), FULL, 0, .09f);

        LinearLayout bottom = line(false);
        pad(bottom, inset, compact ? 10 : 16);
        put(root, bottom, width, WRAP, 0);
        go = put(bottom, action("开始练习", 0, GREEN, BG, this::toggle), FULL, WRAP, 0);
        go.setTextSize(18);
        go.setMinHeight(dp(compact ? 54 : 60));
        setContentView(root);
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().getInsetsController().setSystemBarsAppearance(0,
                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
        }
        render();
    }

    private void buildLive(LinearLayout body, boolean compact) {
        boolean shortScreen = getResources().getConfiguration().screenHeightDp < 690;
        liveTrack = line(false);
        liveTrack.setMinimumHeight(dp(shortScreen ? 48 : 52));
        touch(liveTrack, Color.TRANSPARENT, 8);
        liveTrack.setOnClickListener(v -> access());
        liveIcon = put(liveTrack, icon(R.drawable.ic_audio_lines, null, GREEN, null), 25, 25, 0);
        gap(liveTrack, 11);
        LinearLayout song = put(liveTrack, line(true), 0, WRAP, 1);
        liveTitle = single("", 16, INK, true);
        liveSubtitle = single("", 13, SUB, false);
        add(song, liveTitle);
        gap(song, 4);
        add(song, liveSubtitle);
        gap(liveTrack, 8);
        timer = put(liveTrack, text("00:00", 18, GREEN, true), WRAP, WRAP, 0);
        timer.setFontFeatureSettings("tnum");
        add(body, liveTrack);
        meter = put(body, new Meter(this), FULL, shortScreen ? 142 : compact ? 155 : 200, .54f);
        stats = line(false);
        pad(stats, 0, shortScreen ? 5 : compact ? 9 : 16);
        add(body, stats);
        LinearLayout t = put(stats, line(true), 0, WRAP, 1);
        target = metric(t, "--", true);
        refLabel = metric(t, "原曲主音", false);
        put(stats, new View(this), 1, 32, 0).setBackgroundColor(LINE);
        LinearLayout e = put(stats, line(true), 0, WRAP, 1);
        error = metric(e, "--", true);
        metric(e, "偏差 / 音分", false);
        put(stats, new View(this), 1, 32, 0).setBackgroundColor(LINE);
        LinearLayout r = put(stats, line(true), 0, WRAP, 1);
        rate = metric(r, "--", true);
        rateLabel = metric(r, "命中率", false);
        traceHead = line(false);
        pad(traceHead, 0, shortScreen ? 5 : compact ? 7 : 12);
        put(traceHead, text("音高轨迹", 15, INK, true), 0, WRAP, 1);
        legend = key(traceHead, "人声", GREEN);
        gap(traceHead, 16);
        key(traceHead, "参考", ORANGE);
        add(body, traceHead);
        trace = put(body, new Trace(this), FULL, shortScreen ? 47 : compact ? 62 : 95, .46f);
        traceGap = put(body, new Space(this), FULL, 4, 0);
    }

    private TextView metric(LinearLayout box, String label, boolean mainValue) {
        TextView v = text(label, mainValue ? 22 : 12, mainValue ? INK : SUB, mainValue);
        v.setGravity(Gravity.CENTER);
        if (!mainValue) gap(box, 3);
        add(box, v);
        return v;
    }

    private TextView key(LinearLayout l, String value, int color) {
        put(l, new View(this), 12, 4, 0).setBackground(shape(color, 2));
        gap(l, 5);
        return put(l, text(value, 12, SUB, false), WRAP, WRAP, 0);
    }

    private Practice load(Profile p) {
        String defaultMode = p == Profile.VOCAL ? "PLAYBACK" : "FIXED";
        return new Practice(p, Source.valueOf(prefs.getString("mode" + p, defaultMode)), prefs.getInt("midi" + p, p.initial),
                prefs.getInt("delay", 160), prefs.getInt("tolerance" + p, p.tolerance), prefs.getBoolean("fold" + p, p == Profile.VOCAL));
    }

    private void select(Profile p) {
        if (shown != null || pending) return;
        stopTone();
        prefs.edit().putString("profile", p.name()).apply();
        config = load(p);
        render();
    }

    private void tab(TextView button, String label, int res, boolean selected, boolean drop) {
        int color = selected ? INK : SUB;
        touch(button, selected ? RAISED : Color.TRANSPARENT, 25);
        button.setSelected(selected);
        button.setText(label);
        button.setTextColor(color);
        button.setTextSize(15);
        button.setCompoundDrawables(symbol(res, 19, selected ? GREEN : color), null,
                drop ? symbol(R.drawable.ic_chevron_down, 15, color) : null, null);
        button.setCompoundDrawablePadding(dp(6));
    }

    private void render() {
        boolean running = shown != null;
        boolean vocal = config.profile == Profile.VOCAL;
        if (running) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        for (View v : new View[]{segment, turntable, track, trackGap, reference})
            v.setVisibility(running ? View.GONE : View.VISIBLE);
        for (View v : new View[]{liveTrack, meter, stats, traceHead, trace, traceGap})
            v.setVisibility(running ? View.VISIBLE : View.GONE);
        int source = switch (config.source) {
            case PLAYBACK -> R.drawable.ic_headphones;
            case LOCAL -> R.drawable.ic_music_2;
            case FIXED -> R.drawable.ic_target;
            case FREE -> R.drawable.ic_waves;
        };
        tab(voice, "人声跟唱", R.drawable.ic_mic_vocal, vocal, false);
        tab(instrument, vocal ? "乐器练习" : config.profile.label,
                vocal || config.profile == Profile.GUITAR ? R.drawable.ic_guitar : R.drawable.ic_music_2, !vocal, true);
        sourceIcon.setImageResource(source);
        liveIcon.setImageResource(source);
        liveTrack.setEnabled(config.usesSong());
        turntable.setProfile(config.profile);
        for (View v : new View[]{voice, instrument, settings, reference, track}) v.setEnabled(!running && !pending);
        settings.setAlpha(running ? 0.4f : 1f);
        legend.setText(config.profile.label);
        adviceTitle.setText(vocal ? "跟唱建议" : "演奏建议");
        go.setEnabled(!pending);
        go.setText(pending ? "准备中" : running ? "结束练习" : "开始练习");
        go.setCompoundDrawables(symbol(running ? R.drawable.ic_square : R.drawable.ic_play, 20, BG), null, null, null);
        touch(go, running ? RUST : GREEN, 32);
        mode.setText(config.reference());
        refLabel.setText(switch (config.source) {
            case PLAYBACK -> "原曲主音";
            case LOCAL -> "文件主音";
            case FIXED -> "目标音";
            case FREE -> "最近音";
        });
        rateLabel.setText(config.source == Source.FREE ? "有效发声" : "命中率");
        rate.setText("--");
        target.setText(config.source == Source.FIXED ? Practice.name(config.midi) : "--");
        error.setText("--");
        error.setTextColor(INK);
        advice.setText(config.usesSong() && vocal ? "戴上耳机，听准原唱的起音再轻声跟进。唱到句尾时，注意稳住气息。" : config.profile.warmup);
        timer.setText(Practice.duration(0));
        previous = null;
        trace.clear();
        meter.configure(config);
        refreshTrack();
    }

    private void refreshTrack() {
        refreshAt = SystemClock.elapsedRealtime() + 1200;
        boolean song = config.usesSong();
        boolean fixed = config.source == Source.FIXED;
        SessionAccess.Track current = song ? SessionAccess.current(this) : null;
        boolean allowed = song && SessionAccess.enabled(this);
        if (shown != null) {
            liveTitle.setText(current != null ? current.title : config.reference());
            String subtitle = config.profile.label;
            if (current != null) subtitle += " · " + (current.playing ? "播放中" : "已暂停")
                    + (current.artist.isEmpty() ? "" : " · " + current.artist);
            else if (song && !allowed) subtitle += " · 歌曲信息未授权";
            else if (fixed) subtitle += String.format(Locale.ROOT, " · %.1f Hz", Practice.hz(config.midi));
            liveSubtitle.setText(subtitle);
            turntable.setPlaying(false);
            return;
        }
        String headline, detail;
        int icon, tint = GREEN;
        if (song) {
            headline = current == null ? allowed ? "等待音乐" : "准备就绪" : current.title;
            detail = current == null ? allowed ? "已授权歌曲信息" : "连接播放器" :
                    (current.playing ? "播放中" : "已暂停") + (current.artist.isEmpty() ? "" : " · " + current.artist);
            icon = allowed ? R.drawable.ic_audio_lines : R.drawable.ic_link_2;
        } else if (fixed) {
            headline = String.format(Locale.ROOT, "%s  ·  %.1f Hz", Practice.name(config.midi), Practice.hz(config.midi));
            detail = "试听目标音";
            icon = R.drawable.ic_volume_2;
        } else {
            headline = "自由练习";
            detail = "十二平均律 · A4 = 440 Hz";
            icon = R.drawable.ic_music_2;
            tint = SUB;
        }
        if (!headline.contentEquals(title.getText())) title.setText(headline);
        if (!detail.contentEquals(artist.getText())) {
            artist.setText(detail);
            artist.setTextColor(tint);
            artist.setCompoundDrawables(symbol(icon, 18, tint), null, null, null);
        }
        turntable.setPlaying(tone != null || (current != null && current.playing));
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (shown != PracticeService.active || PracticeService.failure != null || (pending && PracticeService.report != null)) {
                shown = PracticeService.active;
                pending = false;
                if (shown != null) config = shown.config;
                render();
            }
            if (shown == null) {
                if (PracticeService.failure != null) {
                    warn(PracticeService.failure);
                    PracticeService.failure = null;
                }
                if (PracticeService.report != null) {
                    report(PracticeService.report);
                    PracticeService.report = null;
                }
            } else {
                Coach.Frame f = shown.frame;
                String time = Practice.duration(shown.seconds());
                if (!time.contentEquals(timer.getText())) timer.setText(time);
                if (shown.guide != null && shown.guide.ready == null) {
                    meter.show(null, "分析中 " + shown.guide.progress + "%");
                    advice.setText("正在本机分析参考音频，麦克风尚未开启。可以先暂停播放器。");
                }
                if (f != null && f != previous) {
                    meter.show(f, PracticeService.status(f, config.profile));
                    trace.add(f, config.fold);
                    target.setText(Practice.note(f.target));
                    error.setText(Double.isNaN(f.error) ? "--" : String.format(Locale.ROOT, "%+d", Math.round(f.error)));
                    error.setTextColor(Double.isNaN(f.error) || config.source == Source.FREE ? INK : Math.abs(f.error) > config.tolerance ? RUST : GREEN);
                    rate.setText(config.source == Source.FREE ? Practice.duration(f.voiced / 25) : f.rate());
                    if (previous == null || !f.tip.equals(previous.tip)) advice.setText(f.tip);
                    previous = f;
                }
            }
            if (SystemClock.elapsedRealtime() >= refreshAt) refreshTrack();
            main.postDelayed(this, shown != null || pending ? 32 : 250);
        }
    };

    @Override protected void onResume() {
        super.onResume();
        refreshAt = 0;
        main.post(tick);
    }
    @Override protected void onSaveInstanceState(Bundle state) {
        state.putString("guideTitle", guideTitle);
        state.putString("guidePlayer", guidePlayer);
        super.onSaveInstanceState(state);
    }
    @Override protected void onPause() {
        main.removeCallbacks(tick);
        stopTone();
        super.onPause();
    }

    private void instruments() {
        Sheet s = new Sheet("选择乐器");
        for (Profile p : Profile.values()) {
            if (p == Profile.VOCAL) continue;
            s.choice(p == Profile.GUITAR ? R.drawable.ic_guitar : R.drawable.ic_music_2,
                    p.label, Practice.name(p.bottom) + " 至 " + Practice.name(p.top) + " · 单音",
                    config.profile == p, () -> select(p));
        }
        s.show();
    }

    private void references() {
        if (shown != null || pending) return;
        Sheet s = new Sheet("练习参照");
        s.choice(R.drawable.ic_headphones, "跟随原曲", "播放音频中的突出主音", config.source == Source.PLAYBACK, () -> use(Source.PLAYBACK, config.midi));
        s.choice(R.drawable.ic_music_2, "本地对照", "同版音频文件与播放器进度同步", config.source == Source.LOCAL, () -> use(Source.LOCAL, config.midi));
        s.choice(R.drawable.ic_target, "固定音", "自选目标音高 · 可试听", config.source == Source.FIXED, this::fixed);
        s.choice(R.drawable.ic_waves, "自由练习", "参照最近音，不评原曲", config.source == Source.FREE, () -> use(Source.FREE, config.midi));
        s.show();
    }

    private void use(Source source, int midi) {
        prefs.edit().putString("mode" + config.profile, source.name()).putInt("midi" + config.profile, midi).apply();
        select(config.profile);
    }

    private SeekBar slider(Sheet s, String name, int min, int max, int initial, IntFunction<String> format) {
        LinearLayout row = line(false);
        put(row, text(name, 15, INK, true), 0, WRAP, 1);
        TextView current = put(row, text(format.apply(initial), 15, GREEN, true), WRAP, WRAP, 0);
        add(s.body, row);
        SeekBar bar = new SeekBar(this);
        bar.setMin(min);
        bar.setMax(max);
        bar.setProgress(initial);
        bar.setContentDescription(name);
        put(s.body, bar, FULL, 48, 0);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b, int value, boolean user) { current.setText(format.apply(value)); }
            public void onStartTrackingTouch(SeekBar b) { }
            public void onStopTrackingTouch(SeekBar b) { }
        });
        return bar;
    }

    private void fixed() {
        Sheet s = new Sheet("固定目标音");
        SeekBar note = slider(s, "音高", config.profile.bottom, config.profile.top, config.midi,
                m -> String.format(Locale.ROOT, "%s  ·  %.1f Hz", Practice.name(m), Practice.hz(m)));
        LinearLayout row = line(false);
        put(row, icon(R.drawable.ic_minus, "降低半音", GREEN, () -> note.incrementProgressBy(-1)), 48, 48, 0);
        put(row, action("试听", R.drawable.ic_volume_2, MINT, GREEN, () -> playTone(note.getProgress())), 0, WRAP, 1);
        put(row, icon(R.drawable.ic_plus, "升高半音", GREEN, () -> note.incrementProgressBy(1)), 48, 48, 0);
        add(s.body, row);
        gap(s.body, 14);
        s.primary("选用此音", () -> use(Source.FIXED, note.getProgress()));
        s.setOnDismissListener(d -> stopTone());
        s.show();
    }

    private void options() {
        Sheet s = new Sheet(config.profile.label + "练习设置");
        SeekBar tol = slider(s, "音准容差", 2, 10, config.tolerance / 5, n -> "±" + (n * 5) + " 音分");
        SeekBar delay = slider(s, "歌曲对照 · 延迟补偿", 0, 15, config.delayMs / 40, n -> (n * 40) + " ms");
        Switch octave = new Switch(this);
        octave.setText("歌曲对照允许相差整八度");
        octave.setTextColor(INK);
        octave.setChecked(prefs.getBoolean("fold" + config.profile, config.profile == Profile.VOCAL));
        octave.setMinHeight(dp(48));
        add(s.body, octave);
        gap(s.body, 14);
        divider(s.body);
        s.choice(R.drawable.ic_link_2, "播放器歌曲信息", SessionAccess.enabled(this) ? "已授权" : "未授权 · 可选", false, this::access);
        s.link(R.drawable.ic_shield_check, "隐私政策", "", this::privacy);
        s.link(R.drawable.ic_code_xml, "开源许可", "", this::licenses);
        gap(s.body, 8);
        s.info("原曲参照为估算主音，伴奏、和声和外放串音可能影响判断。");
        s.primary("应用设置", () -> {
            prefs.edit().putBoolean("fold" + config.profile, octave.isChecked()).putInt("delay", delay.getProgress() * 40)
                    .putInt("tolerance" + config.profile, tol.getProgress() * 5).apply();
            select(config.profile);
        });
        s.show();
    }

    private void privacyLink(Sheet sheet) {
        add(sheet.body, action("隐私政策", R.drawable.ic_shield_check, Color.TRANSPARENT, GREEN, this::privacy));
    }

    private void licenses() {
        Sheet s = new Sheet("开源许可");
        s.info("音循 PitchMate " + BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")\n"
                + "Copyright (C) 2026 PitchMate contributors\n"
                + "本程序可按 GNU GPL 第 3 版（仅此版本）修改和再分发。在法律允许的范围内不提供任何担保。");
        add(s.body, text("项目源码", 14, SUB, false));
        gap(s.body, 6);
        TextView source = text("https://github.com/zhoujunshi/PitchMate", 15, GREEN, false);
        source.setTextIsSelectable(true);
        add(s.body, source);
        gap(s.body, 16);
        divider(s.body);
        s.link(R.drawable.ic_code_xml, "音循", "GPL-3.0-only", () -> licenseText("GNU GPL v3", "GPL-3.0.txt"));
        s.link(R.drawable.ic_audio_lines, "Apache Commons Math 3.6.1", "Apache 2.0 · NOTICE",
                () -> licenseText("Apache Commons Math", "NOTICE.txt", "LICENSE.txt"));
        s.link(R.drawable.ic_sparkles, "Lucide 图标", "ISC · MIT", () -> licenseText("Lucide", "Lucide-LICENSE.txt"));
        s.show();
    }

    private void licenseText(String title, String... files) {
        StringBuilder content = new StringBuilder();
        for (String file : files) {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    getAssets().open(file), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) content.append(line).append('\n');
                content.append('\n');
            } catch (IOException e) {
                warn("无法打开许可证。");
                return;
            }
        }
        Sheet s = new Sheet(title);
        TextView body = text(content.toString(), 14, BODY, false);
        body.setBreakStrategy(LineBreaker.BREAK_STRATEGY_SIMPLE);
        body.setLineSpacing(dp(3), 1);
        add(s.body, body);
        s.primary("返回", () -> { });
        s.show();
    }

    private void privacy() {
        Sheet s = new Sheet("音循隐私政策");
        // The repository and the offline reader share the same headings and paragraphs.
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                getAssets().open("PRIVACY.md"), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty() || line.startsWith("# ")) continue;
                if (line.startsWith("## ")) {
                    add(s.body, text(line.substring(3), 17, GREEN, true));
                    gap(s.body, 8);
                } else s.info(line);
            }
        } catch (IOException e) {
            warn("无法打开隐私政策。");
            return;
        }
        s.primary("返回", () -> { });
        s.show();
    }

    private void history() {
        Sheet s = new Sheet("练习记录");
        JSONArray rows = History.read(this);
        if (rows.length() == 0) s.info("还没有练习记录。");
        for (int i = 0; i < rows.length(); i++) {
            JSONObject item = rows.optJSONObject(i);
            if (item == null) continue;
            String detail = item.optString("date");
            if (item.has("duration")) detail += "  ·  " + item.optString("duration");
            String result = item.optString("result");
            if (result.endsWith("%")) detail += "  ·  命中率 " + result;
            s.choice(R.drawable.ic_history, item.optString("name"), detail, false, () -> report(item));
        }
        if (rows.length() > 0) {
            gap(s.body, 16);
            add(s.body, action("清空记录", R.drawable.ic_trash_2, Color.TRANSPARENT, RUST, () -> {
                new android.app.AlertDialog.Builder(this).setTitle("删除全部练习记录？")
                        .setNegativeButton("取消", null).setPositiveButton("删除", (d, i) -> { History.clear(this); s.dismiss(); }).show();
            }));
        }
        s.show();
    }

    private void report(JSONObject item) {
        Sheet s = new Sheet("练习小结");
        add(s.body, text(item.optString("name"), 17, INK, true));
        gap(s.body, 6);
        s.info(item.optString("date"));
        if (item.has("duration")) {
            if (item.has("meanError")) {
                reportRow(s, "音准命中率", item.optString("result"), "平均偏差", item.optInt("meanError") + " 音分");
                reportRow(s, "偏低", item.optString("low"), "偏高", item.optString("high"));
            }
            reportRow(s, "练习时长", item.optString("duration"), "有效发声", item.optString("voiced"));
            if (item.has("scored")) {
                reportRow(s, "对照片段", item.optString("scored"), "音准容差", "±" + item.optInt("tolerance") + " 音分");
            }
            if (item.optBoolean("fold")) s.info("允许相差整八度");
        } else {
            // Version 1.0 saved one preformatted text block per session.
            s.info(item.optString("details"));
        }
        divider(s.body);
        gap(s.body, 14);
        TextView note = text(item.optString("tip"), 15, BODY, false);
        note.setCompoundDrawables(symbol(R.drawable.ic_sparkles, 20, GREEN), null, null, null);
        note.setCompoundDrawablePadding(dp(10));
        note.setBreakStrategy(LineBreaker.BREAK_STRATEGY_BALANCED);
        note.setLineSpacing(dp(4), 1);
        add(s.body, note);
        gap(s.body, 12);
        s.primary("完成", () -> { });
        s.show();
    }

    private void reportRow(Sheet sheet, String leftTitle, String leftValue, String rightTitle, String rightValue) {
        LinearLayout row = line(false);
        LinearLayout left = put(row, line(true), 0, WRAP, 1);
        LinearLayout right = put(row, line(true), 0, WRAP, 1);
        add(left, text(leftTitle, 13, SUB, false));
        add(right, text(rightTitle, 13, SUB, false));
        gap(left, 3);
        gap(right, 3);
        add(left, text(leftValue, 19, GREEN, true));
        add(right, text(rightValue, 19, INK, true));
        add(sheet.body, row);
        gap(sheet.body, 14);
    }

    private void stopTone() {
        if (tone != null) {
            tone.release();
            tone = null;
            turntable.setPlaying(false);
        }
    }

    private void playTone(int midi) {
        if (pending || PracticeService.active != null) return;
        stopTone();
        int sampleRate = 48000;
        short[] samples = new short[sampleRate];
        double phase = 2 * Math.PI * Practice.hz(midi) / sampleRate;
        for (int i = 0; i < sampleRate; i++) {
            double fade = Math.min(1, Math.min(i, sampleRate - i) / 1800.0);
            samples[i] = (short) (Math.sin(phase * i) * fade * 5000);
        }
        try {
            tone = new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
                    .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setSampleRate(sampleRate).build())
                    .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(2 * sampleRate).build();
            tone.write(samples, 0, sampleRate);
            tone.play();
            turntable.setPlaying(true);
            AudioTrack playing = tone;
            main.postDelayed(() -> { if (tone == playing) stopTone(); }, 1200);
        } catch (RuntimeException e) { stopTone(); warn("当前无法播放参考音。"); }
    }

    private void player() {
        if (config.source == Source.FIXED) playTone(config.midi);
        else if (config.source == Source.FREE) references();
        else access();
    }

    private void access() {
        Sheet s = new Sheet("当前歌曲");
        SessionAccess.Track t = SessionAccess.current(this);
        if (t != null) s.info(t.title + "\n" + t.artist + "\n" + t.player);
        s.info("开启通知使用权后，音循会在歌曲界面和练习期间查询播放器、歌名、歌手和播放进度，用于显示歌曲和同步本地对照。歌名可能随练习小结保存在本机。\n\n此权限范围较广，音循不读取通知正文。不开启也能使用跟随原曲、固定音和自由练习。");
        privacyLink(s);
        s.primary(SessionAccess.enabled(this) ? "管理通知使用权" : "前往授权", () -> {
            try {
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
            } catch (ActivityNotFoundException e) { warn("请在系统设置中的通知使用权页面管理授权。"); }
        });
        s.show();
    }

    private void toggle() {
        stopTone();
        if (pending) return;
        if (PracticeService.active != null) {
            startService(new Intent(this, PracticeService.class).setAction(PracticeService.STOP));
            return;
        }
        if (config.source == Source.LOCAL) {
            if (!SessionAccess.enabled(this)) { access(); return; }
            SessionAccess.Track t = SessionAccess.current(this);
            if (t == null || !t.hasClock()) { warn("未获取到歌曲进度，请先在支持的播放器打开歌曲。"); return; }
            Sheet s = new Sheet("本地对照");
            s.info("当前歌曲：" + t.title + "\n\n请选择开头和时长一致的同版音频（最多 15 分钟）。只在本机分析，跟随播放器进度。建议戴耳机，避免外放串音。");
            s.primary("选择同版音频", this::askMicrophone);
            s.show();
        } else if (config.source == Source.PLAYBACK && (!headphones() || !prefs.getBoolean("projectionNotice", false))) {
            boolean headset = headphones();
            Sheet s = new Sheet(headset ? "播放音频授权" : "未检测到耳机");
            s.info((headset ? "" : "外放的原唱也可能被麦克风当作你的声音，导致误判。建议连接耳机后再开始。\n\n")
                    + "系统会请求共享权限，仅用于采集允许共享的播放音频，不采集屏幕画面。部分播放器会禁止采集。");
            s.primary("继续跟随原曲", () -> {
                prefs.edit().putBoolean("projectionNotice", true).apply();
                askMicrophone();
            });
            gap(s.body, 6);
            add(s.body, action("更换练习参照", 0, Color.TRANSPARENT, GREEN, () -> { s.dismiss(); references(); }));
            s.show();
        } else askMicrophone();
    }

    private boolean headphones() {
        for (AudioDeviceInfo d : getSystemService(AudioManager.class).getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
            int type = d.getType();
            if (type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                    type == AudioDeviceInfo.TYPE_BLE_HEADSET) return true;
        }
        return false;
    }

    private void askMicrophone() {
        boolean granted = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
        if (granted && prefs.getBoolean("micNoticeV1", false)) {
            askNotification();
            return;
        }
        Sheet s = new Sheet("练习时使用麦克风");
        s.info("音循使用麦克风实时分析歌声或乐器音高。切换到其他应用后仍会采集声音，直到你在音循或练习通知中结束练习。\n\n声音只在本机处理，不保存录音，不上传。最近 30 条小结会保存时间、音准统计、建议和可用歌名，可在练习记录中清空。");
        privacyLink(s);
        s.primary("同意并继续", () -> {
            prefs.edit().putBoolean("micNoticeV1", true).apply();
            if (granted) askNotification();
            else requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, MIC);
        });
        add(s.body, action("暂不练习", 0, Color.TRANSPARENT, BODY, s::dismiss));
        s.show();
    }

    private void askNotification() {
        if (Build.VERSION.SDK_INT >= 33 && !prefs.getBoolean("noticeAsked", false) &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            Sheet s = new Sheet("显示练习通知");
            s.info("练习通知会显示音高、偏差、时长和结束按钮，也可能出现在锁屏上。不开启通知仍能练习，可回到音循结束。");
            s.primary("开启通知", () -> {
                prefs.edit().putBoolean("noticeAsked", true).apply();
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, NOTICES);
            });
            add(s.body, action("跳过并继续", 0, Color.TRANSPARENT, BODY, () -> {
                s.dismiss();
                prefs.edit().putBoolean("noticeAsked", true).apply();
                askCapture();
            }));
            s.show();
        } else askCapture();
    }

    @Override public void onRequestPermissionsResult(int request, String[] names, int[] results) {
        super.onRequestPermissionsResult(request, names, results);
        if (request == MIC) {
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) askNotification();
            else {
                Sheet s = new Sheet("未获麦克风权限");
                s.info("测量音高需要麦克风权限，本次未开始练习。");
                s.primary("应用权限设置", () -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))));
                s.show();
            }
        } else if (request == NOTICES && results.length > 0) askCapture();
    }

    private void askCapture() {
        if (config.source == Source.LOCAL) {
            SessionAccess.Track t = SessionAccess.current(this);
            if (t == null || !t.hasClock()) { warn("没有可用进度，无法同步。"); return; }
            guideTitle = t.title;
            guidePlayer = t.player;
            try {
                startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("audio/*").putExtra(Intent.EXTRA_LOCAL_ONLY, true), AUDIO);
            } catch (ActivityNotFoundException e) { warn("无法打开系统文件选择器。"); }
            return;
        }
        if (config.source != Source.PLAYBACK) { launch(null); return; }
        try {
            startActivityForResult(getSystemService(MediaProjectionManager.class).createScreenCaptureIntent(), CAPTURE);
        } catch (RuntimeException e) { unavailable(); }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == AUDIO) {
            if (result == RESULT_OK && data != null && data.getData() != null && "content".equals(data.getData().getScheme()))
                launch(new Intent().setData(data.getData()).putExtra("title", guideTitle).putExtra("player", guidePlayer));
            return;
        }
        if (request != CAPTURE) return;
        if (result == RESULT_OK && data != null) launch(data);
        else unavailable();
    }

    private void unavailable() {
        Sheet s = new Sheet("未开启播放音频对照");
        s.info("没有获得系统共享权限，未开始录音。仍可使用固定音或自由练习。");
        s.primary("选择其他参照", this::references);
        s.show();
    }

    private void launch(Intent data) {
        if (pending || PracticeService.active != null) return;
        try {
            startForegroundService(PracticeService.startIntent(this, config, data));
            pending = true;
            render();
        } catch (RuntimeException e) { warn("无法启动练习。请回到应用前台并检查录音权限。"); }
    }

    private void warn(String message) { Toast.makeText(this, message, Toast.LENGTH_LONG).show(); }
}
