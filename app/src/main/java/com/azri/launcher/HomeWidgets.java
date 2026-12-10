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
import android.view.View;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/** Widget kaca persegi di Home (gaya Hiosly): Baterai dan Kalender. */
class HomeWidgets {

    /** Cincin baterai besar di kiri atas, angka persen besar di kiri bawah. */
    static class Batt extends View {
        private int pct = 100;
        private boolean charging;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final BroadcastReceiver rx = new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) { read(i); }
        };

        Batt(Context c) { super(c); }

        private void read(Intent i) {
            if (i == null) return;
            int l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), s = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            if (l >= 0 && s > 0) pct = l * 100 / s;
            int st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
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

        @Override protected void onDraw(Canvas c) {
            float S = getWidth(), pad = S * 0.09f, R = S * 0.21f, sw = S * 0.05f;
            float cx = pad + R, cy = pad + R;
            RectF ring = new RectF(cx - R + sw / 2, cy - R + sw / 2, cx + R - sw / 2, cy + R - sw / 2);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(sw);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(0x40FFFFFF);
            c.drawArc(ring, 0, 360, false, p);
            p.setColor(pct <= 20 && !charging ? 0xFFFF453A : 0xFF30D158);
            c.drawArc(ring, -90, 360f * Math.max(0, pct) / 100f, false, p);
            // ikon HP di tengah cincin
            p.setStrokeWidth(S * 0.014f);
            p.setStrokeCap(Paint.Cap.BUTT);
            p.setColor(0xFFFFFFFF);
            float hw = R * 0.30f, hh = R * 0.52f;
            c.drawRoundRect(new RectF(cx - hw, cy - hh, cx + hw, cy + hh), hw * 0.4f, hw * 0.4f, p);
            // persen
            p.setStyle(Paint.Style.FILL);
            p.setTextAlign(Paint.Align.LEFT);
            p.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            p.setTextSize(S * 0.22f);
            p.setColor(pct <= 20 && !charging ? 0xFFFF453A : 0xFF30D158);
            c.drawText(Math.max(0, pct) + "%", pad, S - pad, p);
            p.setTypeface(null);
        }
    }

    /** Kalender bulan ini: nama bulan, huruf hari, tanggal, hari ini dilingkari merah. */
    static class Cal extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        Cal(Context c) { super(c); }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            invalidate();
        }

        @Override protected void onDraw(Canvas c) {
            float S = getWidth(), pad = S * 0.09f;
            Calendar now = Calendar.getInstance();
            int today = now.get(Calendar.DAY_OF_MONTH);
            Calendar m = (Calendar) now.clone();
            m.set(Calendar.DAY_OF_MONTH, 1);
            int first = m.get(Calendar.DAY_OF_WEEK) - 1; // 0 = Minggu
            int days = m.getActualMaximum(Calendar.DAY_OF_MONTH);

            p.setStyle(Paint.Style.FILL);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            p.setTextSize(S * 0.062f);
            p.setColor(0xFFFF453A);
            String title = new SimpleDateFormat("MMMM", new Locale("id", "ID")).format(now.getTime()).toUpperCase(Locale.ROOT);
            p.setTextAlign(Paint.Align.LEFT);
            c.drawText(title, pad, S * 0.16f, p);

            float colW = (S - 2 * pad) / 7f;
            String[] wd = {"M", "S", "S", "R", "K", "J", "S"};
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(S * 0.058f);
            p.setColor(0x99FFFFFF);
            for (int i = 0; i < 7; i++) c.drawText(wd[i], pad + colW * (i + 0.5f), S * 0.285f, p);

            p.setTextSize(S * 0.066f);
            for (int d = 1; d <= days; d++) {
                int idx = first + d - 1;
                int col = idx % 7, row = idx / 7;
                float x = pad + colW * (col + 0.5f), y = S * 0.285f + S * 0.115f * (row + 1);
                if (d == today) {
                    p.setColor(0xFFFF453A);
                    c.drawCircle(x, y - S * 0.022f, S * 0.054f, p);
                    p.setColor(0xFFFFFFFF);
                } else {
                    p.setColor(col == 0 ? 0xB3FFFFFF : 0xFFFFFFFF);
                }
                c.drawText(String.valueOf(d), x, y, p);
            }
            p.setTypeface(null);
        }
    }
}
