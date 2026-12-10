package com.azri.launcher;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextClock;
import android.widget.TextView;

/** Layar kunci ala iOS: jam besar, notifikasi, senter & kamera, geser ke atas untuk buka. */
public class LockActivity extends Activity {
    private FrameLayout root;
    private LinearLayout notifBox;
    private ScrollView notifScroll;
    private float y0;
    private boolean drag, allow;
    private int H;
    private NotifService.Hook hook;
    private GlyphView torch;
    private LockPlayer player;
    private DepthClock clock;
    private ImageView fgView;
    private TextView notifCount;
    private boolean glass;
    private final android.os.Handler hl = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable musicTick = new Runnable() {
        @Override public void run() {
            boolean show = false;
            try { show = P.bool(LockActivity.this, "lockMusic", true) && player.update(); } catch (Exception e) { }
            player.setVisibility(show ? View.VISIBLE : View.GONE);
            hl.postDelayed(this, 400);
        }
    };

    private final BroadcastReceiver rx = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { finish(); }
    };

    @SuppressWarnings("deprecation")
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        H = Ui.sh();
        Backdrop.ensureWall(this);

        root = new FrameLayout(this);
        if (Ui.wallpaper(this) != null) root.setBackground(Ui.wallpaper(this));
        else root.setBackgroundColor(0x66000000);
        setContentView(root);

        glass = P.num(this, "lockClock", 0) == 0;
        if (glass) {
            // urutan lapisan: wallpaper -> jam -> objek wallpaper (menutupi jam) -> redaman -> isi layar kunci
            clock = new DepthClock(this);
            root.addView(clock, new FrameLayout.LayoutParams(-1, DepthClock.heightPx(this)));
            fgView = new ImageView(this);
            fgView.setScaleType(ImageView.ScaleType.FIT_XY);
            fgView.setVisibility(View.GONE);
            root.addView(fgView, new FrameLayout.LayoutParams(-1, -1));
        }

        View scrim = new View(this);
        scrim.setBackground(new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{glass ? 0x30000000 : 0x55000000, 0x00000000, 0x00000000, 0x80000000}));
        root.addView(scrim, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(Ui.dp(20), Ui.statusH(this) + Ui.dp(30), Ui.dp(20), Ui.dp(24));
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));

        GlyphView lock = new GlyphView(this, "lock");
        lock.fg = 0xE6FFFFFF;
        lock.setClickable(false);
        lock.scale = 0.9f;
        col.addView(lock, new LinearLayout.LayoutParams(Ui.dp(22), Ui.dp(22)));

        TextClock date = new TextClock(this);
        date.setFormat12Hour("EEEE, d MMM");
        date.setFormat24Hour("EEEE, d MMM");
        date.setTextSize(20);
        date.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        date.setTextColor(0xE6FFFFFF);
        date.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(-2, -2);
        dp.topMargin = Ui.dp(10);
        col.addView(date, dp);

        if (glass) {
            View spacer = new View(this);
            col.addView(spacer, new LinearLayout.LayoutParams(-1, DepthClock.heightPx(this)));
            spacer.addOnLayoutChangeListener((v, nl, nt, nr, nb, ol, ot, or2, ob) -> clock.setTopOffset(nt));
        } else {
            TextClock time = new TextClock(this);
            time.setFormat12Hour("H:mm");
            time.setFormat24Hour("H:mm");
            time.setTextSize(100);
            time.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD));
            time.setTextColor(0xEBFFFFFF);
            time.setShadowLayer(18, 0, 4, 0x33000000);
            time.setIncludeFontPadding(false);
            time.setGravity(Gravity.CENTER);
            col.addView(time, new LinearLayout.LayoutParams(-2, -2));
        }

        notifScroll = new ScrollView(this);
        notifScroll.setVerticalScrollBarEnabled(false);
        notifScroll.setFillViewport(true);
        notifBox = new LinearLayout(this);
        notifBox.setOrientation(LinearLayout.VERTICAL);
        notifBox.setGravity(Gravity.BOTTOM);
        notifScroll.addView(notifBox, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, 0, 1);
        np.topMargin = Ui.dp(18);
        col.addView(notifScroll, np);

        if (glass) {
            LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-2, -2);
            pp.topMargin = Ui.dp(10);
            col.addView(new BattPill(this), pp);
        }

        FrameLayout bar = new FrameLayout(this);
        torch = new GlyphView(this, "torch");
        torch.bgMode = 1; torch.scale = 0.45f; torch.onColor = 0xFFFFFFFF; torch.darkOn = true;
        torch.setOn(ControlCenter.torchOn);
        torch.setOnClickListener(v -> { ControlCenter.torchOn = !ControlCenter.torchOn; ControlCenter.torch(this, ControlCenter.torchOn); torch.setOn(ControlCenter.torchOn); });
        GlyphView cam = new GlyphView(this, "camera");
        cam.bgMode = 1; cam.scale = 0.45f;
        cam.setOnClickListener(v -> {
            try { startActivity(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA_SECURE)); }
            catch (Exception e) { try { startActivity(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)); } catch (Exception e2) { } }
        });
        bar.addView(torch, new FrameLayout.LayoutParams(Ui.dp(54), Ui.dp(54), Gravity.START));
        bar.addView(cam, new FrameLayout.LayoutParams(Ui.dp(54), Ui.dp(54), Gravity.END));
        notifCount = Ui.tv(this, "• 0 Notifikasi", 13, 0xE6FFFFFF, true);
        bar.addView(notifCount, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.topMargin = Ui.dp(14);
        bp.leftMargin = Ui.dp(24);
        bp.rightMargin = Ui.dp(24);
        col.addView(bar, bp);

        View home = new View(this);
        home.setBackground(Ui.rect(0x80FFFFFF, 3));
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(Ui.dp(134), Ui.dp(5));
        hp.topMargin = Ui.dp(16);
        col.addView(home, hp);

        player = new LockPlayer(this);
        player.setVisibility(View.GONE);
        root.addView(player, new FrameLayout.LayoutParams(-1, -1));
        hl.post(musicTick);

        registerReceiver(rx, new IntentFilter(Intent.ACTION_USER_PRESENT));
        hook = new NotifService.Hook() { @Override void changed() { fillNotifs(); } };
        NotifService.hooks.add(hook);
        fillNotifs();
        showDepth(true);
    }

    private void fillNotifs() {
        notifBox.removeAllViews();
        notifBox.addView(NotifUi.cards(this, null, 3, true));
        int n = NotifService.enabled(this) ? NotifService.list(this).size() : 0;
        notifCount.setText("• " + n + " Notifikasi");
    }

    /** Pasang lapisan objek wallpaper di atas jam. regen = boleh membuat mask baru kalau belum ada / sudah usang. */
    private void showDepth(final boolean regen) {
        if (!glass || !P.bool(this, "depth", true)) return;
        final Context app = getApplicationContext();
        new Thread(() -> {
            try {
                final Bitmap src = Depth.source(app);
                if (src == null) return;
                final boolean ok = Depth.fresh(app);
                final Bitmap mask = Depth.loadMask(app); // mask lama tetap dipakai sementara yang baru dibuat
                final Bitmap fg = mask == null ? null : Depth.foreground(src, mask);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    root.setBackground(new android.graphics.drawable.BitmapDrawable(getResources(), src));
                    if (fg != null) {
                        fgView.setImageBitmap(fg);
                        fgView.setVisibility(View.VISIBLE);
                    } else {
                        fgView.setVisibility(View.GONE);
                    }
                });
                if (regen && !ok) {
                    Depth.generate(app, good -> { if (good && !isFinishing() && !isDestroyed()) showDepth(false); });
                }
            } catch (Throwable t) { }
        }).start();
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        hl.removeCallbacks(musicTick);
        try { unregisterReceiver(rx); } catch (Exception e) { }
        if (hook != null) NotifService.hooks.remove(hook);
    }

    @Override public void onBackPressed() { }

    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                y0 = e.getRawY();
                drag = false;
                allow = player != null && player.getVisibility() == View.VISIBLE ? y0 > H * 0.9f : y0 > H * 0.55f || notifBox.getChildCount() == 0 || !notifScroll.canScrollVertically(1) && notifBox.getHeight() < notifScroll.getHeight();
                break;
            case MotionEvent.ACTION_MOVE: {
                float dy = e.getRawY() - y0;
                if (!drag && allow && dy < -Ui.dp(24)) {
                    drag = true;
                    MotionEvent cancel = MotionEvent.obtain(e);
                    cancel.setAction(MotionEvent.ACTION_CANCEL);
                    super.dispatchTouchEvent(cancel);
                    cancel.recycle();
                }
                if (drag) { root.setTranslationY(Math.min(0, dy)); return true; }
                break;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (drag) {
                    drag = false;
                    if (e.getRawY() - y0 < -H * 0.2f) unlock();
                    else root.animate().translationY(0).setDuration(220).start();
                    return true;
                }
                break;
            default: break;
        }
        return super.dispatchTouchEvent(e);
    }

    private void unlock() {
        root.animate().translationY(-H).setDuration(200).withEndAction(this::dismiss).start();
    }

    private void dismiss() {
        KeyguardManager km = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
        if (km.isKeyguardLocked()) {
            km.requestDismissKeyguard(this, new KeyguardManager.KeyguardDismissCallback() {
                @Override public void onDismissSucceeded() { finish(); overridePendingTransition(0, 0); }
                @Override public void onDismissCancelled() { root.setTranslationY(0); }
                @Override public void onDismissError() { finish(); }
            });
        } else {
            finish();
            overridePendingTransition(0, 0);
        }
    }
}
