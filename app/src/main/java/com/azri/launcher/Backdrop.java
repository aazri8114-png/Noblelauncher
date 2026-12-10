package com.azri.launcher;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.View;

/**
 * Latar blur untuk efek liquid glass. "wall" = wallpaper yang diburamkan (Home, Layar Kunci),
 * "shot" = tangkapan layar yang diburamkan (Control Center di atas app lain, butuh Aksesibilitas).
 */
class Backdrop {
    static Bitmap wall, shot;
    private static String wallKey = "";

    /** Blur kotak 3x pada gambar kecil lalu dibesarkan: halus dan cepat. */
    static Bitmap blur(Bitmap src, int radius) {
        int W = Ui.sw(), H = Ui.sh();
        int w = Math.max(8, W / 8), h = Math.max(8, H / 8);
        Bitmap s = Bitmap.createScaledBitmap(src, w, h, true);
        int[] px = new int[w * h];
        s.getPixels(px, 0, w, 0, 0, w, h);
        int[] tmp = new int[w * h];
        for (int i = 0; i < 3; i++) { pass(px, tmp, w, h, radius, true); pass(tmp, px, w, h, radius, false); }
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        b.setPixels(px, 0, w, 0, 0, w, h);
        Bitmap out = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
        ColorMatrix cm = new ColorMatrix();
        cm.setSaturation(1.45f);
        p.setColorFilter(new ColorMatrixColorFilter(cm));
        c.drawBitmap(b, null, new Rect(0, 0, W, H), p);
        return out;
    }

    private static void pass(int[] in, int[] out, int w, int h, int r, boolean horiz) {
        int len = horiz ? w : h, lines = horiz ? h : w;
        for (int l = 0; l < lines; l++) {
            long a = 0, rr = 0, g = 0, b = 0;
            int win = 2 * r + 1;
            for (int k = -r; k <= r; k++) {
                int px = in[idx(l, clamp(k, len), w, horiz)];
                a += px >>> 24; rr += (px >> 16) & 255; g += (px >> 8) & 255; b += px & 255;
            }
            for (int k = 0; k < len; k++) {
                out[idx(l, k, w, horiz)] = (int) (a / win) << 24 | (int) (rr / win) << 16 | (int) (g / win) << 8 | (int) (b / win);
                int add = in[idx(l, clamp(k + r + 1, len), w, horiz)], sub = in[idx(l, clamp(k - r, len), w, horiz)];
                a += (add >>> 24) - (sub >>> 24);
                rr += ((add >> 16) & 255) - ((sub >> 16) & 255);
                g += ((add >> 8) & 255) - ((sub >> 8) & 255);
                b += (add & 255) - (sub & 255);
            }
        }
    }

    private static int clamp(int v, int len) { return v < 0 ? 0 : (v >= len ? len - 1 : v); }
    private static int idx(int line, int k, int w, boolean horiz) { return horiz ? line * w + k : k * w + line; }

    /** Siapkan blur wallpaper untuk Home/Layar Kunci. */
    static void ensureWall(Context c) {
        String key = P.num(c, "wall", 0) + "|" + new java.io.File(c.getFilesDir(), "wall.jpg").lastModified();
        if (key.equals(wallKey) && wall != null) return;
        wallKey = key;
        wall = null;
        try {
            Drawable d = Ui.wallpaper(c);
            if (d == null) {
                try { d = android.app.WallpaperManager.getInstance(c).getDrawable(); } catch (Throwable t) { d = null; }
            }
            if (d == null) return;
            Bitmap full = Bitmap.createBitmap(Ui.sw() / 2, Ui.sh() / 2, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(full);
            int dw = d.getIntrinsicWidth(), dh = d.getIntrinsicHeight();
            if (dw > 0 && dh > 0) {
                float sc = Math.max(full.getWidth() / (float) dw, full.getHeight() / (float) dh);
                int w = Math.round(dw * sc), h = Math.round(dh * sc);
                d.setBounds((full.getWidth() - w) / 2, (full.getHeight() - h) / 2, (full.getWidth() + w) / 2, (full.getHeight() + h) / 2);
            } else d.setBounds(0, 0, full.getWidth(), full.getHeight());
            d.draw(cv);
            wall = blur(full, 5);
        } catch (Throwable t) { wall = null; }
    }

    /** Latar Home: foto tajam dicampur versi blurnya (gaya Hiosly). null = pakai wallpaper sistem apa adanya. */
    static Drawable homeBg(Context c) {
        ensureWall(c);
        Drawable sharp = Ui.wallpaper(c);
        int pct = P.num(c, "homeBlur", 70);
        if (sharp == null || wall == null || pct <= 0) return sharp;
        return new Mix(sharp, wall, pct);
    }

    private static class Mix extends Drawable {
        private final Drawable a;
        private final Bitmap b;
        private final int pct;
        private final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);

        Mix(Drawable a, Bitmap b, int pct) { this.a = a; this.b = b; this.pct = pct; }

        @Override public void draw(Canvas c) {
            Rect r = getBounds();
            a.setBounds(r);
            a.draw(c);
            p.setAlpha(Math.min(255, pct * 255 / 100));
            c.drawBitmap(b, null, r, p);
            c.drawColor(0x2A000000);
        }

        @Override public void setAlpha(int x) { }
        @Override public void setColorFilter(android.graphics.ColorFilter f) { }
        @Override public int getOpacity() { return android.graphics.PixelFormat.OPAQUE; }
    }

    static void setShot(Bitmap screenshot) {
        try { shot = screenshot == null ? null : blur(screenshot, 6); } catch (Throwable t) { shot = null; }
    }

    /** Latar penuh layar untuk overlay (Control Center / panel notifikasi). */
    static Drawable full(final boolean useShot, final int scrim) {
        return new Drawable() {
            final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
            @Override public void draw(Canvas c) {
                Bitmap b = useShot ? shot : wall;
                Rect r = getBounds();
                if (b != null) {
                    c.drawBitmap(b, null, r, p);
                    c.drawColor(scrim);
                } else c.drawColor(0xF2101014);
            }
            @Override public void setAlpha(int a) { }
            @Override public void setColorFilter(android.graphics.ColorFilter f) { }
            @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
        };
    }

    static boolean isAct(View v) { return v != null && v.getContext() instanceof Activity; }
}
