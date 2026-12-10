package com.azri.launcher;

import android.accessibilityservice.AccessibilityService;
import android.content.ComponentName;
import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.accessibility.AccessibilityEvent;

/**
 * Cadangan untuk HP yang panel atasnya tidak bisa ditimpa overlay: begitu panel bawaan SystemUI terbuka,
 * panelnya langsung ditutup dan Control Center Noble dibuka.
 */
public class ShadeService extends AccessibilityService {
    static ShadeService inst;
    private final Handler h = new Handler(Looper.getMainLooper());
    private long last;

    static boolean enabled(Context c) {
        String s = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return s != null && s.contains(new ComponentName(c, ShadeService.class).flattenToString());
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        if (!P.bool(this, "strip", true) || e.getPackageName() == null) return;
        if (!"com.android.systemui".contentEquals(e.getPackageName())) return;
        String cls = e.getClassName() == null ? "" : e.getClassName().toString().toLowerCase();
        if (cls.contains("volume") || cls.contains("heads") || cls.contains("toast") || cls.contains("screenshot")
                || cls.contains("recent") || cls.contains("navigation") || cls.contains("keyguard") || cls.contains("power")
                || cls.contains("dialog") || cls.contains("lock")) return;
        if (P.bool(this, "diag", false))
            android.widget.Toast.makeText(this, "SystemUI: " + e.getClassName(), android.widget.Toast.LENGTH_SHORT).show();
        if (cls.contains("alert") || cls.contains("popup") || cls.contains("menu") || cls.contains("tooltip")
                || cls.contains("camera") || cls.contains("fingerprint") || cls.contains("biometric")) return;
        long now = System.currentTimeMillis();
        if (now - last < 1200) return;
        last = now;
        performGlobalAction(Build.VERSION.SDK_INT >= 31 ? GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE : GLOBAL_ACTION_BACK);
        h.postDelayed(CoreService::openCC, 260);
    }

    interface ShotCb { void done(android.graphics.Bitmap b); }

    /** Tangkap layar (Android 11+) untuk latar blur Control Center. */
    void shot(final ShotCb cb) {
        if (Build.VERSION.SDK_INT < 30) { cb.done(null); return; }
        try {
            takeScreenshot(android.view.Display.DEFAULT_DISPLAY, getMainExecutor(), new TakeScreenshotCallback() {
                @Override public void onSuccess(ScreenshotResult r) {
                    android.graphics.Bitmap out = null;
                    try {
                        android.graphics.Bitmap hw = android.graphics.Bitmap.wrapHardwareBuffer(r.getHardwareBuffer(), r.getColorSpace());
                        if (hw != null) out = hw.copy(android.graphics.Bitmap.Config.ARGB_8888, false);
                        r.getHardwareBuffer().close();
                    } catch (Throwable t) { out = null; }
                    cb.done(out);
                }
                @Override public void onFailure(int code) { cb.done(null); }
            });
        } catch (Throwable t) { cb.done(null); }
    }

    @Override protected void onServiceConnected() { inst = this; }

    @Override public boolean onUnbind(android.content.Intent i) { inst = null; return super.onUnbind(i); }

    @Override public void onInterrupt() { }
}
