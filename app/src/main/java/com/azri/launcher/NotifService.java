package com.azri.launcher;

import android.content.ComponentName;
import android.content.Context;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.app.Notification;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Membaca notifikasi (untuk layar kunci, pusat notifikasi, Dynamic Island) dan sesi musik. */
public class NotifService extends NotificationListenerService {
    abstract static class Hook {
        void posted(StatusBarNotification s) { }
        void changed() { }
    }

    static NotifService inst;
    static final List<Hook> hooks = new CopyOnWriteArrayList<>();
    static final Handler MAIN = new Handler(Looper.getMainLooper());

    @Override public void onListenerConnected() { inst = this; fire(null); }
    @Override public void onListenerDisconnected() { inst = null; }
    @Override public void onNotificationPosted(StatusBarNotification s) { fire(s); }
    @Override public void onNotificationRemoved(StatusBarNotification s) { fire(null); }

    private static void fire(StatusBarNotification s) {
        MAIN.post(() -> {
            for (Hook h : hooks) {
                if (s != null) h.posted(s);
                h.changed();
            }
        });
    }

    static List<StatusBarNotification> list(Context c) {
        List<StatusBarNotification> out = new ArrayList<>();
        if (inst == null) return out;
        try {
            for (StatusBarNotification s : inst.getActiveNotifications()) {
                if (s.isOngoing()) continue;
                if ((s.getNotification().flags & Notification.FLAG_GROUP_SUMMARY) != 0) continue;
                if (s.getPackageName().equals(c.getPackageName())) continue;
                out.add(s);
            }
            Collections.sort(out, (a, b) -> Long.compare(b.getPostTime(), a.getPostTime()));
        } catch (Exception e) { }
        return out;
    }

    static boolean enabled(Context c) {
        String s = Settings.Secure.getString(c.getContentResolver(), "enabled_notification_listeners");
        return s != null && s.contains(c.getPackageName());
    }

    /** Sesi musik yang sedang main (atau yang terakhir aktif). */
    static MediaController media(Context c) {
        try {
            MediaSessionManager m = (MediaSessionManager) c.getSystemService(Context.MEDIA_SESSION_SERVICE);
            List<MediaController> l = m.getActiveSessions(new ComponentName(c, NotifService.class));
            for (MediaController mc : l) {
                PlaybackState st = mc.getPlaybackState();
                if (st != null && st.getState() == PlaybackState.STATE_PLAYING) return mc;
            }
            return l.isEmpty() ? null : l.get(0);
        } catch (Exception e) {
            return null;
        }
    }
}
