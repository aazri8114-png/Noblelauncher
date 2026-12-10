package com.azri.launcher;

import android.content.Context;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Pusat Notifikasi iOS sebagai jendela overlay (geser turun dari kiri atas layar). */
class NotifPanel extends FrameLayout {
    private final Runnable close;
    private final ScrollView sv;
    private final LinearLayout col;
    private float downY;
    private final NotifService.Hook hook = new NotifService.Hook() { @Override void changed() { fill(); } };

    NotifPanel(Context c, Runnable close) {
        super(c);
        this.close = close;
        setBackground(Backdrop.full(true, 0x66000000));
        setFocusableInTouchMode(true);
        sv = new ScrollView(c);
        sv.setVerticalScrollBarEnabled(false);
        col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Ui.dp(16), Ui.statusH(c) + Ui.dp(18), Ui.dp(16), Ui.dp(40));
        sv.addView(col, new FrameLayout.LayoutParams(-1, -2));
        addView(sv, new FrameLayout.LayoutParams(-1, -1));
        fill();
    }

    private void fill() {
        Context c = getContext();
        col.removeAllViews();
        LinearLayout hd = new LinearLayout(c);
        hd.setGravity(Gravity.CENTER_VERTICAL);
        hd.addView(Ui.tv(c, "Notifikasi", 32, 0xFFFFFFFF, true), new LinearLayout.LayoutParams(0, -2, 1));
        TextView clr = Ui.tv(c, "Hapus semua", 14, 0xFF30D158, true);
        clr.setOnClickListener(v -> {
            if (NotifService.inst != null) NotifService.inst.cancelAllNotifications();
            close.run();
        });
        hd.addView(clr);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.bottomMargin = Ui.dp(14);
        col.addView(hd, hp);
        col.addView(NotifUi.cards(c, close, 25, false));
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        requestFocus();
        NotifService.hooks.add(hook);
        setAlpha(0);
        col.setTranslationY(-Ui.dp(30));
        animate().alpha(1).setDuration(200).start();
        col.animate().translationY(0).setDuration(300).setInterpolator(new DecelerateInterpolator(2f)).start();
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        NotifService.hooks.remove(hook);
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.KEYCODE_BACK && e.getAction() == KeyEvent.ACTION_UP) { close.run(); return true; }
        return super.dispatchKeyEvent(e);
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) downY = e.getRawY();
        else if (e.getActionMasked() == MotionEvent.ACTION_MOVE && downY - e.getRawY() > Ui.dp(70) && !sv.canScrollVertically(1)
                && sv.getScrollY() == 0) return true;
        return false;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) { downY = e.getRawY(); return true; }
        if (a == MotionEvent.ACTION_UP) close.run();
        return true;
    }
}
