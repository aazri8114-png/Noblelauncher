package com.azri.launcher;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.View;

/**
 * Kaca cair (liquid glass): isi diambil dari blur latar tepat di belakang view,
 * ditambah lapisan terang, kilau lembut di atas, dan garis tepi mengilap (specular).
 */
class LiquidDrawable extends Drawable {
    private final float r;
    private final int tint, fallback;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path clip = new Path();
    private final RectF rf = new RectF();
    private final int[] loc = new int[2];

    LiquidDrawable(float rDp, int tint, int fallback) {
        this.r = Ui.dp(rDp);
        this.tint = tint;
        this.fallback = fallback;
    }

    @Override public void draw(Canvas c) {
        rf.set(getBounds());
        float rad = Math.min(r, Math.min(rf.width(), rf.height()) / 2f);
        clip.reset();
        clip.addRoundRect(rf, rad, rad, Path.Direction.CW);
        c.save();
        c.clipPath(clip);

        Bitmap bg = null;
        View v = getCallback() instanceof View ? (View) getCallback() : null;
        if (v != null) bg = Backdrop.isAct(v) ? Backdrop.wall : Backdrop.shot;
        if (bg != null) {
            v.getLocationOnScreen(loc);
            c.save();
            c.translate(-loc[0] + rf.left, -loc[1] + rf.top);
            p.setShader(null);
            p.setColor(0xFFFFFFFF);
            c.drawBitmap(bg, 0, 0, p);
            c.restore();
            p.setColor(tint);
            c.drawRect(rf, p);
        } else {
            p.setShader(null);
            p.setColor(fallback);
            c.drawRect(rf, p);
        }
        // kilau lembut dari atas
        p.setShader(new LinearGradient(0, rf.top, 0, rf.top + rf.height() * 0.55f, 0x26FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawRect(rf, p);
        p.setShader(null);
        c.restore();

        // tepi specular: terang di kiri atas dan kanan bawah, redup di tengah
        float sw = Math.max(1f, Ui.dp(1f));
        Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
        st.setStyle(Paint.Style.STROKE);
        st.setStrokeWidth(sw);
        st.setShader(new LinearGradient(rf.left, rf.top, rf.right, rf.bottom,
                new int[]{0xCCFFFFFF, 0x1AFFFFFF, 0x0DFFFFFF, 0x80FFFFFF}, new float[]{0f, 0.4f, 0.65f, 1f}, Shader.TileMode.CLAMP));
        RectF in = new RectF(rf.left + sw / 2, rf.top + sw / 2, rf.right - sw / 2, rf.bottom - sw / 2);
        c.drawRoundRect(in, rad, rad, st);
    }

    @Override public void setAlpha(int a) { }
    @Override public void setColorFilter(ColorFilter f) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
