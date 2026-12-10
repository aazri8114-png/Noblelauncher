package com.azri.launcher;

import android.animation.ValueAnimator;
import android.app.PendingIntent;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.media.session.MediaController;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.Interpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Random;

/**
 * Dynamic Island: pil yang melar sesuai kejadian (notifikasi, charger, musik).
 * Punya 6 gaya warna, 3 ukuran, isi pil saat diam, ekualizer, sampul album, dan 3 gaya animasi.
 */
class IslandView extends FrameLayout {
    static final int IDLE = 0, COMPACT = 1, BIG = 2;
    static final String[] STYLES = {"Klasik hitam", "Kaca", "Aurora", "Neon", "Sakura", "Putih"};

    /** Batang ekualizer kecil yang bergerak saat musik main. */
    static class Eq extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Random rnd = new Random();
        private final float[] h = {0.5f, 0.8f, 0.4f, 0.7f};
        private final Handler hd = new Handler(Looper.getMainLooper());
        private final Runnable tick = new Runnable() {
            @Override public void run() {
                for (int i = 0; i < h.length; i++) h[i] = 0.25f + rnd.nextFloat() * 0.75f;
                invalidate();
                if (isShown()) hd.postDelayed(this, 130);
            }
        };
        Eq(Context c) { super(c); p.setColor(0xFFFF375F); }
        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); hd.post(tick); }
        @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); hd.removeCallbacks(tick); }
        @Override protected void onVisibilityChanged(View v, int vis) {
            super.onVisibilityChanged(v, vis);
            hd.removeCallbacks(tick);
            if (vis == VISIBLE) hd.post(tick);
        }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), hh = getHeight(), bw = w / (h.length * 2 - 1);
            for (int i = 0; i < h.length; i++) {
                float bh = Math.max(bw, hh * h[i]);
                c.drawRoundRect(new RectF(i * 2 * bw, (hh - bh) / 2, i * 2 * bw + bw, (hh + bh) / 2), bw / 2, bw / 2, p);
            }
        }
    }

    private int mode = IDLE, curW, curH;
    private boolean media, always, musicPlaying, compactMusic;
    private String musicTitle = "", musicArtist = "";
    private Bitmap musicArt;
    private MediaController mc;
    private final GradientDrawable bg;
    private final ImageView icon;
    private final TextView title, sub, right, idleTxt;
    private final Eq eq;
    private final LinearLayout ctl;
    private final GlyphView gPlay;
    private PendingIntent open;
    private ValueAnimator anim;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable collapse = this::toBase;
    private float y0;
    private final int idleW, idleInfo, animStyle;
    private final boolean showEq, showArt;
    Runnable ccOpener;

    IslandView(Context c, boolean always) {
        super(c);
        this.always = always;
        int[] sizes = {92, 112, 140};
        idleW = Ui.dp(sizes[Math.max(0, Math.min(2, P.num(c, "islandSize", 1)))]);
        idleInfo = P.num(c, "islandInfo", 0);
        animStyle = P.num(c, "islandAnim", 0);
        showEq = P.bool(c, "islandEq", true);
        showArt = P.bool(c, "islandArt", true);

        int st = P.num(c, "islandStyle", 0);
        int tMain = 0xFFFFFFFF, tSub = 0xFFB0B0B8;
        GradientDrawable g;
        switch (st) {
            case 1:
                g = Ui.rect(0xE61C1C1E, 17);
                g.setStroke(Math.max(1, Ui.dp(1)), 0x66FFFFFF);
                break;
            case 2:
                g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{0xFF0A84FF, 0xFFBF5AF2, 0xFFFF375F});
                tSub = 0xFFEDE7FF;
                break;
            case 3:
                g = Ui.rect(0xFF000000, 17);
                g.setStroke(Math.max(2, Ui.dp(1.6f)), 0xFF64D2FF);
                break;
            case 4:
                g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{0xFFFF7EB3, 0xFFFF375F});
                tSub = 0xFFFFE3EC;
                break;
            case 5:
                g = Ui.rect(0xFFF2F2F7, 17);
                tMain = 0xFF1C1C1E;
                tSub = 0xFF636366;
                break;
            default:
                g = Ui.rect(0xFF000000, 17);
        }
        bg = g;
        setBackground(bg);

        icon = new ImageView(c);
        title = Ui.tv(c, "", 13, tMain, true);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        sub = Ui.tv(c, "", 12, tSub, false);
        sub.setSingleLine(true);
        sub.setEllipsize(TextUtils.TruncateAt.END);
        right = Ui.tv(c, "", 13, st == 5 ? 0xFF1FA84A : 0xFF30D158, true);
        idleTxt = Ui.tv(c, "", 12, tMain, true);
        idleTxt.setGravity(Gravity.CENTER);
        eq = new Eq(c);
        ctl = new LinearLayout(c);
        GlyphView pv = new GlyphView(c, "prev"), nx = new GlyphView(c, "next");
        gPlay = new GlyphView(c, "pause");
        for (GlyphView gv : new GlyphView[]{pv, gPlay, nx}) {
            gv.fg = tMain;
            gv.scale = 0.5f;
            ctl.addView(gv, new LinearLayout.LayoutParams(Ui.dp(52), Ui.dp(34)));
        }
        pv.setOnClickListener(v -> { if (mc != null) mc.getTransportControls().skipToPrevious(); });
        nx.setOnClickListener(v -> { if (mc != null) mc.getTransportControls().skipToNext(); });
        gPlay.setOnClickListener(v -> {
            if (mc == null) return;
            android.media.session.PlaybackState ps = mc.getPlaybackState();
            if (ps != null && ps.getState() == android.media.session.PlaybackState.STATE_PLAYING) mc.getTransportControls().pause();
            else mc.getTransportControls().play();
        });
        addView(icon, new FrameLayout.LayoutParams(Ui.dp(24), Ui.dp(24)));
        addView(title, new FrameLayout.LayoutParams(-1, -2));
        addView(sub, new FrameLayout.LayoutParams(-1, -2));
        addView(right, new FrameLayout.LayoutParams(-2, -2));
        addView(idleTxt, new FrameLayout.LayoutParams(-1, -1));
        addView(eq, new FrameLayout.LayoutParams(Ui.dp(20), Ui.dp(16)));
        addView(ctl, new FrameLayout.LayoutParams(-2, -2));
        curW = tw();
        curH = th();
        bg.setCornerRadius(Math.min(curH / 2f, Ui.dp(32)));
        layoutChildren();
        updateVis();
    }

    private int tw() {
        int maxW = Ui.sw() - Ui.dp(24);
        return mode == IDLE ? idleW : mode == COMPACT ? Ui.dp(214) : Math.min(Ui.dp(344), maxW);
    }

    private int th() { return mode == BIG ? Ui.dp(media ? 128 : 84) : Ui.dp(34); }

    private void layoutChildren() {
        boolean big = mode == BIG, compact = mode == COMPACT, bigMedia = big && media;
        int is = Ui.dp(bigMedia ? 46 : 24);
        FrameLayout.LayoutParams ip = (FrameLayout.LayoutParams) icon.getLayoutParams();
        ip.width = ip.height = is;
        ip.gravity = Gravity.TOP | Gravity.START;
        ip.leftMargin = Ui.dp(big ? 14 : 12);
        ip.topMargin = Ui.dp(big ? 14 : 5);
        icon.setLayoutParams(ip);
        icon.setVisibility(mode != IDLE && icon.getDrawable() != null ? VISIBLE : GONE);

        int tl = Ui.dp(bigMedia ? 70 : big ? 48 : 44);
        FrameLayout.LayoutParams tp = (FrameLayout.LayoutParams) title.getLayoutParams();
        tp.gravity = Gravity.TOP | Gravity.START;
        tp.leftMargin = tl;
        tp.rightMargin = Ui.dp(compact ? 56 : 14);
        tp.topMargin = Ui.dp(big ? 14 : 7);
        title.setLayoutParams(tp);
        title.setTextSize(big ? 15 : 13);
        title.setVisibility(mode == IDLE ? GONE : VISIBLE);

        FrameLayout.LayoutParams sp = (FrameLayout.LayoutParams) sub.getLayoutParams();
        sp.gravity = Gravity.TOP | Gravity.START;
        sp.leftMargin = tl;
        sp.rightMargin = Ui.dp(14);
        sp.topMargin = Ui.dp(bigMedia ? 38 : 36);
        sub.setLayoutParams(sp);
        sub.setVisibility(big ? VISIBLE : GONE);

        FrameLayout.LayoutParams rp = (FrameLayout.LayoutParams) right.getLayoutParams();
        rp.gravity = Gravity.TOP | Gravity.END;
        rp.rightMargin = Ui.dp(16);
        rp.topMargin = Ui.dp(7);
        right.setLayoutParams(rp);
        right.setVisibility(compact && !compactMusic && right.getText().length() > 0 ? VISIBLE : GONE);

        FrameLayout.LayoutParams ep = (FrameLayout.LayoutParams) eq.getLayoutParams();
        ep.gravity = Gravity.TOP | Gravity.END;
        ep.rightMargin = Ui.dp(18);
        ep.topMargin = Ui.dp(9);
        eq.setLayoutParams(ep);
        eq.setVisibility(compact && compactMusic && showEq ? VISIBLE : GONE);

        idleTxt.setVisibility(mode == IDLE && idleInfo > 0 && idleTxt.getText().length() > 0 ? VISIBLE : GONE);

        FrameLayout.LayoutParams cp = (FrameLayout.LayoutParams) ctl.getLayoutParams();
        cp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        cp.bottomMargin = Ui.dp(10);
        ctl.setLayoutParams(cp);
        ctl.setVisibility(bigMedia ? VISIBLE : GONE);
    }

    private void updateVis() { setVisibility(mode == IDLE && !always ? GONE : VISIBLE); }

    private Interpolator interp() {
        if (animStyle == 1) return new DecelerateInterpolator(1.8f);
        if (animStyle == 2) return new OvershootInterpolator(2.3f);
        return new OvershootInterpolator(0.8f);
    }

    private void setMode(int m, boolean isMedia) {
        mode = m;
        media = isMedia;
        layoutChildren();
        updateVis();
        final int fw = curW, fh = curH, tW = tw(), tH = th();
        if (anim != null) anim.cancel();
        anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(animStyle == 1 ? 340 : 440);
        anim.setInterpolator(interp());
        anim.addUpdateListener(a -> {
            float t = (float) a.getAnimatedValue();
            curW = Math.round(fw + (tW - fw) * t);
            curH = Math.max(Ui.dp(20), Math.round(fh + (tH - fh) * t));
            bg.setCornerRadius(Math.min(curH / 2f, Ui.dp(32)));
            requestLayout();
        });
        anim.start();
    }

    private void setIcon(Bitmap art) {
        icon.setImageBitmap(showArt && art != null ? Ui.rounded(art, Ui.dp(48), Ui.dp(10)) : Glyphs.bmp("note", Ui.dp(48), 0xFFFF375F));
    }

    private void fillMusicCompact() {
        compactMusic = true;
        setIcon(musicArt);
        title.setText(musicTitle);
        right.setText("");
    }

    private void toBase() {
        if (musicPlaying) { fillMusicCompact(); setMode(COMPACT, false); }
        else setMode(IDLE, false);
    }

    private void schedule(long ms) {
        h.removeCallbacks(collapse);
        h.postDelayed(collapse, ms);
    }

    void setIdleText(String s) {
        if (idleInfo == 0) return;
        if (!s.contentEquals(idleTxt.getText())) {
            idleTxt.setText(s);
            if (mode == IDLE) layoutChildren();
        }
    }

    void showCharge(int pct, boolean plugged) {
        mc = null; open = null; compactMusic = false;
        icon.setImageBitmap(Glyphs.bmp("bolt", Ui.dp(48), 0xFF30D158));
        title.setText(plugged ? "Mengisi daya" : "Baterai");
        right.setText(pct >= 0 ? pct + "%" : "");
        setMode(COMPACT, false);
        schedule(3500);
    }

    void showNotif(String app, String t, String x, Bitmap ic, PendingIntent pi) {
        mc = null;
        open = pi;
        compactMusic = false;
        icon.setImageBitmap(ic);
        title.setText(t == null || t.isEmpty() ? app : t);
        sub.setText(x == null || x.isEmpty() ? app : x);
        setMode(BIG, false);
        schedule(5000);
    }

    void showMedia(MediaController m, String t, String artist, Bitmap art) {
        mc = m;
        open = null;
        setIcon(art);
        title.setText(t);
        sub.setText(artist);
        setMode(BIG, true);
        schedule(5000);
    }

    /** Dipanggil berkala oleh service: kabari kalau musik mulai/berhenti/ganti. */
    void setMusic(boolean playing, String t, String artist, Bitmap art, MediaController m) {
        boolean changed = playing != musicPlaying || !t.equals(musicTitle);
        musicPlaying = playing;
        musicTitle = t;
        musicArtist = artist;
        musicArt = art;
        if (playing) mc = m;
        if (changed && (mode == IDLE || (mode == COMPACT && compactMusic))) toBase();
    }

    @Override protected void onMeasure(int w, int hh) {
        super.onMeasure(MeasureSpec.makeMeasureSpec(curW, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(curH, MeasureSpec.EXACTLY));
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) { y0 = e.getRawY(); return true; }
        if (a == MotionEvent.ACTION_UP) {
            float dy = e.getRawY() - y0;
            if (dy > Ui.dp(36)) { if (ccOpener != null) ccOpener.run(); }
            else if (Math.abs(dy) < Ui.dp(12)) click();
            return true;
        }
        return true;
    }

    private void click() {
        if (mode == COMPACT && compactMusic) {
            showMedia(mc, musicTitle, musicArtist, musicArt);
        } else if (mode == BIG) {
            try { if (open != null) open.send(); } catch (Exception e) { }
            h.removeCallbacks(collapse);
            toBase();
        }
    }
}
