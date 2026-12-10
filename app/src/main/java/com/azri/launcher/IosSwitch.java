package com.azri.launcher;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

/** Saklar bergaya iOS: lintasan hijau, kenop putih bulat dengan bayangan, geser halus. */
class IosSwitch extends View {
    interface Change { void on(boolean checked); }
    private boolean on;
    private float t; // 0..1
    private Change cb;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    IosSwitch(Context c) {
        super(c);
        setMinimumWidth(Ui.dp(51));
        setMinimumHeight(Ui.dp(31));
        setOnClickListener(v -> set(!on, true));
    }

    void setChecked(boolean b) { on = b; t = b ? 1f : 0f; invalidate(); }
    boolean isChecked() { return on; }
    void onChange(Change c) { cb = c; }

    private void set(boolean b, boolean fire) {
        on = b;
        ValueAnimator a = ValueAnimator.ofFloat(t, b ? 1f : 0f);
        a.setDuration(200);
        a.addUpdateListener(x -> { t = (float) x.getAnimatedValue(); invalidate(); });
        a.start();
        performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
        if (fire && cb != null) cb.on(b);
    }

    @Override protected void onMeasure(int w, int h) { setMeasuredDimension(Ui.dp(51), Ui.dp(31)); }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        int off = 0xFF39393D, onc = 0xFF34C759;
        int col = blend(off, onc, t);
        p.setColor(col);
        c.drawRoundRect(new RectF(0, 0, w, h), h / 2, h / 2, p);
        float m = Ui.dp(2), d = h - 2 * m;
        float x = m + (w - 2 * m - d) * t;
        p.setColor(0x33000000);
        c.drawCircle(x + d / 2, m + d / 2 + Ui.dp(1.2f), d / 2 + Ui.dp(0.6f), p);
        p.setColor(0xFFFFFFFF);
        c.drawCircle(x + d / 2, m + d / 2, d / 2, p);
    }

    private static int blend(int a, int b, float f) {
        int r = (int) (((a >> 16) & 255) * (1 - f) + ((b >> 16) & 255) * f);
        int g = (int) (((a >> 8) & 255) * (1 - f) + ((b >> 8) & 255) * f);
        int bl = (int) ((a & 255) * (1 - f) + (b & 255) * f);
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }
}
