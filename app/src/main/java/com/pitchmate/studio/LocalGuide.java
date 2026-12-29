package com.pitchmate.studio;

import android.content.Context;
import android.media.*;
import android.net.Uri;
import com.pitchmate.studio.dsp.GuideBuffer;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Decodes only the explicitly selected local document; never reads the other app's files. */
final class LocalGuide {
    final SessionAccess.Track original;
    volatile SessionAccess.Track clock;
    volatile GuideBuffer ready;
    volatile boolean cancelled;
    volatile int progress;

    LocalGuide(SessionAccess.Track original) { this.original = original; }

    void decode(Context context, Uri uri) throws IOException {
        MediaExtractor input = new MediaExtractor();
        MediaCodec codec = null;
        try {
            input.setDataSource(context, uri, null);
            for (int i = 0; i < input.getTrackCount(); i++) {
                MediaFormat fmt = input.getTrackFormat(i);
                String mime = fmt.getString(MediaFormat.KEY_MIME);
                if (mime == null || !mime.startsWith("audio/")) continue;
                long duration = fmt.getLong(MediaFormat.KEY_DURATION, 0) / 1000;
                if (duration > GuideBuffer.MAX_MS) throw new IOException("仅支持 15 分钟内的参考音频。");
                input.selectTrack(i);
                codec = MediaCodec.createDecoderByType(mime);
                codec.configure(fmt, null, null, 0);
                codec.start();
                GuideBuffer buffer = read(input, codec, duration);
                if (cancelled) return;
                if (buffer.duration() < 500) throw new IOException("音频过短，无法对照。");
                if (original.duration > 0 && Math.abs(buffer.duration() - original.duration) > 2000)
                    throw new IOException("文件与播放器时长不符，请选择相同版本的音频。");
                ready = buffer;
                return;
            }
            throw new IOException("未找到可用音轨。");
        } finally {
            if (codec != null) codec.release();
            input.release();
        }
    }

    private GuideBuffer read(MediaExtractor in, MediaCodec codec, long duration) throws IOException {
        GuideBuffer buffer = new GuideBuffer();
        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        boolean eof = false;
        int stalls = 0;
        while (!cancelled) {
            if (!eof) {
                int i = codec.dequeueInputBuffer(5000);
                if (i >= 0) {
                    int size = in.readSampleData(codec.getInputBuffer(i), 0);
                    eof = size < 0;
                    codec.queueInputBuffer(i, 0, Math.max(0, size), eof ? 0 : in.getSampleTime(),
                            eof ? MediaCodec.BUFFER_FLAG_END_OF_STREAM : 0);
                    if (!eof) in.advance();
                    stalls = 0;
                }
            }
            int o = codec.dequeueOutputBuffer(info, 5000);
            if (o < 0) {
                if (++stalls > 1000) throw new IOException("解码超时。");
                continue;
            }
            stalls = 0;
            if (info.size > 0) {
                MediaFormat out = codec.getOutputFormat(o);
                int rate = out.getInteger(MediaFormat.KEY_SAMPLE_RATE);
                int channels = out.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
                int encoding = out.getInteger(MediaFormat.KEY_PCM_ENCODING, AudioFormat.ENCODING_PCM_16BIT);
                if (rate < 8000 || rate > 192000 || channels < 1 || channels > 8 || encoding != AudioFormat.ENCODING_PCM_16BIT)
                    throw new IOException("不支持此音频格式。");
                ByteBuffer pcm = codec.getOutputBuffer(o).order(ByteOrder.LITTLE_ENDIAN);
                while (pcm.remaining() >= channels * 2) {
                    int sum = 0;
                    for (int ch = 0; ch < channels; ch++) sum += pcm.getShort();
                    buffer.append((short) (sum / channels), rate);
                }
                if (duration > 0) progress = (int) Math.min(99, buffer.duration() * 100 / duration);
            }
            codec.releaseOutputBuffer(o, false);
            if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break;
        }
        return buffer;
    }
}
