package com.pitchmate.studio;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.media.*;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.*;
import android.os.Process;
import android.net.Uri;
import android.util.Log;
import com.pitchmate.studio.dsp.Coach;
import com.pitchmate.studio.dsp.PitchDetector;
import com.pitchmate.studio.dsp.Practice;
import com.pitchmate.studio.dsp.Profile;
import org.json.JSONObject;
import static com.pitchmate.studio.dsp.PitchDetector.*;

public final class PracticeService extends Service {
    static final String STOP = "com.pitchmate.studio.STOP";
    private static final String CHANNEL = "live";
    private static final int ID = 10;

    // The activity and service live in the same process. Only immutable results cross threads.
    static final class Live {
        final Practice config;
        final Coach coach;
        long start = SystemClock.elapsedRealtime();
        volatile Coach.Frame frame;
        LocalGuide guide;
        String song = "";
        Live(Practice config) { this.config = config; this.coach = new Coach(config); }
        long seconds() { return (SystemClock.elapsedRealtime() - start) / 1000; }
    }
    static volatile Live active;
    static JSONObject report;
    static String failure;

    private final Handler main = new Handler(Looper.getMainLooper());
    private MediaProjection projection;
    private AudioRecord mic, playback;
    private Live session;
    private final MediaProjection.Callback projectionCallback = new MediaProjection.Callback() {
        @Override public void onStop() {
            if (session != null) finish("系统已停止播放音频授权，本次练习已结束。");
        }
    };

    static Intent startIntent(Context c, Practice config, Intent grant) {
        return new Intent(c, PracticeService.class).putExtra("source", config.source.name())
                .putExtra("profile", config.profile.name()).putExtra("note", config.midi)
                .putExtra("delay", config.delayMs).putExtra("tolerance", config.tolerance)
                .putExtra("fold", config.fold).putExtra("grant", grant);
    }

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || STOP.equals(intent.getAction())) {
            finish(null);
            return START_NOT_STICKY;
        }
        if (session != null) return START_NOT_STICKY;
        Practice config = new Practice(Profile.valueOf(intent.getStringExtra("profile")),
                Practice.Source.valueOf(intent.getStringExtra("source")), intent.getIntExtra("note", 60),
                intent.getIntExtra("delay", 160), intent.getIntExtra("tolerance", 35), intent.getBooleanExtra("fold", true));
        boolean follow = config.source == Practice.Source.PLAYBACK;
        session = new Live(config);
        failure = null;
        report = null;
        try {
            NotificationManager nm = getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel(CHANNEL, "实时练习", NotificationManager.IMPORTANCE_LOW));
            int types = Build.VERSION.SDK_INT >= 30 ? ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE : 0;
            if (follow) types |= ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION;
            startForeground(ID, notification("正在准备音频"), types);
            if (follow) {
                Intent grant = intent.getParcelableExtra("grant");
                projection = getSystemService(MediaProjectionManager.class).getMediaProjection(Activity.RESULT_OK, grant);
                if (projection == null) throw new IllegalStateException("Projection unavailable");
                projection.registerCallback(projectionCallback, main);
                playback = recorder(true);
            }
            if (config.source == Practice.Source.LOCAL) {
                SessionAccess.Track track = SessionAccess.current(this);
                Intent file = intent.getParcelableExtra("grant");
                if (track == null || !track.hasClock() || file == null || file.getData() == null ||
                        !track.title.equals(file.getStringExtra("title")) || !track.player.equals(file.getStringExtra("player"))) {
                    finish("播放器或歌曲已变化，无法同步。请重新选择同版文件。");
                    return START_NOT_STICKY;
                }
                session.guide = new LocalGuide(track);
                session.song = track.title;
                active = session;
                prepare(session, file.getData());
                main.post(update);
                return START_NOT_STICKY;
            }
            mic = recorder(false);
            if (follow) startRecord(playback);
            startRecord(mic);
            active = session;
            if (follow) worker(session, playback, true);
            worker(session, mic, false);
            main.post(update);
        } catch (RuntimeException e) {
            Log.w("PitchMate", "Audio setup failed", e);
            finish(follow ? "无法同时采集麦克风和播放音频，请检查授权，或切换至固定音和自由练习。" : "无法开启麦克风，请检查录音权限及其他应用占用情况。");
        }
        return START_NOT_STICKY;
    }

    private void prepare(Live live, Uri uri) {
        new Thread(() -> {
            try {
                live.guide.decode(this, uri);
                main.post(() -> {
                    if (active != live) return;
                    try {
                        mic = recorder(false);
                        startRecord(mic);
                        live.start = SystemClock.elapsedRealtime();
                        worker(live, mic, false);
                    } catch (RuntimeException e) { finish("无法开启麦克风，请检查录音权限。"); }
                });
            } catch (Exception e) {
                main.post(() -> {
                    if (active == live) finish("本地对照失败。请检查格式、时长和文件权限，选用同版音频。");
                });
            }
        }, "guide-decode").start();
    }

    private AudioRecord recorder(boolean music) {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
            throw new SecurityException("Missing microphone permission");
        int channels = music ? AudioFormat.CHANNEL_IN_STEREO : AudioFormat.CHANNEL_IN_MONO;
        int format = AudioFormat.ENCODING_PCM_16BIT;
        int min = AudioRecord.getMinBufferSize(RATE, channels, format);
        AudioRecord.Builder builder = new AudioRecord.Builder()
                .setBufferSizeInBytes(Math.max(min * 2, STEP * (music ? 16 : 8)))
                .setAudioFormat(new AudioFormat.Builder().setSampleRate(RATE).setChannelMask(channels).setEncoding(format).build());
        if (music) {
            builder.setAudioPlaybackCaptureConfig(new AudioPlaybackCaptureConfiguration.Builder(projection)
                    .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                    .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
                    .excludeUid(Process.myUid()).build());
        } else builder.setAudioSource(MediaRecorder.AudioSource.VOICE_RECOGNITION);
        return builder.build();
    }

    private static void startRecord(AudioRecord record) {
        record.startRecording();
        if (record.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING) throw new IllegalStateException("Recording failed");
    }

    private void worker(Live live, AudioRecord recorder, boolean music) {
        new Thread(() -> {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO);
            short[] mono = new short[STEP];
            short[] data = music ? new short[2 * STEP] : mono;
            PitchDetector detector = new PitchDetector(live.config.profile, music);
            try {
                while (active == live) {
                    int read = 0;
                    while (read < data.length && active == live) {
                        int n = recorder.read(data, read, data.length - read, AudioRecord.READ_BLOCKING);
                        if (n <= 0) throw new IllegalStateException("Audio read failed: " + n);
                        read += n;
                    }
                    long ms = SystemClock.elapsedRealtime();
                    if (active != live) return;
                    if (music) {
                        for (int i = 0; i < STEP; i++) mono[i] = (short) ((data[i * 2] + data[i * 2 + 1]) / 2);
                    }
                    double pitch = detector.detect(mono);
                    if (music) live.coach.reference(ms, pitch, detector.level());
                    else {
                        if (live.guide != null) {
                            SessionAccess.Track clock = live.guide.clock;
                            double ref = clock == null ? 0 : live.guide.ready.at(clock.position, clock.timestamp, clock.speed, ms);
                            live.coach.reference(ms, ref, clock == null ? 0 : 1);
                        }
                        live.frame = live.coach.input(ms, pitch, detector.level());
                    }
                }
            } catch (RuntimeException e) {
                main.post(() -> {
                    if (active == live) {
                        Log.w("PitchMate", "Audio stream ended", e);
                        finish("音频输入中断，请检查麦克风和播放权限。");
                    }
                });
            }
        }, music ? "playback-pitch" : "mic-pitch").start();
    }

    private Notification notification(String text) {
        int flags = PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), flags);
        PendingIntent stop = PendingIntent.getService(this, 1, new Intent(this, PracticeService.class).setAction(STOP), flags);
        Notification.Builder builder = new Notification.Builder(this, CHANNEL).setSmallIcon(R.drawable.ic_audio_lines)
                .setContentTitle("音循 · " + session.config.profile.label + " · " + session.config.reference())
                .setContentText(text).setContentIntent(open).setOnlyAlertOnce(true).setOngoing(true)
                .addAction(new Notification.Action.Builder(null, "结束练习", stop).build());
        if (Build.VERSION.SDK_INT >= 31) builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        return builder.build();
    }

    static String status(Coach.Frame f, Profile p) {
        if (f == null) return "正在准备";
        return switch (f.state) {
            case GOOD -> "音准合适";
            case LOW -> "偏低";
            case HIGH -> "偏高";
            case WAIT_MUSIC -> "等待音乐";
            case UNCLEAR -> "主音不清晰";
            case LISTEN -> p == Profile.VOCAL ? "等待演唱" : "等待演奏";
            case FREE_NOTE -> "自由练习";
        };
    }

    private final Runnable update = new Runnable() {
        private long lastNotification;
        @Override public void run() {
            if (session == null) return;
            if (session.guide != null) {
                SessionAccess.Track t = SessionAccess.current(PracticeService.this);
                boolean valid = session.guide.original.sameSong(t) && t.playing && t.hasClock();
                session.guide.clock = valid ? t : null;
            } else if (session.config.source == Practice.Source.PLAYBACK) {
                SessionAccess.Track track = SessionAccess.current(PracticeService.this);
                if (track != null && track.playing) {
                    if (session.song.isEmpty()) session.song = track.title;
                    else if (!session.song.equals(track.title)) session.song = "多首歌曲";
                }
            }
            Coach.Frame f = session.frame;
            String text = Practice.duration(session.seconds()) + "   " + status(f, session.config.profile);
            if (f != null && f.hz > 0) text += "   " + Practice.note(f.hz);
            if (f != null && !Double.isNaN(f.error)) text += "   " + Math.round(f.error) + " 音分";
            long now = SystemClock.elapsedRealtime();
            if (now - lastNotification >= 1000 && (Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)) {
                getSystemService(NotificationManager.class).notify(ID, notification(text));
                lastNotification = now;
            }
            main.postDelayed(this, session.guide == null ? 1100 : 250);
        }
    };

    private static void release(AudioRecord record) {
        if (record == null) return;
        try { record.stop(); } catch (IllegalStateException ignored) { }
        record.release();
    }

    private void finish(String reason) {
        if (reason != null) failure = reason;
        if (session != null) {
            Live ended = session;
            session = null;
            active = null;
            if (ended.guide != null) ended.guide.cancelled = true;
            main.removeCallbacks(update);
            release(mic);
            release(playback);
            mic = playback = null;
            if (projection != null) {
                projection.unregisterCallback(projectionCallback);
                projection.stop();
                projection = null;
            }
            Coach.Frame f = ended.frame;
            if (f != null && ended.seconds() >= 1) {
                report = History.finish(this, ended.config, f, ended.seconds(), ended.song, ended.coach.summary());
            }
        }
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    @Override public void onDestroy() {
        if (session != null) finish(null);
        super.onDestroy();
    }
}
