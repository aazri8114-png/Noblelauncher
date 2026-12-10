package com.azri.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.PlaybackState;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Pemutar musik layar kunci ala iOS: sampul, judul, lirik berjalan, progres, kontrol, volume. */
class LockPlayer extends FrameLayout {
    /** Bar tipis yang bisa diseret (progres lagu dan volume). */
    static class Bar extends View {
        interface Cb { void on(float v, boolean done); }
        float v;
        boolean drag;
        Cb cb;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Bar(Context c) { super(c); }
        void set(float x) { if (!drag) { v = Math.max(0, Math.min(1, x)); invalidate(); } }
        @Override public boolean onTouchEvent(MotionEvent e) {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) getParent().requestDisallowInterceptTouchEvent(true);
            drag = a != MotionEvent.ACTION_UP && a != MotionEvent.ACTION_CANCEL;
            v = Math.max(0, Math.min(1, e.getX() / getWidth()));
            invalidate();
            if (cb != null) cb.on(v, !drag);
            return true;
        }
        @Override protected void onDraw(Canvas c) {
            float h = Ui.dp(drag ? 10 : 6), cy = getHeight() / 2f, w = getWidth();
            p.setColor(0x4DFFFFFF);
            c.drawRoundRect(new RectF(0, cy - h / 2, w, cy + h / 2), h / 2, h / 2, p);
            p.setColor(0xFFFFFFFF);
            c.drawRoundRect(new RectF(0, cy - h / 2, Math.max(h, w * v), cy + h / 2), h / 2, h / 2, p);
        }
    }

    private final Context c;
    private final ImageView art;
    private final TextView title, artist, tNow, tLeft, close;
    private final LinearLayout lines;
    private final ScrollView sv;
    private final Bar prog, vol;
    private final GlyphView play;
    private String track = "";
    private long[] times = new long[0];
    private String[] texts = new String[0];
    private boolean synced;
    private int cur = -2;
    private boolean dismissed;
    private String dismissedTrack = "";

    LockPlayer(Context ctx) {
        super(ctx);
        c = ctx;
        setBackgroundColor(0xFF101014);
        setClickable(true);
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Ui.dp(24), Ui.statusH(c) + Ui.dp(26), Ui.dp(24), Ui.dp(26));
        addView(col, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout top = new LinearLayout(c);
        top.setGravity(Gravity.CENTER_VERTICAL);
        art = new ImageView(c);
        top.addView(art, new LinearLayout.LayoutParams(Ui.dp(62), Ui.dp(62)));
        LinearLayout tx = new LinearLayout(c);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(Ui.dp(14), 0, Ui.dp(8), 0);
        title = Ui.tv(c, "", 19, 0xFFFFFFFF, true);
        title.setSingleLine(true);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        artist = Ui.tv(c, "", 16, 0xB3FFFFFF, false);
        artist.setSingleLine(true);
        artist.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tx.addView(title);
        tx.addView(artist);
        top.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        close = Ui.tv(c, "✕", 18, 0x99FFFFFF, true);
        close.setPadding(Ui.dp(10), Ui.dp(6), Ui.dp(2), Ui.dp(6));
        close.setOnClickListener(v -> { dismissed = true; dismissedTrack = track; setVisibility(GONE); });
        top.addView(close);
        col.addView(top, new LinearLayout.LayoutParams(-1, -2));

        sv = new ScrollView(c);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOnTouchListener((v, e) -> false);
        lines = new LinearLayout(c);
        lines.setOrientation(LinearLayout.VERTICAL);
        lines.setPadding(0, Ui.dp(40), 0, Ui.dp(120));
        sv.addView(lines, new FrameLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, 0, 1);
        sp.topMargin = Ui.dp(10);
        col.addView(sv, sp);

        prog = new Bar(c);
        prog.cb = (v, done) -> { if (done) seekTo(v); };
        col.addView(prog, new LinearLayout.LayoutParams(-1, Ui.dp(24)));
        LinearLayout times = new LinearLayout(c);
        tNow = Ui.tv(c, "0:00", 12, 0xB3FFFFFF, false);
        tLeft = Ui.tv(c, "-0:00", 12, 0xB3FFFFFF, false);
        tLeft.setGravity(Gravity.END);
        times.addView(tNow, new LinearLayout.LayoutParams(0, -2, 1));
        times.addView(tLeft, new LinearLayout.LayoutParams(0, -2, 1));
        col.addView(times, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout ctl = new LinearLayout(c);
        ctl.setGravity(Gravity.CENTER);
        GlyphView prev = new GlyphView(c, "prev"), next = new GlyphView(c, "next");
        play = new GlyphView(c, "pause");
        prev.scale = next.scale = 0.5f;
        play.scale = 0.55f;
        prev.setOnClickListener(v -> { MediaController m = NotifService.media(c); if (m != null) m.getTransportControls().skipToPrevious(); });
        next.setOnClickListener(v -> { MediaController m = NotifService.media(c); if (m != null) m.getTransportControls().skipToNext(); });
        play.setOnClickListener(v -> {
            MediaController m = NotifService.media(c);
            if (m == null) return;
            PlaybackState ps = m.getPlaybackState();
            if (ps != null && ps.getState() == PlaybackState.STATE_PLAYING) m.getTransportControls().pause();
            else m.getTransportControls().play();
        });
        ctl.addView(prev, new LinearLayout.LayoutParams(Ui.dp(64), Ui.dp(56)));
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(Ui.dp(84), Ui.dp(72));
        pp.leftMargin = pp.rightMargin = Ui.dp(14);
        ctl.addView(play, pp);
        ctl.addView(next, new LinearLayout.LayoutParams(Ui.dp(64), Ui.dp(56)));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
        cp.topMargin = Ui.dp(6);
        col.addView(ctl, cp);

        LinearLayout vr = new LinearLayout(c);
        vr.setGravity(Gravity.CENTER_VERTICAL);
        GlyphView vl = new GlyphView(c, "vol");
        vl.setClickable(false);
        vl.scale = 0.7f;
        vr.addView(vl, new LinearLayout.LayoutParams(Ui.dp(22), Ui.dp(22)));
        vol = new Bar(c);
        final AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        vol.set(am.getStreamVolume(AudioManager.STREAM_MUSIC) / (float) am.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
        vol.cb = (v, done) -> am.setStreamVolume(AudioManager.STREAM_MUSIC, Math.round(v * am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)), 0);
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(0, Ui.dp(24), 1);
        vp.leftMargin = Ui.dp(12);
        vr.addView(vol, vp);
        LinearLayout.LayoutParams vrp = new LinearLayout.LayoutParams(-1, -2);
        vrp.topMargin = Ui.dp(10);
        vrp.bottomMargin = Ui.dp(14);
        col.addView(vr, vrp);

        View bar = new View(c);
        bar.setBackground(Ui.rect(0x80FFFFFF, 3));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(Ui.dp(134), Ui.dp(5));
        bp.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(bar, bp);
    }

    /** Latar pemutar: warna rata-rata sampul, digelapkan, seperti iOS. */
    private void tint(Bitmap b) {
        int top = 0xFF3A2A5A;
        try {
            if (b != null) {
                Bitmap one = Bitmap.createScaledBitmap(b, 1, 1, true);
                int px = one.getPixel(0, 0);
                float[] hsv = new float[3];
                android.graphics.Color.colorToHSV(px, hsv);
                hsv[1] = Math.min(1f, hsv[1] * 1.1f);
                hsv[2] = Math.min(0.42f, Math.max(0.25f, hsv[2] * 0.5f));
                top = android.graphics.Color.HSVToColor(hsv);
            }
        } catch (Exception e) { }
        setBackground(new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, new int[]{top, 0xFF0A0A0D}));
    }

    private static String fmt(long ms) {
        long s = Math.max(0, ms / 1000);
        return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
    }

    private void seekTo(float frac) {
        MediaController m = NotifService.media(c);
        if (m == null || m.getMetadata() == null) return;
        long d = m.getMetadata().getLong(MediaMetadata.METADATA_KEY_DURATION);
        if (d > 0) m.getTransportControls().seekTo((long) (d * frac));
    }

    private void showLines(String[] l, String msg) {
        lines.removeAllViews();
        if (l.length == 0) {
            TextView t = Ui.tv(c, msg, 20, 0x99FFFFFF, true);
            t.setGravity(Gravity.CENTER);
            lines.addView(t, new LinearLayout.LayoutParams(-1, -2));
            return;
        }
        for (String s : l) {
            TextView t = Ui.tv(c, s, 25, 0xFFFFFFFF, true);
            t.setAlpha(synced ? 0.32f : 0.85f);
            t.setPadding(0, Ui.dp(9), 0, Ui.dp(9));
            lines.addView(t, new LinearLayout.LayoutParams(-1, -2));
        }
    }

    /** Segarkan tampilan. Mengembalikan true kalau ada musik yang layak ditampilkan. */
    boolean update() {
        MediaController m = NotifService.media(c);
        if (m == null) return false;
        PlaybackState ps = m.getPlaybackState();
        MediaMetadata md = m.getMetadata();
        if (ps == null || md == null) return false;
        int st = ps.getState();
        if (st != PlaybackState.STATE_PLAYING && st != PlaybackState.STATE_PAUSED && st != PlaybackState.STATE_BUFFERING) return false;
        CharSequence tt = md.getText(MediaMetadata.METADATA_KEY_TITLE), aa = md.getText(MediaMetadata.METADATA_KEY_ARTIST);
        if (tt == null) return false;
        String t = tt.toString(), a = aa == null ? "" : aa.toString();
        String key = t + "|" + a;
        if (dismissed && key.equals(dismissedTrack)) return false;
        if (!key.equals(track)) {
            track = key;
            dismissed = false;
            cur = -2;
            title.setText(t);
            artist.setText(a);
            Bitmap b = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
            if (b == null) b = md.getBitmap(MediaMetadata.METADATA_KEY_ART);
            if (b == null) b = md.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON);
            tint(b);
            art.setImageBitmap(b != null ? Ui.rounded(b, Ui.dp(62), Ui.dp(12)) : Glyphs.bmp("note", Ui.dp(62), 0xFFFF375F));
            texts = new String[0];
            times = new long[0];
            synced = false;
            showLines(texts, "Mencari lirik...");
            final String fk = key;
            Lyrics.fetch(t, a, md.getLong(MediaMetadata.METADATA_KEY_DURATION), (ts, ls, sy) -> {
                if (!fk.equals(track)) return;
                times = ts; texts = ls; synced = sy; cur = -2;
                showLines(ls, "Lirik tidak ditemukan");
            });
        }
        boolean playing = st == PlaybackState.STATE_PLAYING;
        play.setName(playing ? "pause" : "play");
        long pos = ps.getPosition();
        if (playing) pos += (long) ((SystemClock.elapsedRealtime() - ps.getLastPositionUpdateTime()) * ps.getPlaybackSpeed());
        long dur = md.getLong(MediaMetadata.METADATA_KEY_DURATION);
        if (dur > 0) {
            prog.set(pos / (float) dur);
            tNow.setText(fmt(pos));
            tLeft.setText("-" + fmt(dur - pos));
        }
        if (synced && times.length > 0) {
            int idx = -1;
            for (int i = 0; i < times.length; i++) if (times[i] <= pos + 200) idx = i; else break;
            if (idx != cur) {
                cur = idx;
                for (int i = 0; i < lines.getChildCount(); i++) {
                    View v = lines.getChildAt(i);
                    v.animate().alpha(i == idx ? 1f : 0.32f).setDuration(220).start();
                }
                if (idx >= 0 && idx < lines.getChildCount()) {
                    final View v = lines.getChildAt(idx);
                    sv.smoothScrollTo(0, Math.max(0, v.getTop() - sv.getHeight() / 3));
                }
            }
        }
        return true;
    }
}
