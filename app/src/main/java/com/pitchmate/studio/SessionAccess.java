package com.pitchmate.studio;

import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.service.notification.NotificationListenerService;

/** The system allows enabled listeners to query media sessions. No notification contents are used. */
public final class SessionAccess extends NotificationListenerService {
    static ComponentName component(Context context) {
        return new ComponentName(context, SessionAccess.class);
    }

    static boolean enabled(Context context) {
        return context.getSystemService(NotificationManager.class).isNotificationListenerAccessGranted(component(context));
    }

    static final class Track {
        final String title, artist, player;
        final boolean playing;
        final long position, timestamp, duration;
        final float speed;
        Track(String title, String artist, String player, PlaybackState state, long duration) {
            this.title = title;
            this.artist = artist;
            this.player = player;
            this.playing = state.getState() == PlaybackState.STATE_PLAYING;
            this.position = state.getPosition();
            this.timestamp = state.getLastPositionUpdateTime();
            this.speed = state.getPlaybackSpeed();
            this.duration = duration;
        }

        boolean hasClock() { return position >= 0 && (!playing || (timestamp > 0 && speed > 0)); }
        boolean sameSong(Track other) {
            return other != null && player.equals(other.player) && title.equals(other.title) && artist.equals(other.artist);
        }
    }

    static Track current(Context context) {
        if (!enabled(context)) return null;
        MediaSessionManager manager = context.getSystemService(MediaSessionManager.class);
        Track paused = null;
        try {
            for (MediaController c : manager.getActiveSessions(component(context))) {
                PlaybackState state = c.getPlaybackState();
                if (state == null) continue;
                boolean playing = state.getState() == PlaybackState.STATE_PLAYING;
                if (!playing && state.getState() != PlaybackState.STATE_PAUSED) continue;
                MediaMetadata meta = c.getMetadata();
                if (meta == null) continue;
                String title = meta.getString(MediaMetadata.METADATA_KEY_TITLE);
                if (title == null || title.trim().isEmpty()) title = meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE);
                if (title == null || title.trim().isEmpty()) continue;
                String artist = meta.getString(MediaMetadata.METADATA_KEY_ARTIST);
                if (artist == null) artist = meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE);
                Track track = new Track(title, artist == null ? "" : artist, c.getPackageName(), state,
                        meta.getLong(MediaMetadata.METADATA_KEY_DURATION));
                if (playing) return track;
                if (paused == null) paused = track;
            }
        } catch (RuntimeException ignored) {
            // Access can be revoked while the page is visible, or the player may have gone away.
        }
        return paused;
    }
}
