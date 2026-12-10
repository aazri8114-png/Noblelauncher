package com.azri.launcher;

import android.app.NotificationManager;
import android.bluetooth.BluetoothAdapter;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.hardware.camera2.CameraManager;
import android.location.LocationManager;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.PlaybackState;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.AlarmClock;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;
import android.os.PowerManager;
import android.widget.TextView;

/** Control Center ala iOS. Dipakai di dalam Home dan sebagai jendela overlay global. */
class ControlCenter extends FrameLayout {
    static boolean torchOn;

    private final Context c;
    private final Runnable close;
    private final Handler h = new Handler(Looper.getMainLooper());
    private LinearLayout panel;
    private ScrollView sc;
    private Pill saver, ringer, awake, wifi, bt, plane, data, dnd;
    private GlyphView rot, torch, loc, mPlay;
    private int cell, gap, big;
    private VSlider bright, vol;
    private TextView mTitle, mSub;
    private boolean writeAsked;
    private float downY;
    private boolean swiping;

    ControlCenter(Context ctx, Runnable close) {
        super(ctx);
        this.c = ctx;
        this.close = close;
        setBackground(Backdrop.full(true, 0x59000000));
        setFocusableInTouchMode(true);

        int g = Ui.dp(12), pad = Ui.dp(22);
        cell = (Ui.sw() - 2 * pad - 3 * g) / 4;
        big = cell * 2 + g;
        gap = g;

        panel = new LinearLayout(c);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(pad, Ui.statusH(c) + Ui.dp(10), pad, Ui.dp(30));
        sc = new ScrollView(c);
        sc.setVerticalScrollBarEnabled(false);
        sc.addView(panel, new FrameLayout.LayoutParams(-1, -2));
        addView(sc, new FrameLayout.LayoutParams(-1, -1));

        // Kepala: + di kiri, tombol daya di kanan
        FrameLayout hd = new FrameLayout(c);
        GlyphView plus = new GlyphView(c, "plus");
        plus.scale = 0.55f;
        plus.setOnClickListener(v -> open(new Intent(c, SettingsActivity.class)));
        GlyphView pw = new GlyphView(c, "power");
        pw.scale = 0.55f;
        pw.setOnClickListener(v -> screenAction(true));
        hd.addView(plus, new FrameLayout.LayoutParams(Ui.dp(44), Ui.dp(44), Gravity.START | Gravity.CENTER_VERTICAL));
        hd.addView(pw, new FrameLayout.LayoutParams(Ui.dp(44), Ui.dp(44), Gravity.END | Gravity.CENTER_VERTICAL));
        panel.addView(hd, new LinearLayout.LayoutParams(-1, Ui.dp(48)));

        // Baris 1 dan 2: pil lebar
        wifi = pill("wifi", "Wi-Fi", 0xFF0A84FF, false, () -> open(Build.VERSION.SDK_INT >= 29
                ? new Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY) : new Intent(Settings.ACTION_WIFI_SETTINGS)));
        wifi.subOnlyOff = true;
        data = pill("data", "Data seluler", 0xFF30D158, false, () -> open(Build.VERSION.SDK_INT >= 29
                ? new Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY) : new Intent(Settings.ACTION_DATA_ROAMING_SETTINGS)));
        try {
            String op = ((android.telephony.TelephonyManager) c.getSystemService(Context.TELEPHONY_SERVICE)).getNetworkOperatorName();
            if (op != null && !op.trim().isEmpty()) data.setTitle(op);
        } catch (Exception e) { }
        Pill hot = pill("hotspot", "Hotspot pribadi", 0xFF30D158, true, () -> open(new Intent("android.settings.TETHER_SETTINGS")));
        bt = pill("bt", "Bluetooth", 0xFF0A84FF, false, () -> open(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));
        pillRow(wifi, data);
        pillRow(hot, bt);

        // Blok tengah: kiri (bulat, slider, bulat), tengah (musik, jangan ganggu, pesawat), kanan (bulat, slider, bulat)
        rot = round("rotate", () -> toggleRotate());
        loc = round("pin", () -> open(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)));
        GlyphView calc = round("calc", () -> shortcut(0));
        torch = round("torch", () -> { torchOn = !torchOn; torch(c, torchOn); refresh(); });
        bright = new VSlider(c, "sun");
        bright.cb = v -> setBright(v);
        vol = new VSlider(c, "vol");
        vol.cb = v -> setVol(v);
        dnd = pill("moon", "Jangan Ganggu", 0xFF5E5CE6, false, () -> toggleDnd());
        plane = pill("plane", "Mode Pesawat", 0xFFFF9F0A, false, () -> open(new Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)));

        LinearLayout blk = new LinearLayout(c);
        blk.addView(column(rot, bright, loc), new LinearLayout.LayoutParams(cell, -2));
        LinearLayout mid = new LinearLayout(c);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.addView(mediaBlock(), new LinearLayout.LayoutParams(big, big));
        LinearLayout.LayoutParams m2 = new LinearLayout.LayoutParams(big, cell);
        m2.topMargin = g;
        mid.addView(dnd, m2);
        mid.addView(plane, m2);
        LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(big, -2);
        ml.leftMargin = g;
        blk.addView(mid, ml);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(cell, -2);
        rl.leftMargin = g;
        blk.addView(column(calc, vol, torch), rl);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.topMargin = g;
        panel.addView(blk, bp);

        // Baris bawah
        saver = pill("battery", "Mode Hemat Daya", 0xFFFFD60A, false, () -> open(new Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)));
        pillRow(saver, pill("shot", "Tangkapan Layar", 0xFF0A84FF, true, () -> screenAction(false)));
        awake = pill("eye", "Layar Tetap Nyala", 0xFF30D158, false, () -> toggleAwake());
        pillRow(awake, pill("lock", "Kunci Layar", 0xFFFF453A, true, () -> screenAction(true)));
        ringer = pill("bell", "Mode Senyap", 0xFFFF9F0A, false, () -> toggleRinger());
        pillRow(ringer, pill("cast", "Cast Layar", 0xFF0A84FF, true, () -> open(new Intent(Settings.ACTION_CAST_SETTINGS))));
        pillRow(pill("camera", "Kamera", 0xFF0A84FF, true, () -> shortcut(2)), pill("timer", "Timer", 0xFFFF9F0A, true, () -> shortcut(1)));
        pillRow(pill("timer", "Alarm", 0xFFFF9F0A, true, () -> open(new Intent(AlarmClock.ACTION_SHOW_ALARMS))),
                pill("gear", "Pengaturan", 0xFF8E8E93, true, () -> shortcut(3)));

        TextView hint = Ui.tv(c, "Geser ke atas untuk menutup", 12, 0x80FFFFFF, false);
        hint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.topMargin = Ui.dp(18);
        panel.addView(hint, hp);

        AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        vol.setValue(am.getStreamVolume(AudioManager.STREAM_MUSIC) / (float) am.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
        try {
            bright.setValue(Settings.System.getInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 128) / 255f);
        } catch (Exception e) { }
    }

    private Pill pill(String glyph, String title, int color, boolean plain, Runnable r) {
        return new Pill(c, glyph, title, color, cell, plain, r);
    }

    private void pillRow(Pill a, Pill b) {
        LinearLayout r = new LinearLayout(c);
        r.addView(a, new LinearLayout.LayoutParams(big, cell));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(big, cell);
        bp.leftMargin = gap;
        r.addView(b, bp);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
        rp.topMargin = gap;
        panel.addView(r, rp);
    }

    /** Tombol bulat: putih saat nyala dengan ikon gelap. */
    private GlyphView round(String glyph, Runnable r) {
        GlyphView t = new GlyphView(c, glyph);
        t.bgMode = 1;
        t.onColor = 0xFFFFFFFF;
        t.darkOn = true;
        t.scale = 0.46f;
        t.setOnClickListener(v -> r.run());
        return t;
    }

    /** Kolom: bulat atas, slider tinggi di tengah, bulat bawah. */
    private LinearLayout column(View top, View slider, View bottom) {
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(top, new LinearLayout.LayoutParams(cell, cell));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(cell, big);
        sp.topMargin = gap;
        col.addView(slider, sp);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(cell, cell);
        bp.topMargin = gap;
        col.addView(bottom, bp);
        return col;
    }

    /** Pil Control Center: ikon + judul + status. Menyala = putih dengan ikon berwarna. */
    static class Pill extends LinearLayout {
        final GlyphView ic;
        final TextView t, s;
        final int onColor, rDp;
        boolean on, plain, subOnlyOff, inited;

        Pill(Context c, String glyph, String title, int onColor, int cell, boolean plain, Runnable r) {
            super(c);
            this.onColor = onColor;
            this.plain = plain;
            rDp = Math.round(cell / 2f / c.getResources().getDisplayMetrics().density);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setPadding((int) (cell * 0.22f), 0, (int) (cell * 0.16f), 0);
            ic = new GlyphView(c, glyph);
            ic.setClickable(false);
            ic.setOnTouchListener(null);
            ic.scale = 0.95f;
            int is = (int) (cell * 0.42f);
            addView(ic, new LinearLayout.LayoutParams(is, is));
            LinearLayout col = new LinearLayout(c);
            col.setOrientation(VERTICAL);
            col.setGravity(Gravity.CENTER_VERTICAL);
            t = Ui.tv(c, title, 13, 0xFFFFFFFF, true);
            t.setMaxLines(2);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            s = Ui.tv(c, "", 12, 0xB3FFFFFF, false);
            s.setSingleLine();
            col.addView(t);
            col.addView(s);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1);
            cp.leftMargin = (int) (cell * 0.14f);
            addView(col, cp);
            setClickable(true);
            setOnClickListener(v -> r.run());
            setOnTouchListener((v, e) -> {
                int a = e.getActionMasked();
                if (a == MotionEvent.ACTION_DOWN) v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(80).start();
                else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) v.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
                return false;
            });
            set(false, plain ? "" : "Mati");
        }

        void setTitle(String x) { t.setText(x); }

        void set(boolean on, String sub) {
            boolean changed = !inited || this.on != on;
            this.on = on;
            inited = true;
            if (changed) {
                setBackground(on ? Ui.rect(0xF5FFFFFF, rDp) : Ui.glass(rDp));
                t.setTextColor(on ? 0xFF1C1C1E : 0xFFFFFFFF);
                s.setTextColor(on ? 0x99000000 : 0xB3FFFFFF);
                ic.fg = on ? onColor : 0xFFFFFFFF;
                ic.invalidate();
            }
            s.setText(sub);
            s.setVisibility(sub.isEmpty() ? GONE : VISIBLE);
        }

        void setOn(boolean on) { set(on, plain ? "" : (on ? (subOnlyOff ? "" : "Nyala") : "Mati")); }
    }

    private void toggleRinger() {
        AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        try {
            am.setRingerMode(am.getRingerMode() == AudioManager.RINGER_MODE_NORMAL ? AudioManager.RINGER_MODE_VIBRATE : AudioManager.RINGER_MODE_NORMAL);
        } catch (Exception e) { }
        refresh();
    }

    private void toggleAwake() {
        if (!Settings.System.canWrite(c)) { askWrite(); return; }
        ContentResolver cr = c.getContentResolver();
        int cur = Settings.System.getInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, 30000);
        Settings.System.putInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, cur >= 300000 ? 30000 : 600000);
        refresh();
    }

    private void screenAction(boolean lock) {
        if (ShadeService.inst == null || Build.VERSION.SDK_INT < 28) {
            Toast.makeText(c, "Aktifkan Aksesibilitas Noble dulu di Setelan Noble", Toast.LENGTH_LONG).show();
            return;
        }
        close.run();
        h.postDelayed(() -> {
            if (ShadeService.inst != null) ShadeService.inst.performGlobalAction(lock
                    ? android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN
                    : android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT);
        }, 450);
    }

    private GlyphView tile(String glyph, int on, int mode, Runnable r) {
        GlyphView t = new GlyphView(c, glyph);
        t.bgMode = mode;
        t.onColor = on;
        t.scale = mode == 1 ? 0.46f : 0.42f;
        t.setOnClickListener(v -> r.run());
        return t;
    }

    private View mediaBlock() {
        LinearLayout b = new LinearLayout(c);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setBackground(Ui.glass(32));
        b.setPadding(Ui.dp(16), Ui.dp(14), Ui.dp(16), Ui.dp(10));
        FrameLayout top = new FrameLayout(c);
        GlyphView art = new GlyphView(c, "note");
        art.bgMode = 2;
        art.rad = 10;
        art.scale = 0.5f;
        art.setClickable(false);
        art.setOnTouchListener(null);
        top.addView(art, new FrameLayout.LayoutParams(Ui.dp(38), Ui.dp(38), Gravity.START));
        GlyphView ap = new GlyphView(c, "cast");
        ap.scale = 0.5f;
        ap.fg = 0xB3FFFFFF;
        ap.setClickable(false);
        ap.setOnTouchListener(null);
        top.addView(ap, new FrameLayout.LayoutParams(Ui.dp(32), Ui.dp(32), Gravity.END));
        b.addView(top, new LinearLayout.LayoutParams(-1, Ui.dp(40)));
        b.addView(new View(c), new LinearLayout.LayoutParams(-1, Ui.dp(8)));
        mTitle = Ui.tv(c, "Tidak ada musik", 15, 0xFFFFFFFF, true);
        mTitle.setMaxLines(2);
        mTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        mSub = Ui.tv(c, "", 12, 0xB3FFFFFF, false);
        mSub.setMaxLines(2);
        mSub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        b.addView(mTitle);
        b.addView(mSub);
        b.addView(new View(c), new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout ctl = new LinearLayout(c);
        GlyphView pv = new GlyphView(c, "prev"), nx = new GlyphView(c, "next");
        mPlay = new GlyphView(c, "play");
        pv.scale = nx.scale = mPlay.scale = 0.5f;
        pv.setOnClickListener(v -> { MediaController m = NotifService.media(c); if (m != null) m.getTransportControls().skipToPrevious(); });
        nx.setOnClickListener(v -> { MediaController m = NotifService.media(c); if (m != null) m.getTransportControls().skipToNext(); });
        mPlay.setOnClickListener(v -> {
            MediaController m = NotifService.media(c);
            if (m == null) return;
            PlaybackState ps = m.getPlaybackState();
            if (ps != null && ps.getState() == PlaybackState.STATE_PLAYING) m.getTransportControls().pause();
            else m.getTransportControls().play();
            h.postDelayed(this::updMedia, 300);
        });
        for (GlyphView v : new GlyphView[]{pv, mPlay, nx}) ctl.addView(v, new LinearLayout.LayoutParams(0, Ui.dp(40), 1));
        b.addView(ctl, new LinearLayout.LayoutParams(-1, -2));
        return b;
    }

    private void open(Intent i) {
        close.run();
        try { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Exception e) { }
    }

    private void shortcut(int k) {
        try {
            if (k == 0) open(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR));
            else if (k == 1) open(new Intent(AlarmClock.ACTION_SHOW_TIMERS));
            else if (k == 2) open(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA));
            else open(new Intent(Settings.ACTION_SETTINGS));
        } catch (Exception e) { }
    }

    static void torch(Context c, boolean on) {
        try {
            CameraManager cm = (CameraManager) c.getSystemService(Context.CAMERA_SERVICE);
            cm.setTorchMode(cm.getCameraIdList()[0], on);
        } catch (Exception e) { torchOn = false; }
    }

    private void askWrite() {
        if (writeAsked) return;
        writeAsked = true;
        open(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + c.getPackageName())));
    }

    private void setBright(float v) {
        if (!Settings.System.canWrite(c)) { askWrite(); return; }
        try {
            ContentResolver cr = c.getContentResolver();
            Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
            Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, Math.max(5, (int) (v * 255)));
        } catch (Exception e) { }
    }

    private void setVol(float v) {
        AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        am.setStreamVolume(AudioManager.STREAM_MUSIC, Math.round(v * am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)), 0);
    }

    private void toggleRotate() {
        if (!Settings.System.canWrite(c)) { askWrite(); return; }
        ContentResolver cr = c.getContentResolver();
        int cur = Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION, 1);
        Settings.System.putInt(cr, Settings.System.ACCELEROMETER_ROTATION, cur == 1 ? 0 : 1);
        refresh();
    }

    private void toggleDnd() {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (!nm.isNotificationPolicyAccessGranted()) {
            open(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
            return;
        }
        boolean on = nm.getCurrentInterruptionFilter() > NotificationManager.INTERRUPTION_FILTER_ALL;
        nm.setInterruptionFilter(on ? NotificationManager.INTERRUPTION_FILTER_ALL : NotificationManager.INTERRUPTION_FILTER_PRIORITY);
        refresh();
    }

    void refresh() {
        try {
            WifiManager wm = (WifiManager) c.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            wifi.setOn(wm.isWifiEnabled());
        } catch (Exception e) { }
        try {
            BluetoothAdapter ad = BluetoothAdapter.getDefaultAdapter();
            bt.setOn(ad != null && ad.isEnabled());
        } catch (Exception e) { }
        try {
            plane.setOn(Settings.Global.getInt(c.getContentResolver(), Settings.Global.AIRPLANE_MODE_ON, 0) == 1);
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            Network n = cm.getActiveNetwork();
            NetworkCapabilities nc = n == null ? null : cm.getNetworkCapabilities(n);
            data.setOn(nc != null && nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR));
            rot.setOn(Settings.System.getInt(c.getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, 1) == 0);
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            dnd.setOn(nm.getCurrentInterruptionFilter() > NotificationManager.INTERRUPTION_FILTER_ALL);
            torch.setOn(torchOn);
            PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
            saver.setOn(pm.isPowerSaveMode());
            AudioManager am2 = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            ringer.setOn(am2.getRingerMode() != AudioManager.RINGER_MODE_NORMAL);
            awake.setOn(Settings.System.getInt(c.getContentResolver(), Settings.System.SCREEN_OFF_TIMEOUT, 30000) >= 300000);
            if (Build.VERSION.SDK_INT >= 28) {
                LocationManager lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
                loc.setOn(lm.isLocationEnabled());
            }
        } catch (Exception e) { }
        updMedia();
    }

    private void updMedia() {
        MediaController mc = NotifService.media(c);
        if (mc == null) {
            mTitle.setText("Tidak ada musik");
            mSub.setText(NotifService.enabled(c) ? "Putar lagu di app musik" : "Aktifkan akses notifikasi di Setelan Noble");
            mPlay.setName("play");
            return;
        }
        MediaMetadata md = mc.getMetadata();
        CharSequence t = md == null ? null : md.getText(MediaMetadata.METADATA_KEY_TITLE);
        CharSequence a = md == null ? null : md.getText(MediaMetadata.METADATA_KEY_ARTIST);
        mTitle.setText(t == null ? "Musik" : t);
        mSub.setText(a == null ? "" : a);
        PlaybackState ps = mc.getPlaybackState();
        mPlay.setName(ps != null && ps.getState() == PlaybackState.STATE_PLAYING ? "pause" : "play");
    }

    private final Runnable loop = new Runnable() {
        @Override public void run() { refresh(); h.postDelayed(this, 1500); }
    };

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        requestFocus();
        h.post(loop);
        setAlpha(0);
        panel.setTranslationY(-Ui.dp(40));
        panel.setScaleX(0.94f);
        panel.setScaleY(0.94f);
        animate().alpha(1).setDuration(220).start();
        panel.animate().translationY(0).scaleX(1).scaleY(1).setDuration(320).setInterpolator(new DecelerateInterpolator(2f)).start();
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        h.removeCallbacks(loop);
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.KEYCODE_BACK && e.getAction() == KeyEvent.ACTION_UP) { close.run(); return true; }
        return super.dispatchKeyEvent(e);
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { downY = e.getRawY(); swiping = false; }
        else if (e.getActionMasked() == MotionEvent.ACTION_MOVE && downY - e.getRawY() > Ui.dp(50) && !sc.canScrollVertically(1)) { swiping = true; return true; }
        return false;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) { downY = e.getRawY(); return true; }
        if (a == MotionEvent.ACTION_UP) {
            if (swiping || downY - e.getRawY() > Ui.dp(50) || Math.abs(downY - e.getRawY()) < Ui.dp(10)) close.run();
        }
        return true;
    }
}
