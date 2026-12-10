package com.azri.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

/** Ikon garis ala SF Symbols, digambar manual (tanpa file gambar). */
class Glyphs {
    private static void poly(Canvas c, Paint p, float r, boolean fill, float... v) {
        Path q = new Path();
        q.moveTo(v[0] * r, v[1] * r);
        for (int i = 2; i < v.length; i += 2) q.lineTo(v[i] * r, v[i + 1] * r);
        if (fill) q.close();
        p.setStyle(fill ? Paint.Style.FILL : Paint.Style.STROKE);
        c.drawPath(q, p);
    }

    static void draw(Canvas c, String n, float cx, float cy, float r, Paint p) {
        c.save();
        c.translate(cx, cy);
        p.setStrokeWidth(r * 0.16f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStyle(Paint.Style.STROKE);
        switch (n) {
            case "plus":
                c.drawLine(-r * 0.8f, 0, r * 0.8f, 0, p);
                c.drawLine(0, -r * 0.8f, 0, r * 0.8f, p);
                break;
            case "power": {
                float ra = r * 0.75f;
                c.drawArc(new RectF(-ra, -ra, ra, ra), -50, 280, false, p);
                c.drawLine(0, -r * 0.95f, 0, -r * 0.1f, p);
                break;
            }
            case "wifi": {
                for (int k = 1; k <= 3; k++) {
                    float ra = r * 0.45f * k;
                    c.drawArc(new RectF(-ra, r * 0.7f - ra, ra, r * 0.7f + ra), 225, 90, false, p);
                }
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(0, r * 0.7f, r * 0.12f, p);
                break;
            }
            case "bt": poly(c, p, r, false, -0.5f, -0.5f, 0.5f, 0.5f, 0, 1, 0, -1, 0.5f, -0.5f, -0.5f, 0.5f); break;
            case "plane": poly(c, p, r, true, 0, -1, 0.18f, -0.3f, 1, 0.25f, 1, 0.5f, 0.18f, 0.3f, 0.12f, 0.8f,
                    0.4f, 0.95f, 0.4f, 1.1f, 0, 1, -0.4f, 1.1f, -0.4f, 0.95f, -0.12f, 0.8f, -0.18f, 0.3f,
                    -1, 0.5f, -1, 0.25f, -0.18f, -0.3f); break;
            case "data": {
                p.setStyle(Paint.Style.FILL);
                for (int i = 0; i < 4; i++) {
                    float h = (0.4f + 0.4f * i) * r, l = (-0.9f + 0.5f * i) * r;
                    c.drawRoundRect(new RectF(l, 0.9f * r - h, l + 0.3f * r, 0.9f * r), r * 0.08f, r * 0.08f, p);
                }
                break;
            }
            case "rotate": {
                float ra = r * 0.8f;
                c.drawArc(new RectF(-ra, -ra, ra, ra), 40, 280, false, p);
                float ax = (float) Math.cos(Math.toRadians(40)) * ra, ay = (float) Math.sin(Math.toRadians(40)) * ra;
                p.setStyle(Paint.Style.FILL);
                Path t = new Path();
                t.moveTo(ax - 0.35f * r, ay - 0.35f * r);
                t.lineTo(ax + 0.4f * r, ay - 0.05f * r);
                t.lineTo(ax - 0.1f * r, ay + 0.45f * r);
                t.close();
                c.drawPath(t, p);
                break;
            }
            case "moon": {
                Path a = new Path(), b = new Path();
                a.addCircle(0, 0, 0.85f * r, Path.Direction.CW);
                b.addCircle(0.45f * r, -0.35f * r, 0.75f * r, Path.Direction.CW);
                a.op(b, Path.Op.DIFFERENCE);
                p.setStyle(Paint.Style.FILL);
                c.drawPath(a, p);
                break;
            }
            case "torch": {
                poly(c, p, r, true, -0.6f, -1, 0.6f, -1, 0.35f, -0.25f, -0.35f, -0.25f);
                p.setStyle(Paint.Style.FILL);
                c.drawRoundRect(new RectF(-0.35f * r, -0.1f * r, 0.35f * r, r), r * 0.15f, r * 0.15f, p);
                break;
            }
            case "pin": {
                Path a = new Path(), t = new Path(), h = new Path();
                a.addCircle(0, -0.25f * r, 0.65f * r, Path.Direction.CW);
                t.moveTo(-0.55f * r, 0.05f * r); t.lineTo(0.55f * r, 0.05f * r); t.lineTo(0, r); t.close();
                a.op(t, Path.Op.UNION);
                h.addCircle(0, -0.25f * r, 0.25f * r, Path.Direction.CW);
                a.op(h, Path.Op.DIFFERENCE);
                p.setStyle(Paint.Style.FILL);
                c.drawPath(a, p);
                break;
            }
            case "calc": {
                c.drawRoundRect(new RectF(-0.75f * r, -0.95f * r, 0.75f * r, 0.95f * r), r * 0.2f, r * 0.2f, p);
                c.drawLine(-0.45f * r, -0.5f * r, 0.45f * r, -0.5f * r, p);
                p.setStyle(Paint.Style.FILL);
                for (int i = 0; i < 3; i++) for (int j = 0; j < 2; j++)
                    c.drawCircle((-0.35f + 0.35f * i) * r, (0.05f + 0.4f * j) * r, r * 0.09f, p);
                break;
            }
            case "timer": {
                c.drawCircle(0, 0.15f * r, 0.8f * r, p);
                c.drawLine(0, 0.15f * r, 0.4f * r, -0.25f * r, p);
                c.drawLine(-0.25f * r, -0.95f * r, 0.25f * r, -0.95f * r, p);
                break;
            }
            case "camera": {
                c.drawRoundRect(new RectF(-r, -0.55f * r, r, 0.85f * r), r * 0.25f, r * 0.25f, p);
                c.drawCircle(0, 0.15f * r, 0.38f * r, p);
                poly(c, p, r, false, -0.4f, -0.55f, -0.25f, -0.85f, 0.25f, -0.85f, 0.4f, -0.55f);
                break;
            }
            case "gear": {
                c.drawCircle(0, 0, 0.5f * r, p);
                for (int k = 0; k < 8; k++) {
                    double a = Math.PI * k / 4;
                    c.drawLine((float) Math.cos(a) * 0.75f * r, (float) Math.sin(a) * 0.75f * r,
                            (float) Math.cos(a) * r, (float) Math.sin(a) * r, p);
                }
                break;
            }
            case "sun": {
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(0, 0, 0.38f * r, p);
                p.setStyle(Paint.Style.STROKE);
                for (int k = 0; k < 8; k++) {
                    double a = Math.PI * k / 4;
                    c.drawLine((float) Math.cos(a) * 0.62f * r, (float) Math.sin(a) * 0.62f * r,
                            (float) Math.cos(a) * 0.95f * r, (float) Math.sin(a) * 0.95f * r, p);
                }
                break;
            }
            case "vol": {
                poly(c, p, r, true, -0.9f, -0.3f, -0.45f, -0.3f, 0.1f, -0.8f, 0.1f, 0.8f, -0.45f, 0.3f, -0.9f, 0.3f);
                p.setStyle(Paint.Style.STROKE);
                for (int k = 1; k <= 2; k++) {
                    float ra = (0.35f * k + 0.1f) * r;
                    c.drawArc(new RectF(0.1f * r - ra, -ra, 0.1f * r + ra, ra), -45, 90, false, p);
                }
                break;
            }
            case "play": poly(c, p, r, true, -0.45f, -0.8f, 0.8f, 0, -0.45f, 0.8f); break;
            case "pause": {
                p.setStyle(Paint.Style.FILL);
                c.drawRoundRect(new RectF(-0.6f * r, -0.8f * r, -0.2f * r, 0.8f * r), r * 0.1f, r * 0.1f, p);
                c.drawRoundRect(new RectF(0.2f * r, -0.8f * r, 0.6f * r, 0.8f * r), r * 0.1f, r * 0.1f, p);
                break;
            }
            case "next":
                poly(c, p, r, true, -0.9f, -0.7f, 0, 0, -0.9f, 0.7f);
                poly(c, p, r, true, 0, -0.7f, 0.9f, 0, 0, 0.7f);
                break;
            case "prev":
                poly(c, p, r, true, 0.9f, -0.7f, 0, 0, 0.9f, 0.7f);
                poly(c, p, r, true, 0, -0.7f, -0.9f, 0, 0, 0.7f);
                break;
            case "bolt": poly(c, p, r, true, 0.2f, -1, -0.6f, 0.15f, -0.05f, 0.15f, -0.25f, 1, 0.6f, -0.2f, 0.05f, -0.2f); break;
            case "search": {
                c.drawCircle(-0.15f * r, -0.15f * r, 0.6f * r, p);
                c.drawLine(0.3f * r, 0.3f * r, 0.95f * r, 0.95f * r, p);
                break;
            }
            case "lock": {
                p.setStyle(Paint.Style.FILL);
                c.drawRoundRect(new RectF(-0.7f * r, -0.1f * r, 0.7f * r, 0.95f * r), r * 0.2f, r * 0.2f, p);
                p.setStyle(Paint.Style.STROKE);
                c.drawArc(new RectF(-0.45f * r, -0.95f * r, 0.45f * r, -0.05f * r), 180, 180, false, p);
                c.drawLine(-0.45f * r, -0.5f * r, -0.45f * r, -0.1f * r, p);
                c.drawLine(0.45f * r, -0.5f * r, 0.45f * r, -0.1f * r, p);
                break;
            }
            case "note": {
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(-0.4f * r, 0.65f * r, 0.35f * r, p);
                p.setStyle(Paint.Style.STROKE);
                c.drawLine(-0.05f * r, 0.65f * r, -0.05f * r, -0.8f * r, p);
                c.drawLine(-0.05f * r, -0.8f * r, 0.7f * r, -0.5f * r, p);
                break;
            }
            case "home": poly(c, p, r, true, -0.8f, 0, 0, -0.85f, 0.8f, 0, 0.8f, 0.85f, -0.8f, 0.85f); break;
            case "layers": {
                poly(c, p, r, true, 0, -0.9f, 0.95f, -0.35f, 0, 0.2f, -0.95f, -0.35f);
                poly(c, p, r, false, -0.95f, 0.15f, 0, 0.7f, 0.95f, 0.15f);
                break;
            }
            case "bell": {
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(0, -0.2f * r, 0.6f * r, p);
                poly(c, p, r, true, -0.6f, -0.2f, 0.6f, -0.2f, 0.85f, 0.55f, -0.85f, 0.55f);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(0, 0.8f * r, 0.18f * r, p);
                break;
            }
            case "image": {
                c.drawRoundRect(new RectF(-0.95f * r, -0.75f * r, 0.95f * r, 0.75f * r), r * 0.2f, r * 0.2f, p);
                poly(c, p, r, false, -0.8f, 0.5f, -0.1f, -0.1f, 0.3f, 0.35f, 0.55f, 0.1f, 0.85f, 0.5f);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(-0.4f * r, -0.3f * r, 0.15f * r, p);
                break;
            }
            case "grid": {
                p.setStyle(Paint.Style.FILL);
                float[][] q = {{-0.9f, -0.9f}, {0.1f, -0.9f}, {-0.9f, 0.1f}, {0.1f, 0.1f}};
                for (float[] k : q) c.drawRoundRect(new RectF(k[0] * r, k[1] * r, (k[0] + 0.8f) * r, (k[1] + 0.8f) * r), r * 0.18f, r * 0.18f, p);
                break;
            }
            case "text": {
                c.drawLine(-0.8f * r, -0.55f * r, 0.8f * r, -0.55f * r, p);
                c.drawLine(-0.8f * r, 0, 0.8f * r, 0, p);
                c.drawLine(-0.8f * r, 0.55f * r, 0.3f * r, 0.55f * r, p);
                break;
            }
            case "eye": {
                c.drawOval(new RectF(-r, -0.55f * r, r, 0.55f * r), p);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(0, 0, 0.27f * r, p);
                break;
            }
            case "island": {
                p.setStyle(Paint.Style.FILL);
                c.drawRoundRect(new RectF(-0.95f * r, -0.35f * r, 0.95f * r, 0.35f * r), r * 0.35f, r * 0.35f, p);
                break;
            }
            case "down": {
                c.drawLine(0, -0.9f * r, 0, 0.8f * r, p);
                poly(c, p, r, false, -0.6f, 0.2f, 0, 0.85f, 0.6f, 0.2f);
                break;
            }
            case "info": {
                c.drawCircle(0, 0, 0.9f * r, p);
                c.drawLine(0, -0.05f * r, 0, 0.5f * r, p);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(0, -0.42f * r, 0.1f * r, p);
                break;
            }
            case "battery": {
                c.drawRoundRect(new RectF(-0.95f * r, -0.5f * r, 0.75f * r, 0.5f * r), r * 0.2f, r * 0.2f, p);
                p.setStyle(Paint.Style.FILL);
                c.drawRoundRect(new RectF(-0.78f * r, -0.33f * r, 0.1f * r, 0.33f * r), r * 0.1f, r * 0.1f, p);
                c.drawRect(0.82f * r, -0.2f * r, 0.97f * r, 0.2f * r, p);
                break;
            }
            case "cast": {
                c.drawRoundRect(new RectF(-0.95f * r, -0.7f * r, 0.95f * r, 0.7f * r), r * 0.15f, r * 0.15f, p);
                for (int k = 1; k <= 2; k++) {
                    float ra = 0.35f * k * r;
                    c.drawArc(new RectF(-0.95f * r - ra, 0.7f * r - ra, -0.95f * r + ra, 0.7f * r + ra), -90, 90, false, p);
                }
                break;
            }
            case "shot": {
                float a = 0.9f * r, b = 0.4f * r;
                poly(c, p, r, false, -0.9f, -0.4f, -0.9f, -0.9f, -0.4f, -0.9f);
                poly(c, p, r, false, 0.4f, -0.9f, 0.9f, -0.9f, 0.9f, -0.4f);
                poly(c, p, r, false, 0.9f, 0.4f, 0.9f, 0.9f, 0.4f, 0.9f);
                poly(c, p, r, false, -0.4f, 0.9f, -0.9f, 0.9f, -0.9f, 0.4f);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(0, 0, 0.22f * r, p);
                break;
            }
            case "hotspot": {
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(0, 0, 0.18f * r, p);
                p.setStyle(Paint.Style.STROKE);
                for (int k = 1; k <= 2; k++) {
                    float ra = (0.35f + 0.4f * k) * r;
                    c.drawArc(new RectF(-ra, -ra, ra, ra), 140, 80, false, p);
                    c.drawArc(new RectF(-ra, -ra, ra, ra), -40, 80, false, p);
                }
                break;
            }
            default: c.drawCircle(0, 0, r * 0.5f, p);
        }
        c.restore();
    }

    static Bitmap bmp(String n, int s, int color) {
        Bitmap b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        draw(new Canvas(b), n, s / 2f, s / 2f, s * 0.42f, p);
        return b;
    }
}

/** Tombol/tile berisi ikon, bisa bulat atau kotak membulat. */
class GlyphView extends View {
    String name;
    int fg = 0xFFFFFFFF, onColor = 0xFF0A84FF;
    int bgMode;      // 0 tanpa latar, 1 bulat, 2 kotak membulat
    boolean on;
    boolean darkOn;  // glyph gelap saat menyala
    float scale = 0.5f, rad = 22;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG);

    GlyphView(Context c, String name) {
        super(c);
        this.name = name;
        setClickable(true);
        setOnTouchListener((v, e) -> {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) v.animate().scaleX(0.9f).scaleY(0.9f).setDuration(80).start();
            else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) v.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
            return false;
        });
    }

    void setOn(boolean v) { if (on != v) { on = v; invalidate(); } }
    void setName(String n) { if (!n.equals(name)) { name = n; invalidate(); } }

    @Override protected void onDraw(Canvas cv) {
        float w = getWidth(), h = getHeight();
        if (bgMode > 0) {
            bp.setStyle(Paint.Style.FILL);
            bp.setColor(on ? onColor : 0x47FFFFFF);
            if (bgMode == 1) cv.drawCircle(w / 2, h / 2, Math.min(w, h) / 2, bp);
            else cv.drawRoundRect(new RectF(0, 0, w, h), Ui.dp(rad), Ui.dp(rad), bp);
            if (!on) {
                bp.setStyle(Paint.Style.STROKE);
                bp.setStrokeWidth(Math.max(1, Ui.dp(0.8f)));
                bp.setColor(0x33FFFFFF);
                if (bgMode == 1) cv.drawCircle(w / 2, h / 2, Math.min(w, h) / 2 - 1, bp);
                else cv.drawRoundRect(new RectF(1, 1, w - 1, h - 1), Ui.dp(rad), Ui.dp(rad), bp);
            }
        }
        p.setColor(on && darkOn ? 0xFF1C1C1E : fg);
        Glyphs.draw(cv, name, w / 2, h / 2, Math.min(w, h) * scale / 2, p);
    }
}

/** Slider vertikal gaya Control Center iOS. */
class VSlider extends View {
    interface Cb { void on(float v); }
    float value = 0.5f;
    Cb cb;
    final String glyph;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    VSlider(Context c, String glyph) { super(c); this.glyph = glyph; }

    void setValue(float v) { value = Math.max(0, Math.min(1, v)); invalidate(); }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) getParent().requestDisallowInterceptTouchEvent(true);
        float v = 1f - e.getY() / getHeight();
        setValue(v);
        if (cb != null) cb.on(value);
        return true;
    }

    @Override protected void onDraw(Canvas cv) {
        float w = getWidth(), h = getHeight(), r = w / 2f;
        RectF all = new RectF(0, 0, w, h);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x47FFFFFF);
        cv.drawRoundRect(all, r, r, p);
        cv.save();
        Path clip = new Path();
        clip.addRoundRect(all, r, r, Path.Direction.CW);
        cv.clipPath(clip);
        p.setColor(0xF2FFFFFF);
        cv.drawRect(0, h * (1 - value), w, h, p);
        cv.restore();
        p.setColor(value > 0.12f ? 0xFF48484A : 0xFFFFFFFF);
        Glyphs.draw(cv, glyph, w / 2, h - w * 0.5f, w * 0.2f, p);
    }
}
