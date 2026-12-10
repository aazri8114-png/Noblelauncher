package com.azri.launcher;

import android.app.Notification;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.provider.Settings;
import android.service.notification.StatusBarNotification;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;

/** Daftar kartu notifikasi bergaya iOS (layar kunci dan pusat notifikasi). */
class NotifUi {
    static LinearLayout cards(Context c, Runnable afterClick) { return cards(c, afterClick, 25, false); }

    /** light = kartu kaca terang ala layar kunci iOS; max = jumlah kartu, sisanya diringkas. */
    static LinearLayout cards(Context c, Runnable afterClick, int max, boolean light) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        List<StatusBarNotification> l = NotifService.list(c);
        if (!NotifService.enabled(c)) {
            TextView b = Ui.tv(c, "Aktifkan akses notifikasi supaya notifikasi tampil di sini  ›", 14, 0xFFFFFFFF, true);
            b.setPadding(Ui.dp(16), Ui.dp(14), Ui.dp(16), Ui.dp(14));
            b.setBackground(bg(light));
            b.setOnClickListener(v -> {
                try {
                    c.startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                } catch (Exception e) { }
                if (afterClick != null) afterClick.run();
            });
            box.addView(b);
            return box;
        }
        if (l.isEmpty()) {
            if (light) return box;
            TextView e = Ui.tv(c, "Tidak ada notifikasi", 15, 0x99FFFFFF, false);
            e.setGravity(Gravity.CENTER);
            e.setPadding(0, Ui.dp(24), 0, Ui.dp(24));
            box.addView(e);
            return box;
        }
        PackageManager pm = c.getPackageManager();
        int n = 0;
        for (StatusBarNotification s : l) {
            if (n >= max) break;
            n++;
            Notification no = s.getNotification();
            CharSequence t = no.extras.getCharSequence(Notification.EXTRA_TITLE);
            CharSequence x = no.extras.getCharSequence(Notification.EXTRA_TEXT);
            String app = s.getPackageName();
            Drawable ic = null;
            try { app = String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(s.getPackageName(), 0))); ic = pm.getApplicationIcon(s.getPackageName()); }
            catch (Exception e) { }

            LinearLayout card = new LinearLayout(c);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(Ui.dp(12), Ui.dp(11), Ui.dp(14), Ui.dp(11));
            card.setBackground(bg(light));
            if (ic != null) {
                ImageView iv = new ImageView(c);
                iv.setImageBitmap(Apps.ios(ic, Ui.dp(38), 0));
                card.addView(iv, new LinearLayout.LayoutParams(Ui.dp(38), Ui.dp(38)));
            }
            LinearLayout tx = new LinearLayout(c);
            tx.setOrientation(LinearLayout.VERTICAL);
            tx.setPadding(Ui.dp(11), 0, 0, 0);
            TextView tt = Ui.tv(c, t == null ? app : t.toString(), 15, 0xFFFFFFFF, true);
            tt.setSingleLine(true);
            tt.setEllipsize(android.text.TextUtils.TruncateAt.END);
            TextView xx = Ui.tv(c, x == null ? "" : x.toString(), 14, 0xE6FFFFFF, false);
            xx.setMaxLines(2);
            xx.setEllipsize(android.text.TextUtils.TruncateAt.END);
            tx.addView(tt);
            if (x != null) tx.addView(xx);
            card.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
            TextView ap = Ui.tv(c, app, 11, 0xB3FFFFFF, false);
            ap.setSingleLine(true);
            ap.setMaxWidth(Ui.dp(70));
            ap.setEllipsize(android.text.TextUtils.TruncateAt.END);
            card.addView(ap);

            final StatusBarNotification fs = s;
            card.setOnClickListener((View v) -> {
                try {
                    if (fs.getNotification().contentIntent != null) fs.getNotification().contentIntent.send();
                } catch (Exception e) { }
                if (afterClick != null) afterClick.run();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = Ui.dp(7);
            box.addView(card, lp);
        }
        if (l.size() > n) {
            TextView more = Ui.tv(c, "+" + (l.size() - n) + " notifikasi lainnya", 13, 0xCCFFFFFF, true);
            more.setGravity(Gravity.CENTER);
            more.setPadding(0, Ui.dp(4), 0, Ui.dp(4));
            box.addView(more);
        }
        return box;
    }

    private static Drawable bg(boolean light) {
        Drawable g = light ? new LiquidDrawable(22, 0x40404048, 0xB0303036) : Ui.card(22);
        return g;
    }
}
