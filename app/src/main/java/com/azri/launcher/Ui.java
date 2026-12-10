package com.azri.launcher;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.widget.TextView;

/** Helper ukuran, warna, dan gaya kaca (glass) ala iOS. */
class Ui {
    static int dp(float v) { return Math.round(v * Resources.getSystem().getDisplayMetrics().density); }
    static int sw() { return Resources.getSystem().getDisplayMetrics().widthPixels; }
    static int sh() { return Resources.getSystem().getDisplayMetrics().heightPixels; }

    static int statusH(Context c) {
        int id = c.getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? c.getResources().getDimensionPixelSize(id) : dp(24);
    }

    static int navH(Context c) {
        int id = c.getResources().getIdentifier("navigation_bar_height", "dimen", "android");
        return id > 0 ? c.getResources().getDimensionPixelSize(id) : dp(24);
    }

    static GradientDrawable rect(int fill, float rDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(rDp));
        return g;
    }

    /** Kaca terang transparan (tile Control Center, search pill). */
    static Drawable glass(float rDp) { return new LiquidDrawable(rDp, 0x2AFFFFFF, 0xA6282832); }

    /** Kartu gelap (widget, notifikasi). */
    static Drawable card(float rDp) { return new LiquidDrawable(rDp, 0x40101018, 0xCC14141C); }

    /** Kelompok daftar ala iOS Settings (mode gelap). */
    static GradientDrawable group(float rDp) { return rect(0xFF1C1C1E, rDp); }

    static final int[][] WALLS = {
        {0xFF0F0C29, 0xFF302B63, 0xFF24C6DC},
        {0xFF2B1055, 0xFFD4418E, 0xFFFF9966},
        {0xFF000428, 0xFF004E92, 0xFF2BC0E4},
        {0xFF0A0A0C, 0xFF1C1C21, 0xFF3A3A44},
        {0xFF2D1B3D, 0xFFB5506E, 0xFFFFC4D0},
    };
    static final String[] WALL_NAMES = {"Wallpaper sistem", "Aurora", "Sunset", "Samudra", "Grafit", "Sakura"};

    /** null = pakai wallpaper sistem. */
    static Drawable wallpaper(Context c) {
        int w = P.num(c, "wall", 0);
        if (w == -1) {
            java.io.File f = new java.io.File(c.getFilesDir(), "wall.jpg");
            if (f.exists()) {
                android.graphics.Bitmap b = android.graphics.BitmapFactory.decodeFile(f.getAbsolutePath());
                if (b != null) return new android.graphics.drawable.BitmapDrawable(c.getResources(), b);
            }
            return null;
        }
        if (w <= 0 || w > WALLS.length) return null;
        return new GradientDrawable(GradientDrawable.Orientation.TL_BR, WALLS[w - 1]);
    }

    /** Bentuk squircle (superellipse) khas ikon iOS. */
    static Path squircle(float s) {
        Path p = new Path();
        int n = 96;
        double e = 2.0 / 3.2;
        for (int i = 0; i <= n; i++) {
            double t = 2 * Math.PI * i / n;
            double ct = Math.cos(t), st = Math.sin(t);
            float x = (float) (s / 2 + s / 2 * Math.signum(ct) * Math.pow(Math.abs(ct), e));
            float y = (float) (s / 2 + s / 2 * Math.signum(st) * Math.pow(Math.abs(st), e));
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        p.close();
        return p;
    }

    /** Potong gambar jadi persegi (center-crop) dengan sudut membulat. */
    static android.graphics.Bitmap rounded(android.graphics.Bitmap src, int s, float r) {
        android.graphics.Bitmap out = android.graphics.Bitmap.createBitmap(s, s, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas c = new android.graphics.Canvas(out);
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        c.drawRoundRect(new android.graphics.RectF(0, 0, s, s), r, r, p);
        p.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_IN));
        int m = Math.min(src.getWidth(), src.getHeight());
        android.graphics.Rect sr = new android.graphics.Rect((src.getWidth() - m) / 2, (src.getHeight() - m) / 2,
                (src.getWidth() + m) / 2, (src.getHeight() + m) / 2);
        c.drawBitmap(src, sr, new android.graphics.Rect(0, 0, s, s), p);
        return out;
    }

    static TextView tv(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        if (bold) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        return t;
    }

    static Typeface thin() { return Typeface.create("sans-serif-thin", Typeface.NORMAL); }
}
