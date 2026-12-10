package com.azri.launcher;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Shader;
import android.text.format.DateFormat;
import android.view.View;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Jam layar kunci bergaya kaca (liquid glass) dengan angka tinggi dan ramping.
 * Angka digambar sendiri dari garis (bukan font), jadi tebalnya bisa diatur tanpa mengubah tinggi.
 * View ini ditaruh DI BAWAH lapisan objek wallpaper, sehingga jam terlihat masuk ke belakang objek.
 */
class DepthClock extends View {
    private Bitmap cache;
    private String shown = "";
    private int top;
    private int sig;

    private final BroadcastReceiver tick = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { invalidate(); }
    };

    DepthClock(Context c) { super(c); }

    static int heightPx(Context c) { return Math.round(P.num(c, "depthH", 34) / 100f * Ui.sh()); }

    /** Posisi atas view di layar: dipakai untuk menggeser tekstur kaca supaya pas dengan wallpaper. */
    void setTopOffset(int t) {
        top = t;
        setTranslationY(t);
        shown = "";
        invalidate();
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        try { getContext().registerReceiver(tick, f); } catch (Exception e) { }
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        try { getContext().unregisterReceiver(tick); } catch (Exception e) { }
    }

    private String now() {
        boolean h24 = DateFormat.is24HourFormat(getContext());
        return new SimpleDateFormat(h24 ? "HH:mm" : "hh:mm", Locale.US).format(new Date());
    }

    @Override protected void onDraw(Canvas c) {
        String t = now();
        int s = P.num(getContext(), "clockW", 26) * 1000 + P.num(getContext(), "clockGlass", 50);
        if (cache == null || !t.equals(shown) || s != sig || cache.getWidth() != getWidth() || cache.getHeight() != getHeight()) build(t, s);
        if (cache != null) c.drawBitmap(cache, 0, 0, null);
    }

    // ------------------------------------------------------------ gambar

    private void build(String t, int s) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (cache == null || cache.getWidth() != w || cache.getHeight() != h) cache = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        else cache.eraseColor(0);
        shown = t;
        sig = s;
        Canvas c = new Canvas(cache);

        // ukuran: 4 angka + titik dua + 4 celah
        float cw = w * 0.84f / 5.44f;
        float ch = Math.min(h * 0.96f, cw * 5.4f);
        float cc = cw * 0.40f, gap = cw * 0.26f;
        float total = 4 * cw + cc + 4 * gap;
        float x = (w - total) / 2f, y0 = (h - ch) / 2f;
        float st = Math.max(Ui.dp(7), cw * P.num(getContext(), "clockW", 26) / 100f);

        Path all = new Path();
        float dw = cw - st, dh = ch - st;
        // posisi kiri tiap sel: angka 1, angka 2, titik dua, angka 3, angka 4
        float[] xs = new float[5];
        xs[0] = x;
        xs[1] = x + cw + gap;
        xs[2] = x + 2 * (cw + gap);
        xs[3] = xs[2] + cc + gap;
        xs[4] = xs[3] + cw + gap;
        for (int i = 0; i < 5 && i < t.length(); i++) {
            char ch1 = t.charAt(i);
            if (ch1 == ':') {
                float cx = xs[i] + cc / 2f;
                float a = y0 + ch * 0.36f, b = y0 + ch * 0.64f;
                all.moveTo(cx, a);
                all.lineTo(cx, a + st * 0.3f);
                all.moveTo(cx, b);
                all.lineTo(cx, b + st * 0.3f);
            } else {
                all.addPath(digit(ch1, dw, dh), xs[i] + st / 2f, y0 + st / 2f);
            }
        }

        float rimW = Math.max(Ui.dp(1.4f), st * 0.07f);
        float glass = P.num(getContext(), "clockGlass", 50) / 100f; // 0 = padat, 1 = bening

        // bayangan lembut
        Paint sh = stroke(st + Ui.dp(3));
        sh.setColor(0x38000000);
        sh.setMaskFilter(new BlurMaskFilter(Ui.dp(9), BlurMaskFilter.Blur.NORMAL));
        c.drawPath(all, sh);

        // tepi terang (gradasi: kiri-atas terang, kanan-bawah redup)
        Paint rim = stroke(st);
        rim.setShader(new LinearGradient(0, y0, w, y0 + ch,
                new int[]{0xFFFFFFFF, 0x66FFFFFF, 0xB8FFFFFF}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawPath(all, rim);

        // lubangi tengah supaya tinggal garis tepi
        Paint clr = stroke(st - 2 * rimW);
        clr.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        c.drawPath(all, clr);

        // isi kaca: wallpaper buram yang dicerahkan
        Paint body = stroke(st - 2 * rimW + 1.5f);
        Bitmap wall = Backdrop.wall;
        if (wall != null) {
            BitmapShader bs = new BitmapShader(wall, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            Matrix m = new Matrix();
            m.setScale(w / (float) wall.getWidth(), 1f);
            m.postTranslate(0, -top);
            bs.setLocalMatrix(m);
            body.setShader(bs);
            body.setColorFilter(new ColorMatrixColorFilter(new ColorMatrix(new float[]{
                    1.22f, 0, 0, 0, 30, 0, 1.22f, 0, 0, 30, 0, 0, 1.22f, 0, 30, 0, 0, 0, 1, 0})));
            body.setAlpha(Math.round(255 * (0.96f - 0.55f * glass)));
        } else {
            body.setColor(0x66FFFFFF);
        }
        c.drawPath(all, body);

        // kilau tipis dari atas
        Paint shine = stroke(st - 2 * rimW + 1.5f);
        shine.setShader(new LinearGradient(0, y0, 0, y0 + ch,
                new int[]{0x70FFFFFF, 0x10FFFFFF, 0x30FFFFFF}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        c.drawPath(all, shine);
    }

    private static Paint stroke(float w) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        return p;
    }

    // ------------------------------------------------------------ bentuk angka (garis tengah)

    private static float[] pt(RectF o, float deg) {
        double a = Math.toRadians(deg);
        return new float[]{o.centerX() + o.width() / 2f * (float) Math.cos(a), o.centerY() + o.height() / 2f * (float) Math.sin(a)};
    }

    /** Garis tengah satu angka dalam kotak 0..w x 0..h. */
    static Path digit(char d, float w, float h) {
        Path p = new Path();
        float r = w / 2f;
        switch (d) {
            case '0':
                p.addRoundRect(new RectF(0, 0, w, h), r, r, Path.Direction.CW);
                break;
            case '1':
                p.moveTo(w * 0.04f, h * 0.17f);
                p.lineTo(w * 0.58f, 0);
                p.lineTo(w * 0.58f, h);
                break;
            case '2': {
                RectF top = new RectF(0, 0, w, w);
                p.moveTo(0, r);
                p.arcTo(top, 180, 180, false);
                p.cubicTo(w, h * 0.42f, 0, h * 0.55f, 0, h);
                p.lineTo(w, h);
                break;
            }
            case '3': {
                RectF up = new RectF(w * 0.02f, 0, w, h * 0.5f), lo = new RectF(0, h * 0.5f, w, h);
                float[] a = pt(up, 190);
                p.moveTo(a[0], a[1]);
                p.arcTo(up, 190, 260, false);
                float[] b = pt(lo, 270);
                p.lineTo(b[0], b[1]);
                p.arcTo(lo, 270, 270, false);
                break;
            }
            case '4':
                p.moveTo(w * 0.72f, h);
                p.lineTo(w * 0.72f, 0);
                p.lineTo(0, h * 0.68f);
                p.lineTo(w, h * 0.68f);
                break;
            case '5': {
                RectF bowl = new RectF(0, h * 0.38f, w, h);
                p.moveTo(w, 0);
                p.lineTo(w * 0.12f, 0);
                p.lineTo(0, h * 0.45f);
                float[] a = pt(bowl, 235);
                p.lineTo(a[0], a[1]);
                p.arcTo(bowl, 235, 275, false);
                break;
            }
            case '6':
                p.moveTo(w * 0.9f, 0);
                p.cubicTo(w * 0.25f, 0, 0, h * 0.25f, 0, h * 0.71f);
                p.addOval(new RectF(0, h * 0.42f, w, h), Path.Direction.CW);
                break;
            case '7':
                p.moveTo(0, 0);
                p.lineTo(w, 0);
                p.lineTo(w * 0.3f, h);
                break;
            case '8':
                p.addOval(new RectF(w * 0.06f, 0, w * 0.94f, h * 0.5f), Path.Direction.CW);
                p.addOval(new RectF(0, h * 0.46f, w, h), Path.Direction.CW);
                break;
            case '9': {
                Path six = digit('6', w, h);
                Matrix m = new Matrix();
                m.postRotate(180, w / 2f, h / 2f);
                six.transform(m);
                return six;
            }
            default:
                break;
        }
        return p;
    }
}
