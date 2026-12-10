package com.azri.launcher;

import android.app.WallpaperManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation;
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenter;
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions;
import java.io.File;
import java.io.FileOutputStream;

/**
 * Efek kedalaman layar kunci: mencari objek di wallpaper (gunung, orang, dll.) lalu menyimpannya sebagai
 * "mask". Lapisan objek digambar DI ATAS jam, jadi jam tampak berada di belakang objek.
 *
 * Tiga cara memotong:
 *  0 = AI Google (ML Kit Subject Segmentation, model diunduh Google Play Services). Kalau gagal, otomatis pakai cara 1.
 *  1 = Langit/cakrawala: dari atas ke bawah, bagian pertama yang beda warna dari langit dianggap objek. Tanpa AI, tanpa internet.
 *  2 = PNG sendiri: foto yang sama tapi latarnya sudah dihapus (transparan).
 */
class Depth {
    static final String[] MODES = {"Otomatis (AI Google)", "Langit / cakrawala (tanpa AI)", "PNG potongan sendiri"};

    interface Cb { void done(boolean ok); }

    private interface MaskCb { void got(Bitmap mask, String err); }

    private static boolean busy;
    private static final int MASK_W = 540;

    // ------------------------------------------------------------ berkas

    static File lockWallFile(Context c) { return new File(c.getFilesDir(), "lockwall.jpg"); }
    static File cutFile(Context c) { return new File(c.getFilesDir(), "depthcut.png"); }
    static File maskFile(Context c) { return new File(c.getFilesDir(), "depthmask.png"); }

    private static int wallId(Context c) {
        try { return WallpaperManager.getInstance(c).getWallpaperId(WallpaperManager.FLAG_SYSTEM); } catch (Throwable t) { return 0; }
    }

    /** Tanda keadaan: kalau berubah, mask harus dibuat ulang. */
    static String stamp(Context c) {
        return P.num(c, "wall", 0) + "|" + lockWallFile(c).lastModified() + "|" + new File(c.getFilesDir(), "wall.jpg").lastModified()
                + "|" + cutFile(c).lastModified() + "|" + P.num(c, "depthMode", 0) + "|" + P.num(c, "depthSens", 50)
                + "|" + wallId(c) + "|" + Ui.sw() + "x" + Ui.sh();
    }

    static boolean fresh(Context c) {
        if (!stamp(c).equals(P.str(c, "depthStamp", ""))) return false;
        // AI belum siap (model belum terunduh): coba lagi beberapa kali di lain waktu
        if (P.num(c, "depthMode", 0) == 0 && P.num(c, "depthFb", 0) > 0 && P.num(c, "depthFb", 0) < 3) return false;
        return maskFile(c).exists() || P.bool(c, "depthNone", false);
    }

    // ------------------------------------------------------------ gambar

    /** Potong tengah (center-crop) ke ukuran layar. */
    static Bitmap cover(Bitmap b, int W, int H) {
        if (b.getWidth() == W && b.getHeight() == H) return b;
        float sc = Math.max(W / (float) b.getWidth(), H / (float) b.getHeight());
        float w = b.getWidth() * sc, h = b.getHeight() * sc;
        Bitmap out = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        new Canvas(out).drawBitmap(b, null, new RectF((W - w) / 2f, (H - h) / 2f, (W + w) / 2f, (H + h) / 2f), new Paint(Paint.FILTER_BITMAP_FLAG));
        return out;
    }

    /** Wallpaper layar kunci seukuran layar, atau null kalau tidak bisa dibaca / bukan foto. */
    static Bitmap source(Context c) {
        try {
            int W = Ui.sw(), H = Ui.sh();
            Bitmap b = null;
            File lf = lockWallFile(c);
            if (lf.exists()) b = BitmapFactory.decodeFile(lf.getAbsolutePath());
            int wall = P.num(c, "wall", 0);
            if (b == null && wall == -1) {
                File f = new File(c.getFilesDir(), "wall.jpg");
                if (f.exists()) b = BitmapFactory.decodeFile(f.getAbsolutePath());
            }
            if (b != null) return cover(b, W, H);
            if (wall != 0) return null;
            Drawable d = WallpaperManager.getInstance(c).getDrawable();
            if (d == null) return null;
            int dw = d.getIntrinsicWidth(), dh = d.getIntrinsicHeight();
            if (dw <= 0 || dh <= 0) return null;
            Bitmap full = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(full);
            float sc = Math.max(W / (float) dw, H / (float) dh);
            int w = Math.round(dw * sc), h = Math.round(dh * sc);
            d.setBounds((W - w) / 2, (H - h) / 2, (W + w) / 2, (H + h) / 2);
            d.draw(cv);
            return full;
        } catch (Throwable t) {
            return null;
        }
    }

    static Bitmap loadMask(Context c) {
        try {
            File f = maskFile(c);
            return f.exists() ? BitmapFactory.decodeFile(f.getAbsolutePath()) : null;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Wallpaper yang hanya menyisakan objeknya (sisanya transparan). */
    static Bitmap foreground(Bitmap src, Bitmap mask) {
        Bitmap out = Bitmap.createBitmap(src.getWidth(), src.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        c.drawBitmap(src, 0, 0, null);
        Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
        p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        c.drawBitmap(mask, null, new Rect(0, 0, out.getWidth(), out.getHeight()), p);
        return out;
    }

    /** Ambil alpha sebuah gambar dan jadikan mask putih ukuran kecil. */
    private static Bitmap toMask(Bitmap a) {
        int mw = MASK_W, mh = Math.max(8, Math.round(mw * a.getHeight() / (float) a.getWidth()));
        Bitmap small = a.getWidth() == mw ? a : Bitmap.createScaledBitmap(a, mw, mh, true);
        Bitmap out = Bitmap.createBitmap(mw, mh, Bitmap.Config.ARGB_8888);
        Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
        p.setColor(0xFFFFFFFF);
        new Canvas(out).drawBitmap(small.extractAlpha(), 0, 0, p);
        return out;
    }

    /** Mask masuk akal? Objek harus ada, jangan memenuhi seluruh layar, dan jangan menutup jam sepenuhnya. */
    private static boolean sane(Bitmap m) {
        int w = m.getWidth(), h = m.getHeight();
        int[] px = new int[w * h];
        m.getPixels(px, 0, w, 0, 0, w, h);
        int y0 = (int) (h * 0.12f), y1 = (int) (h * 0.46f);
        long all = 0, band = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if ((px[y * w + x] >>> 24) > 127) {
                    all++;
                    if (y >= y0 && y < y1) band++;
                }
            }
        }
        double fa = all / (double) (w * h), fb = band / (double) (w * Math.max(1, y1 - y0));
        return fa > 0.005 && fa < 0.93 && fb < 0.85;
    }

    // ------------------------------------------------------------ cara 1: langit / cakrawala

    static Bitmap skyMask(Bitmap src, int sens) {
        final int w = 360;
        final int h = Math.max(8, Math.round(w * src.getHeight() / (float) src.getWidth()));
        Bitmap s = Bitmap.createScaledBitmap(src, w, h, true);
        int[] px = new int[w * h];
        s.getPixels(px, 0, w, 0, 0, w, h);
        float[] r = new float[w * h], g = new float[w * h], b = new float[w * h];
        for (int i = 0; i < px.length; i++) {
            r[i] = (px[i] >> 16) & 255;
            g[i] = (px[i] >> 8) & 255;
            b[i] = px[i] & 255;
        }
        float th = 80f - sens * 0.55f;
        th = th * th;
        final float thBack = th * 0.36f;
        final int look = Math.max(6, (int) (h * 0.10f));
        int[] e = new int[w];
        for (int x = 0; x < w; x++) {
            // warna langit acuan: rata-rata 3 baris teratas di sekitar kolom ini
            float rr = 0, gg = 0, bb = 0;
            int n = 0;
            for (int xx = Math.max(0, x - 3); xx <= Math.min(w - 1, x + 3); xx++) {
                for (int yy = 0; yy < 3; yy++) {
                    int i = yy * w + xx;
                    rr += r[i]; gg += g[i]; bb += b[i];
                    n++;
                }
            }
            rr /= n; gg /= n; bb /= n;
            int edge = h, y = 3;
            while (y < h) {
                if (d2(r, g, b, y * w + x, rr, gg, bb) <= th) {
                    // masih langit: acuan ikut bergeser pelan (langit berubah warna ke arah cakrawala)
                    int i = y * w + x;
                    rr += (r[i] - rr) * 0.08f;
                    gg += (g[i] - gg) * 0.08f;
                    bb += (b[i] - bb) * 0.08f;
                    y++;
                    continue;
                }
                // beda warna: harus bertahan 3 baris, kalau tidak itu cuma noise
                if (!(y + 2 < h && d2(r, g, b, (y + 1) * w + x, rr, gg, bb) > th && d2(r, g, b, (y + 2) * w + x, rr, gg, bb) > th)) { y++; continue; }
                // kalau tak lama kemudian warnanya balik jadi langit, itu awan / burung, bukan objek: dilewati
                int resume = -1, ok = 0;
                for (int yy = y + 3; yy < Math.min(h, y + look); yy++) {
                    if (d2(r, g, b, yy * w + x, rr, gg, bb) <= thBack) {
                        if (++ok >= 3) { resume = yy; break; }
                    } else ok = 0;
                }
                if (resume < 0) { edge = y; break; }
                y = resume;
            }
            e[x] = edge;
        }
        // haluskan lonjakan kecil (median 3, dua kali)
        for (int pass = 0; pass < 2; pass++) {
            int[] m = new int[w];
            for (int x = 0; x < w; x++) {
                int a = e[Math.max(0, x - 1)], bb2 = e[x], c2 = e[Math.min(w - 1, x + 1)];
                m[x] = Math.max(Math.min(a, bb2), Math.min(Math.max(a, bb2), c2));
            }
            e = m;
        }
        int[] o = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                float t = (y - e[x] + 1.5f) / 3f;
                int a = t <= 0 ? 0 : (t >= 1 ? 255 : (int) (t * 255));
                o[y * w + x] = (a << 24) | 0x00FFFFFF;
            }
        }
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        out.setPixels(o, 0, w, 0, 0, w, h);
        return out;
    }

    private static float d2(float[] r, float[] g, float[] b, int i, float rr, float gg, float bb) {
        float dr = r[i] - rr, dg = g[i] - gg, db = b[i] - bb;
        return dr * dr + dg * dg + db * db;
    }

    // ------------------------------------------------------------ cara 0: AI Google

    private static void ml(Bitmap src0, final MaskCb cb) {
        final boolean[] done = {false};
        final Handler main = new Handler(Looper.getMainLooper());
        // kalau AI tidak menjawab (model belum terunduh / Play Services bermasalah), jangan menggantung selamanya
        main.postDelayed(() -> {
            if (!done[0]) { done[0] = true; cb.got(null, "AI Google tidak menjawab (model belum terunduh? butuh internet)"); }
        }, 15000);
        try {
            int mx = Math.max(src0.getWidth(), src0.getHeight());
            Bitmap src = mx > 1280 ? Bitmap.createScaledBitmap(src0, Math.round(src0.getWidth() * 1280f / mx), Math.round(src0.getHeight() * 1280f / mx), true) : src0;
            SubjectSegmenterOptions o = new SubjectSegmenterOptions.Builder().enableForegroundBitmap().build();
            final SubjectSegmenter seg = SubjectSegmentation.getClient(o);
            seg.process(InputImage.fromBitmap(src, 0))
                    .addOnSuccessListener(r -> {
                        if (done[0]) return;
                        done[0] = true;
                        Bitmap m = null;
                        String err = null;
                        try {
                            Bitmap fg = r.getForegroundBitmap();
                            if (fg != null) m = toMask(fg); else err = "AI tidak mengembalikan objek";
                        } catch (Throwable t) { m = null; err = "AI error: " + t.getClass().getSimpleName(); }
                        try { seg.close(); } catch (Throwable t) { }
                        cb.got(m, err);
                    })
                    .addOnFailureListener(e -> {
                        if (done[0]) return;
                        done[0] = true;
                        try { seg.close(); } catch (Throwable t) { }
                        cb.got(null, "AI Google gagal: " + e.getMessage());
                    });
        } catch (Throwable t) {
            if (!done[0]) { done[0] = true; cb.got(null, "AI Google tidak tersedia (" + t.getClass().getSimpleName() + ")"); }
        }
    }

    // ------------------------------------------------------------ pembuatan mask

    /** Buat mask sesuai setelan, simpan, lalu panggil cb di thread utama. Aman dipanggil dari thread mana pun. */
    static void generate(Context ctx, final Cb cb) {
        final Context c = ctx.getApplicationContext();
        synchronized (Depth.class) {
            if (busy) { post(cb, false); return; }
            busy = true;
        }
        new Thread(() -> {
            try {
                final Bitmap src = source(c);
                if (src == null) {
                    P.setStr(c, "depthSrc", "none");
                    finish(c, null, false, "wallpaper tidak terbaca", cb);
                    return;
                }
                P.setStr(c, "depthSrc", "ok");
                final int mode = P.num(c, "depthMode", 0);
                final int sens = P.num(c, "depthSens", 50);
                if (mode == 2) {
                    Bitmap cut = BitmapFactory.decodeFile(cutFile(c).getAbsolutePath());
                    finish(c, cut == null ? null : toMask(cover(cut, src.getWidth(), src.getHeight())), false,
                            cut == null ? "PNG potongan belum dipilih" : "PNG potongan", cb);
                } else if (mode == 1) {
                    finish(c, skyMask(src, sens), false, "cara langit", cb);
                } else {
                    ml(src, (m, err) -> {
                        if (m != null && sane(m)) finish(c, m, false, "AI Google", cb);
                        else {
                            final String why = (m == null ? err : "AI tidak menemukan objek jelas") + ", dicoba cara langit";
                            new Thread(() -> finish(c, skyMask(src, sens), true, why, cb)).start();
                        }
                    });
                }
            } catch (Throwable t) {
                finish(c, null, false, "error: " + t.getClass().getSimpleName(), cb);
            }
        }).start();
    }

    private static void finish(final Context c, final Bitmap mask, final boolean fallback, final String how, final Cb cb) {
        new Thread(() -> {
            boolean ok = false;
            try {
                if (mask != null && sane(mask)) {
                    FileOutputStream fo = new FileOutputStream(maskFile(c));
                    mask.compress(Bitmap.CompressFormat.PNG, 100, fo);
                    fo.close();
                    P.setBool(c, "depthNone", false);
                    P.setStr(c, "depthWhy", "objek ketemu lewat " + how);
                    ok = true;
                } else {
                    maskFile(c).delete();
                    P.setBool(c, "depthNone", true);
                    P.setStr(c, "depthWhy", "objek tidak ketemu (" + how + ")");
                }
                P.setNum(c, "depthFb", fallback ? P.num(c, "depthFb", 0) + 1 : 0);
                P.setStr(c, "depthStamp", stamp(c));
            } catch (Throwable t) { ok = false; }
            synchronized (Depth.class) { busy = false; }
            post(cb, ok);
        }).start();
    }

    /** Ringkasan keadaan efek kedalaman untuk ditampilkan di Setelan. */
    static String status(Context c) {
        if (!P.bool(c, "depth", true)) return "Efek kedalaman dimatikan.";
        boolean photo = lockWallFile(c).exists() || (P.num(c, "wall", 0) == -1 && new File(c.getFilesDir(), "wall.jpg").exists());
        if (!photo && "none".equals(P.str(c, "depthSrc", ""))) {
            return "Wallpaper sistem tidak bisa dibaca Noble, jadi efek tidak jalan. Pilih foto lewat \"Foto wallpaper layar kunci\".";
        }
        String why = P.str(c, "depthWhy", "");
        if (why.isEmpty()) return photo ? "Belum diproses. Tekan \"Buat ulang potongan objek sekarang\"." : "Belum diproses. Pilih foto wallpaper layar kunci, lalu tekan \"Buat ulang\".";
        return (photo ? "Foto: oke. " : "") + "Hasil terakhir: " + why + ".";
    }

    private static void post(final Cb cb, final boolean ok) {
        if (cb == null) return;
        new Handler(Looper.getMainLooper()).post(() -> cb.done(ok));
    }
}
