package com.azri.launcher;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.BatteryManager;
import android.os.Build;
import android.provider.Settings;
import android.view.View;

/** Widget baterai layar kunci: pil kaca berisi cincin persen, nama HP, dan angka persen. */
class BattPill extends View {
    private int pct = -1;
    private boolean charging;
    private final String name;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final BroadcastReceiver rx = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { read(i); }
    };

    BattPill(Context c) {
        super(c);
        name = deviceName(c);
    }

    static String deviceName(Context c) {
        String n = null;
        try { n = Settings.Global.getString(c.getContentResolver(), "device_name"); } catch (Throwable t) { }
        if (n == null || n.trim().isEmpty()) {
            String m = Build.MODEL == null ? "" : Build.MODEL, b = Build.MANUFACTURER == null ? "" : Build.MANUFACTURER;
            n = m.toLowerCase(java.util.Locale.ROOT).startsWith(b.toLowerCase(java.util.Locale.ROOT)) ? m : b + " " + m;
        }
        return n.trim().toUpperCase(java.util.Locale.ROOT);
    }

    private void read(Intent i) {
        if (i == null) return;
        int l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), s = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        if (l >= 0 && s > 0) pct = l * 100 / s;
        charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL;
        invalidate();
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        try { read(getContext().registerReceiver(rx, new IntentFilter(Intent.ACTION_BATTERY_CHANGED))); } catch (Exception e) { }
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        try { getContext().unregisterReceiver(rx); } catch (Exception e) { }
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int h = Ui.dp(52);
        p.setTextSize(Ui.dp(10));
        float nw = p.measureText(name);
        p.setTextSize(Ui.dp(16));
        float pw = p.measureText("100%");
        setMeasuredDimension(Math.round(h + Math.max(nw, pw) + Ui.dp(20)), h);
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x3AFFFFFF);
        c.drawRoundRect(new RectF(0, 0, w, h), h / 2, h / 2, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Ui.dp(1));
        p.setColor(0x40FFFFFF);
        c.drawRoundRect(new RectF(Ui.dp(0.5f), Ui.dp(0.5f), w - Ui.dp(0.5f), h - Ui.dp(0.5f)), h / 2, h / 2, p);

        // cincin persen
        float cx = h / 2f, cy = h / 2f, r = h * 0.30f;
        RectF ring = new RectF(cx - r, cy - r, cx + r, cy + r);
        p.setStrokeWidth(Ui.dp(3));
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(0x4DFFFFFF);
        c.drawArc(ring, 0, 360, false, p);
        int v = Math.max(0, pct);
        p.setColor(charging ? 0xFF30D158 : (v <= 20 ? 0xFFFF453A : 0xFFFFFFFF));
        c.drawArc(ring, -90, 360f * v / 100f, false, p);
        // ikon HP kecil di tengah cincin
        p.setStrokeWidth(Ui.dp(1.4f));
        p.setStrokeCap(Paint.Cap.BUTT);
        p.setColor(0xFFFFFFFF);
        c.drawRoundRect(new RectF(cx - Ui.dp(3.6f), cy - Ui.dp(6), cx + Ui.dp(3.6f), cy + Ui.dp(6)), Ui.dp(1.8f), Ui.dp(1.8f), p);

        // teks
        p.setStyle(Paint.Style.FILL);
        float tx = h + Ui.dp(2);
        p.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        p.setColor(0xB3FFFFFF);
        p.setTextSize(Ui.dp(10));
        c.drawText(name, tx, h * 0.40f, p);
        p.setColor(0xFFFFFFFF);
        p.setTextSize(Ui.dp(16));
        p.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        c.drawText(pct < 0 ? "--" : pct + "%", tx, h * 0.76f, p);
        p.setTypeface(null);
    }
}
