package com.azri.launcher;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

class App {
    String label, pkg;
    ComponentName cn;
    Bitmap icon;
    int builtin; // 0 app biasa, 1 setelan, 2 tentang
    int cat = 4; // kategori Pustaka App
}

/** Memuat daftar aplikasi dan membuat ulang semua ikon jadi squircle ala iOS. */
class Apps {
    static List<App> load(Context c, int size, int shape) {
        cfg(c);
        PackageManager pm = c.getPackageManager();
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<App> out = new ArrayList<>();
        for (ResolveInfo r : pm.queryIntentActivities(i, 0)) {
            String pkg = r.activityInfo.packageName;
            if (pkg.equals(c.getPackageName())) continue;
            try {
                App a = new App();
                a.label = String.valueOf(r.loadLabel(pm));
                a.pkg = pkg;
                a.cn = new ComponentName(pkg, r.activityInfo.name);
                a.cat = category(r.activityInfo.applicationInfo.category, pkg);
                String k = P.bool(c, "iosicons", true) ? IosArt.kind(a.label, pkg) : null;
                a.icon = k != null ? finish(IosArt.draw(k, size), size, shape) : ios(r.loadIcon(pm), size, shape);
                out.add(a);
            } catch (Throwable t) { /* lewati app yang ikonnya rusak */ }
        }
        Collections.sort(out, (x, y) -> x.label.compareToIgnoreCase(y.label));
        out.add(builtin(1, "Noble", "noble.settings", size, shape));
        out.add(builtin(2, "Tentang", "noble.about", size, shape));
        return out;
    }

    static final String[] CATS = {"Sosial", "Hiburan", "Permainan", "Produktivitas", "Utilitas"};

    static int category(int c, String pkg) {
        String p = pkg.toLowerCase();
        if (c == android.content.pm.ApplicationInfo.CATEGORY_SOCIAL) return 0;
        if (c == android.content.pm.ApplicationInfo.CATEGORY_VIDEO || c == android.content.pm.ApplicationInfo.CATEGORY_AUDIO
                || c == android.content.pm.ApplicationInfo.CATEGORY_IMAGE) return 1;
        if (c == android.content.pm.ApplicationInfo.CATEGORY_GAME) return 2;
        if (c == android.content.pm.ApplicationInfo.CATEGORY_PRODUCTIVITY || c == android.content.pm.ApplicationInfo.CATEGORY_NEWS) return 3;
        String[] soc = {"whatsapp", "telegram", "instagram", "facebook", "tiktok", "twitter", "discord", "line.android", "snapchat", "messenger", "threads"};
        String[] ent = {"music", "spotify", "youtube", "netflix", "video", "player", "gallery", "photos", "camera", "capcut", "vidio"};
        String[] prod = {"docs", "office", "drive", "mail", "calendar", "notes", "keep", "word", "excel", "acode", "termux"};
        for (String k : soc) if (p.contains(k)) return 0;
        for (String k : ent) if (p.contains(k)) return 1;
        if (p.contains("game") || p.contains("mobile.legends") || p.contains("pubg") || p.contains("freefire")) return 2;
        for (String k : prod) if (p.contains(k)) return 3;
        return 4;
    }

    private static App builtin(int kind, String label, String pkg, int size, int shape) {
        App a = new App();
        a.builtin = kind;
        a.label = label;
        a.pkg = pkg;
        Bitmap content = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(content);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        int[] col = kind == 1 ? new int[]{0xFF0A84FF, 0xFFBF5AF2} : new int[]{0xFF30D158, 0xFF0A84FF};
        p.setShader(new LinearGradient(0, 0, size, size, col[0], col[1], Shader.TileMode.CLAMP));
        c.drawRect(0, 0, size, size, p);
        p.setShader(null);
        p.setColor(Color.WHITE);
        if (kind == 1) {
            Glyphs.draw(c, "gear", size / 2f, size / 2f, size * 0.3f, p);
        } else {
            Glyphs.draw(c, "info", size / 2f, size / 2f, size * 0.3f, p);
        }
        a.icon = finish(content, size, shape);
        return a;
    }

    static Bitmap ios(Drawable d, int s, int shape) {
        Drawable.ConstantState cs = d.getConstantState();
        if (cs != null) d = cs.newDrawable().mutate();
        Bitmap content = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(content);
        if (d instanceof AdaptiveIconDrawable) {
            AdaptiveIconDrawable a = (AdaptiveIconDrawable) d;
            int pad = Math.round(s * 0.25f), L = Math.round(s * 1.5f);
            Drawable bg = a.getBackground(), fg = a.getForeground();
            if (bg != null) { bg.setBounds(-pad, -pad, -pad + L, -pad + L); bg.draw(c); }
            if (fg != null) { fg.setBounds(-pad, -pad, -pad + L, -pad + L); fg.draw(c); }
        } else {
            Bitmap probe = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888);
            d.setBounds(0, 0, 24, 24);
            d.draw(new Canvas(probe));
            long r = 0, g = 0, b = 0; int n = 0, opaque = 0;
            for (int y = 0; y < 24; y++) for (int x = 0; x < 24; x++) {
                int px = probe.getPixel(x, y);
                if (Color.alpha(px) > 200) { opaque++; }
                if (Color.alpha(px) > 128) { r += Color.red(px); g += Color.green(px); b += Color.blue(px); n++; }
            }
            if (opaque > 24 * 24 * 0.92f) {
                d.setBounds(0, 0, s, s);
                d.draw(c);
            } else {
                int avg = n == 0 ? 0xFF3A3A3C : Color.rgb((int) (r / n), (int) (g / n), (int) (b / n));
                float[] hsv = new float[3];
                Color.colorToHSV(avg, hsv);
                hsv[2] = Math.min(1f, hsv[2] * 1.15f + 0.1f);
                int top = Color.HSVToColor(hsv);
                hsv[2] = hsv[2] * 0.72f;
                int bot = Color.HSVToColor(hsv);
                Paint p = new Paint();
                p.setShader(new LinearGradient(0, 0, 0, s, top, bot, Shader.TileMode.CLAMP));
                c.drawRect(0, 0, s, s, p);
                int in = Math.round(s * 0.16f);
                d.setBounds(in, in, s - in, s - in);
                d.draw(c);
            }
        }
        return finish(content, s, shape);
    }

    // Setelan bentuk ikon (dibaca dari prefs oleh cfg()).
    static int rad = 27, zoom = 100, tint = 0;
    static boolean gloss = true, border = true;
    static final String[] SHAPES = {"Membulat iOS", "Lingkaran", "Squircle", "Kotak tajam", "Daun", "Tetesan", "Segi enam"};
    static final String[] TINTS = {"Asli", "Hitam putih", "Sepia", "Gelap", "Cerah"};

    static void cfg(Context c) {
        rad = P.num(c, "iconrad", 27);
        zoom = P.num(c, "iconzoom", 100);
        tint = P.num(c, "icontint", 0);
        gloss = P.bool(c, "icongloss", true);
        border = P.bool(c, "iconborder", true);
    }

    static Path shapePath(int shape, float s) {
        Path path = new Path();
        android.graphics.RectF r = new android.graphics.RectF(0, 0, s, s);
        switch (shape) {
            case 1: path.addCircle(s / 2f, s / 2f, s / 2f, Path.Direction.CW); break;
            case 2: return Ui.squircle(s);
            case 3: path.addRoundRect(r, s * 0.05f, s * 0.05f, Path.Direction.CW); break;
            case 4: { float a = s * 0.5f, b = s * 0.08f;
                path.addRoundRect(r, new float[]{a, a, b, b, a, a, b, b}, Path.Direction.CW); break; }
            case 5: { float a = s * 0.5f, b = s * 0.1f;
                path.addRoundRect(r, new float[]{a, a, a, a, b, b, a, a}, Path.Direction.CW); break; }
            case 6: {
                for (int k = 0; k < 6; k++) {
                    double an = Math.toRadians(60 * k - 90);
                    float x = (float) (s / 2f + Math.cos(an) * s / 2f), y = (float) (s / 2f + Math.sin(an) * s / 2f);
                    if (k == 0) path.moveTo(x, y); else path.lineTo(x, y);
                }
                path.close(); break; }
            default: { float q = s * Math.max(0, Math.min(50, rad)) / 100f; path.addRoundRect(r, q, q, Path.Direction.CW); }
        }
        return path;
    }

    static android.graphics.ColorFilter tintFilter() {
        android.graphics.ColorMatrix m = new android.graphics.ColorMatrix();
        switch (tint) {
            case 1: m.setSaturation(0); break;
            case 2: m.setSaturation(0);
                android.graphics.ColorMatrix sp = new android.graphics.ColorMatrix(new float[]{1.0f, 0, 0, 0, 14, 0, 0.85f, 0, 0, 4, 0, 0, 0.62f, 0, 0, 0, 0, 0, 1, 0});
                m.postConcat(sp); break;
            case 3: m.setScale(0.62f, 0.62f, 0.62f, 1); break;
            case 4: m.setSaturation(1.6f); break;
            default: return null;
        }
        return new android.graphics.ColorMatrixColorFilter(m);
    }

    /** Topeng bentuk pilihan + zoom + warna + kilau kaca. */
    static Bitmap finish(Bitmap content, int s, int shape) {
        Bitmap base = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas bc = new Canvas(base);
        Paint dp = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        dp.setColorFilter(tintFilter());
        float z = Math.max(1f, zoom / 100f);
        bc.save();
        bc.scale(z, z, s / 2f, s / 2f);
        bc.drawBitmap(content, 0, 0, dp);
        bc.restore();
        if (gloss) {
            Paint gp = new Paint();
            gp.setShader(new LinearGradient(0, 0, 0, s * 0.55f, 0x38FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
            bc.drawRect(0, 0, s, s * 0.55f, gp);
        }
        Path path = shapePath(shape, s);
        Bitmap out = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas oc = new Canvas(out);
        oc.drawBitmap(base, 0, 0, null);
        Paint m = new Paint(Paint.ANTI_ALIAS_FLAG);
        m.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        oc.drawPath(path, m);
        if (border) {
            Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
            st.setStyle(Paint.Style.STROKE);
            st.setStrokeWidth(Math.max(1f, s * 0.012f));
            st.setColor(0x33FFFFFF);
            oc.drawPath(path, st);
        }
        return out;
    }
}
