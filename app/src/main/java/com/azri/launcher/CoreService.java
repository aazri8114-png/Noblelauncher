package com.azri.launcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.PlaybackState;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.service.notification.StatusBarNotification;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

/** Menjaga Dynamic Island, Control Center global, dan layar kunci tetap hidup. */
public class CoreService extends Service {
    static CoreService inst;

    private WindowManager wm;
    private IslandView island;
    private View anchor;
    private ControlCenter cc;
    private NotifPanel np;
    private View strip;
    private final Handler h = new Handler(Looper.getMainLooper());
    private int batt = -1;
    private boolean plugged;
    private NotifService.Hook hook;

    static void start(Context c) {
        if (!P.bool(c, "island", true) && !P.bool(c, "lock", false) && !P.bool(c, "strip", true)) {
            c.stopService(new Intent(c, CoreService.class));
            return;
        }
        try { c.startForegroundService(new Intent(c, CoreService.class)); } catch (Exception e) { }
    }

    static void openCC() {
        if (inst != null) inst.showCC();
    }

    static void openNotifs() {
        if (inst != null) inst.showNP();
    }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onCreate() {
        super.onCreate();
        inst = this;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        nm.createNotificationChannel(new NotificationChannel("core", "Noble Launcher", NotificationManager.IMPORTANCE_MIN));
        Notification n = new Notification.Builder(this, "core")
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle("Noble Launcher aktif")
                .setContentText("Dynamic Island, Control Center, dan Layar Kunci berjalan")
                .setOngoing(true)
                .build();
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(1, n);

        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_SCREEN_OFF);
        f.addAction(Intent.ACTION_POWER_CONNECTED);
        f.addAction(Intent.ACTION_POWER_DISCONNECTED);
        f.addAction(Intent.ACTION_BATTERY_CHANGED);
        registerReceiver(rx, f);

        hook = new NotifService.Hook() {
            @Override void posted(StatusBarNotification s) { onNotif(s); }
        };
        NotifService.hooks.add(hook);
        h.post(poll);
    }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        ensure();
        return START_STICKY;
    }

    @Override public void onDestroy() {
        super.onDestroy();
        inst = null;
        h.removeCallbacks(poll);
        try { unregisterReceiver(rx); } catch (Exception e) { }
        if (hook != null) NotifService.hooks.remove(hook);
        removeIsland();
        hideCC();
        hideNP();
    }

    private final BroadcastReceiver rx = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            String a = i.getAction();
            if (Intent.ACTION_SCREEN_OFF.equals(a)) launchLock();
            else if (Intent.ACTION_POWER_CONNECTED.equals(a)) { plugged = true; if (island != null && P.bool(c, "islandCharge", true)) island.showCharge(batt, true); }
            else if (Intent.ACTION_POWER_DISCONNECTED.equals(a)) plugged = false;
            else if (Intent.ACTION_BATTERY_CHANGED.equals(a)) {
                int l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), s = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                if (l >= 0) batt = l * 100 / s;
            }
        }
    };

    private void launchLock() {
        if (!P.bool(this, "lock", false) || !Settings.canDrawOverlays(this)) return;
        try {
            startActivity(new Intent(this, LockActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION | Intent.FLAG_ACTIVITY_CLEAR_TOP));
        } catch (Exception e) { }
    }

    private void onNotif(StatusBarNotification s) {
        if (island == null || !P.bool(this, "islandNotif", true)) return;
        Notification n = s.getNotification();
        if (s.isOngoing() || (n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
        if (s.getPackageName().equals(getPackageName())) return;
        try {
            android.content.pm.PackageManager pm = getPackageManager();
            String app = String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(s.getPackageName(), 0)));
            Bitmap ic = Apps.ios(pm.getApplicationIcon(s.getPackageName()), Ui.dp(48), 0);
            CharSequence t = n.extras.getCharSequence(Notification.EXTRA_TITLE);
            CharSequence x = n.extras.getCharSequence(Notification.EXTRA_TEXT);
            island.showNotif(app, t == null ? "" : t.toString(), x == null ? "" : x.toString(), ic, n.contentIntent);
        } catch (Exception e) { }
    }

    private final Runnable poll = new Runnable() {
        private String lastTitle = "";
        @Override public void run() {
            try {
                if (island != null) {
                    int info = P.num(CoreService.this, "islandInfo", 0);
                    if (info == 1) island.setIdleText(new java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(new java.util.Date()));
                    else if (info == 2 && batt >= 0) island.setIdleText(batt + "%");
                }
                if (island != null && P.bool(CoreService.this, "islandMusic", true)) {
                    MediaController mc = NotifService.media(CoreService.this);
                    boolean playing = false;
                    String t = "";
                    String artist = "";
                    Bitmap art = null;
                    if (mc != null) {
                        PlaybackState ps = mc.getPlaybackState();
                        playing = ps != null && ps.getState() == PlaybackState.STATE_PLAYING;
                        MediaMetadata md = mc.getMetadata();
                        if (md != null) {
                            CharSequence tt = md.getText(MediaMetadata.METADATA_KEY_TITLE);
                            CharSequence aa = md.getText(MediaMetadata.METADATA_KEY_ARTIST);
                            t = tt == null ? "Musik" : tt.toString();
                            artist = aa == null ? "" : aa.toString();
                            art = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
                            if (art == null) art = md.getBitmap(MediaMetadata.METADATA_KEY_ART);
                            if (art == null) art = md.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON);
                        }
                    }
                    if (playing && !t.equals(lastTitle)) island.showMedia(mc, t, artist, art);
                    lastTitle = playing ? t : "";
                    island.setMusic(playing, t, artist, art, mc);
                }
            } catch (Exception e) { }
            h.postDelayed(this, 1500);
        }
    };

    /** Contoh tampilan untuk menu Setelan: 0 notifikasi, 1 musik, 2 charger. */
    static void demo(int kind) {
        if (inst == null || inst.island == null) return;
        if (kind == 0) inst.island.showNotif("Noble", "Pesan baru", "Halo! Ini contoh Dynamic Island Noble.",
                Apps.ios(inst.getApplicationInfo().loadIcon(inst.getPackageManager()), Ui.dp(48), 0), null);
        else if (kind == 1) inst.island.showMedia(null, "Judul Lagu", "Nama Artis", null);
        else inst.island.showCharge(inst.batt >= 0 ? inst.batt : 80, true);
    }

    private void ensure() {
        removeIsland();
        if (!Settings.canDrawOverlays(this)) return;
        boolean wantIsland = P.bool(this, "island", true);
        if (P.bool(this, "strip", true)) addStrip();
        if (wantIsland) {
            island = new IslandView(this, P.bool(this, "islandAlways", true));
            island.ccOpener = this::showCC;
            WindowManager.LayoutParams lp = params(-2, -2);
            int y = Math.max(0, (Ui.statusH(this) - Ui.dp(34)) / 2 + Ui.dp(P.num(this, "islandY", 0)));
            lp.y = y;
            try { wm.addView(island, lp); } catch (Exception e) { island = null; }
        } else if (P.bool(this, "lock", false)) {
            // jangkar 1px supaya Android mengizinkan layar kunci muncul dari latar belakang
            anchor = new View(this);
            anchor.setBackgroundColor(0x01000000);
            WindowManager.LayoutParams lp = params(1, 1);
            lp.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
            try { wm.addView(anchor, lp); } catch (Exception e) { anchor = null; }
        }
    }

    private WindowManager.LayoutParams params(int w, int hh) {
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(w, hh,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        if (Build.VERSION.SDK_INT >= 28) lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        return lp;
    }

    private void removeIsland() {
        try { if (island != null) wm.removeView(island); } catch (Exception e) { }
        try { if (anchor != null) wm.removeView(anchor); } catch (Exception e) { }
        try { if (strip != null) wm.removeView(strip); } catch (Exception e) { }
        island = null;
        anchor = null;
        strip = null;
    }

    /** Strip transparan di status bar: geser turun dari kanan = Control Center, dari kiri = Notifikasi. */
    private void addStrip() {
        strip = new View(this);
        strip.setOnTouchListener(new View.OnTouchListener() {
            float x0, y0;
            boolean fired;
            @Override public boolean onTouch(View v, android.view.MotionEvent e) {
                int a = e.getActionMasked();
                if (a == android.view.MotionEvent.ACTION_DOWN) { x0 = e.getRawX(); y0 = e.getRawY(); fired = false; }
                else if (a == android.view.MotionEvent.ACTION_MOVE && !fired && e.getRawY() - y0 > Ui.dp(24)) {
                    fired = true;
                    if (x0 > Ui.sw() / 2f) showCC(); else showNP();
                }
                return true;
            }
        });
        WindowManager.LayoutParams lp = params(-1, Ui.statusH(this));
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.y = 0;
        try { wm.addView(strip, lp); } catch (Exception e) { strip = null; }
    }

    void showNP() {
        if (np != null || cc != null || !Settings.canDrawOverlays(this)) return;
        withBackdrop(() -> {
            if (np != null || cc != null) return;
            np = new NotifPanel(this, this::hideNP);
            try { wm.addView(np, overlayParams()); } catch (Exception e) { np = null; }
        });
    }

    private void hideNP() {
        try { if (np != null) wm.removeView(np); } catch (Exception e) { }
        np = null;
    }

    private WindowManager.LayoutParams overlayParams() {
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(-1, -1,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
        if (Build.VERSION.SDK_INT >= 31) {
            lp.flags |= WindowManager.LayoutParams.FLAG_BLUR_BEHIND;
            lp.setBlurBehindRadius(40);
        }
        if (Build.VERSION.SDK_INT >= 28) lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        return lp;
    }

    private boolean capturing;

    /** Ambil blur latar dulu (kalau Aksesibilitas aktif), baru tampilkan panel. */
    private void withBackdrop(final Runnable show) {
        ShadeService sh = ShadeService.inst;
        if (sh == null || capturing || !P.bool(this, "blur", true)) { Backdrop.shot = null; show.run(); return; }
        capturing = true;
        final Handler hd = new Handler(Looper.getMainLooper());
        final boolean[] fired = {false};
        final Runnable go = () -> { if (fired[0]) return; fired[0] = true; capturing = false; show.run(); };
        hd.postDelayed(go, 700);
        sh.shot(b -> { Backdrop.setShot(b); hd.post(go); });
    }

    void showCC() {
        if (cc != null || np != null || !Settings.canDrawOverlays(this)) return;
        withBackdrop(() -> {
            if (cc != null || np != null) return;
            cc = new ControlCenter(this, this::hideCC);
            try { wm.addView(cc, overlayParams()); } catch (Exception e) { cc = null; }
        });
    }

    private void hideCC() {
        try { if (cc != null) wm.removeView(cc); } catch (Exception e) { }
        cc = null;
    }
}
