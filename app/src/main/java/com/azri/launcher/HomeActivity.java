package com.azri.launcher;

import android.app.Activity;
import android.app.ActivityOptions;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Layar utama Noble Launcher: grid ikon iOS, dock kaca, widget, App Library, Spotlight, Control Center. */
public class HomeActivity extends Activity {
    private FrameLayout root, content;
    private List<App> all = new ArrayList<>();
    private int top, bottom;
    private Pager pager;
    private LinearLayout dots;
    private int pageCount, libIndex;
    private String lastSig = "";
    private View layer;
    private ControlCenter cc;
    private boolean ccOpen;
    private final Handler h = new Handler(Looper.getMainLooper());
    private BroadcastReceiver pkgRx;
    private final Runnable reloadRun = this::reload;

    // gesture
    private float x0, y0;
    private boolean gest;
    private int zone;

    @SuppressWarnings("deprecation")
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        top = Ui.statusH(this);
        bottom = Math.min(Ui.navH(this), Ui.dp(32));
        root = new FrameLayout(this);
        setContentView(root);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        content = new FrameLayout(this);
        root.addView(content, new FrameLayout.LayoutParams(-1, -1));
        root.setOnApplyWindowInsetsListener((v, ins) -> {
            int t = ins.getSystemWindowInsetTop(), bt = ins.getSystemWindowInsetBottom();
            if ((t > 0 && t != top) || bt != bottom) {
                if (t > 0) top = t;
                bottom = bt;
                if (!all.isEmpty()) buildUi();
            }
            return ins;
        });
        applyBg();

        pkgRx = new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) {
                h.removeCallbacks(reloadRun);
                h.postDelayed(reloadRun, 800);
            }
        };
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_PACKAGE_ADDED);
        f.addAction(Intent.ACTION_PACKAGE_REMOVED);
        f.addAction(Intent.ACTION_PACKAGE_REPLACED);
        f.addDataScheme("package");
        registerReceiver(pkgRx, f);

        badgeHook = new NotifService.Hook() { @Override void changed() { updateBadges(); } };
        NotifService.hooks.add(badgeHook);
        reload();

        if (!P.bool(this, "setup", false)) {
            P.setBool(this, "setup", true);
            startActivity(new Intent(this, SettingsActivity.class).putExtra("setup", true));
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (!lastSig.isEmpty() && !lastSig.equals(P.sig(this))) reload();
        CoreService.start(this);
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        closeAll();
        if (pager != null) pager.goTo(0);
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        try { unregisterReceiver(pkgRx); } catch (Exception e) { }
        if (badgeHook != null) NotifService.hooks.remove(badgeHook);
    }

    private void applyBg() {
        android.graphics.drawable.Drawable bg = Backdrop.homeBg(this);
        root.setBackground(bg);
        content.setBackgroundColor(bg == null ? 0x4D000000 : 0);
    }

    /** Wallpaper sistem yang live / diproteksi tidak bisa dibaca: tawarkan pilih foto, sekali saja. */
    private void askWallpaper() {
        if (Backdrop.wall != null || P.num(this, "wall", 0) != 0 || P.bool(this, "wallAsked", false) || isFinishing()) return;
        P.setBool(this, "wallAsked", true);
        new android.app.AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Wallpaper kamu gak bisa dibaca Noble")
                .setMessage("Wallpaper sistem kamu live wallpaper atau diproteksi, jadi Noble gak bisa bikin efek kaca (blur) dan efek kedalaman. Pilih satu foto buat dipakai Noble, hasilnya jadi mirip Hiosly.")
                .setPositiveButton("Pilih foto", (d, w) -> startActivity(new Intent(this, SettingsActivity.class).putExtra("pickwall", true)))
                .setNegativeButton("Nanti", null)
                .show();
    }

    private void reload() {
        lastSig = P.sig(this);
        Backdrop.ensureWall(this);
        final int px = Ui.dp(P.num(this, "icon", 58));
        final int shape = P.num(this, "shape", 2);
        final Context ctx = this;
        new Thread(() -> {
            final List<App> l = Apps.load(ctx, px, shape);
            runOnUiThread(() -> { all = l; buildUi(); askWallpaper(); });
        }).start();
    }

    // ---------------------------------------------------------------- UI

    private void buildUi() {
        content.removeAllViews();
        badgeViews.clear();
        applyBg();
        final int W = root.getWidth() > 0 ? root.getWidth() : Ui.sw();
        final int H = root.getHeight() > 0 ? root.getHeight() : Ui.sh();
        int cols = P.num(this, "cols", 4);
        int ip = Ui.dp(P.num(this, "icon", 58));
        boolean labels = P.bool(this, "labels", true);
        gap = Ui.dp(P.num(this, "rowgap", 0));
        int dockIp = Ui.dp(P.num(this, "dockicon", 58));
        int cellH = ip + (labels ? Ui.dp(22) : 0) + Ui.dp(24) + 2 * gap;
        int dockH = dockIp + Ui.dp(26);
        int dockBottom = bottom + Ui.dp(12);
        int searchBottom = dockBottom + dockH + Ui.dp(12);
        int dotsBottom = searchBottom + Ui.dp(34) + Ui.dp(10);
        int pagerBottom = dotsBottom + Ui.dp(8) + Ui.dp(10);
        int avail = H - top - Ui.dp(10) - pagerBottom;
        int rows = Math.max(3, avail / cellH);

        List<App> dock = dockApps();
        Set<String> hidden = hiddenSet();
        List<App> grid = new ArrayList<>();
        for (App a : all) if (!hidden.contains(a.pkg) && !dock.contains(a)) grid.add(a);

        LinearLayout strip = new LinearLayout(this);
        int idx = 0, pages = 0;
        boolean first = true;
        while (idx < grid.size() || first) {
            int r = first ? Math.max(2, rows - 2) : rows;
            int cap = r * cols;
            List<App> sub = grid.subList(idx, Math.min(grid.size(), idx + cap));
            strip.addView(page(sub, r, cols, first, ip, labels), new LinearLayout.LayoutParams(W, -1));
            idx += cap;
            first = false;
            pages++;
        }
        libIndex = pages;
        strip.addView(library(), new LinearLayout.LayoutParams(W, -1));
        pageCount = pages + 1;

        pager = new Pager(this, W);
        pager.addView(strip, new FrameLayout.LayoutParams(-2, -1));
        pager.cb = this::updateDots;
        FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(-1, -1);
        pp.topMargin = top + Ui.dp(10);
        pp.bottomMargin = pagerBottom;
        content.addView(pager, pp);

        dots = new LinearLayout(this);
        dots.setGravity(Gravity.CENTER);
        for (int i = 0; i < pageCount; i++) {
            View d = new View(this);
            d.setBackground(Ui.rect(0xFFFFFFFF, 4));
            LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(Ui.dp(7), Ui.dp(7));
            dp.leftMargin = dp.rightMargin = Ui.dp(4);
            dots.addView(d, dp);
        }
        FrameLayout.LayoutParams dpp = new FrameLayout.LayoutParams(-1, Ui.dp(8), Gravity.BOTTOM);
        dpp.bottomMargin = dotsBottom;
        content.addView(dots, dpp);
        updateDots();

        LinearLayout search = new LinearLayout(this);
        search.setGravity(Gravity.CENTER);
        search.setBackground(Ui.glass(17));
        GlyphView sg = new GlyphView(this, "search");
        sg.setClickable(false);
        search.addView(sg, new LinearLayout.LayoutParams(Ui.dp(16), Ui.dp(16)));
        TextView st = Ui.tv(this, "  Cari", 14, 0xE6FFFFFF, false);
        search.addView(st);
        search.setOnClickListener(v -> showSpot());
        FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(Ui.dp(130), Ui.dp(34), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        sp.bottomMargin = searchBottom;
        content.addView(search, sp);

        LinearLayout dk = new LinearLayout(this);
        dk.setClipChildren(false);
        dk.setGravity(Gravity.CENTER);
        dk.setBackground(Ui.glass(34));
        dk.setPadding(Ui.dp(8), 0, Ui.dp(8), 0);
        gap = 0;
        for (App a : dock) dk.addView(cell(a, dockIp, false), new LinearLayout.LayoutParams(0, -2, 1));
        FrameLayout.LayoutParams dkp = new FrameLayout.LayoutParams(-1, dockH, Gravity.BOTTOM);
        dkp.leftMargin = dkp.rightMargin = Ui.dp(12);
        dkp.bottomMargin = dockBottom;
        content.addView(dk, dkp);
        updateBadges();
    }

    private void updateDots() {
        if (dots == null || pager == null) return;
        float pos = pager.getScrollX() / (float) Math.max(1, pager.pw);
        for (int i = 0; i < dots.getChildCount(); i++) {
            float d = Math.min(1f, Math.abs(pos - i));
            dots.getChildAt(i).setAlpha(1f - 0.65f * d);
        }
    }

    private View page(List<App> sub, int rows, int cols, boolean widgets, int ip, boolean labels) {
        LinearLayout p = new LinearLayout(this);
        p.setClipChildren(false);
        p.setOrientation(LinearLayout.VERTICAL);
        if (widgets) p.addView(widgets(), new LinearLayout.LayoutParams(-1, -2));
        for (int r = 0; r < rows; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setClipChildren(false);
            boolean any = false;
            for (int c = 0; c < cols; c++) {
                int k = r * cols + c;
                if (k < sub.size()) { row.addView(cell(sub.get(k), ip, labels), new LinearLayout.LayoutParams(0, -2, 1)); any = true; }
                else row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
            }
            if (any) p.addView(row, new LinearLayout.LayoutParams(-1, -2));
        }
        return p;
    }

    private int gap;
    private final java.util.Map<String, List<TextView>> badgeViews = new java.util.HashMap<>();
    private NotifService.Hook badgeHook;
    private int libCat = -1;

    private void updateBadges() {
        java.util.Map<String, Integer> n = new java.util.HashMap<>();
        for (android.service.notification.StatusBarNotification s : NotifService.list(this)) {
            Integer o = n.get(s.getPackageName());
            n.put(s.getPackageName(), (o == null ? 0 : o) + 1);
        }
        for (java.util.Map.Entry<String, List<TextView>> e : badgeViews.entrySet()) {
            Integer c = n.get(e.getKey());
            for (TextView t : e.getValue()) {
                if (c == null || c == 0) t.setVisibility(View.GONE);
                else { t.setText(c > 99 ? "99+" : String.valueOf(c)); t.setVisibility(View.VISIBLE); }
            }
        }
    }
    private static final int[] LABEL_COLORS = {0xFFFFFFFF, 0xFF000000, 0xFFFFD60A, 0xFFAEAEB2};

    private View cell(App a, int ip, boolean label) {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setGravity(Gravity.CENTER_HORIZONTAL);
        v.setPadding(0, Ui.dp(8) + gap, 0, Ui.dp(6) + gap);
        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.FIT_XY);
        iv.setImageBitmap(a.icon);
        FrameLayout fl = new FrameLayout(this);
        fl.setClipChildren(false);
        v.setClipChildren(false);
        fl.addView(iv, new FrameLayout.LayoutParams(ip, ip));
        TextView bd = Ui.tv(this, "", 12, 0xFFFFFFFF, true);
        bd.setGravity(Gravity.CENTER);
        bd.setBackground(Ui.rect(0xFFFF3B30, 10));
        bd.setPadding(Ui.dp(5), 0, Ui.dp(5), 0);
        bd.setMinWidth(Ui.dp(20));
        bd.setVisibility(View.GONE);
        FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(-2, Ui.dp(20), Gravity.TOP | Gravity.END);
        bl.topMargin = -Ui.dp(5);
        bl.rightMargin = -Ui.dp(5);
        fl.addView(bd, bl);
        if (a.pkg != null) {
            List<TextView> bl2 = badgeViews.get(a.pkg);
            if (bl2 == null) { bl2 = new ArrayList<>(); badgeViews.put(a.pkg, bl2); }
            bl2.add(bd);
        }
        v.addView(fl, new LinearLayout.LayoutParams(ip, ip));
        if (label) {
            int lc = LABEL_COLORS[Math.min(3, P.num(this, "labelcolor", 0))];
            TextView t = Ui.tv(this, a.label, P.num(this, "labelsize", 11), lc, P.bool(this, "labelbold", false));
            t.setSingleLine(true);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            t.setGravity(Gravity.CENTER);
            if (lc != 0xFF000000) t.setShadowLayer(4, 0, 1, 0x99000000);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, -2);
            tp.topMargin = Ui.dp(5);
            tp.leftMargin = tp.rightMargin = Ui.dp(2);
            v.addView(t, tp);
        }
        final boolean press = P.bool(this, "iconpress", true);
        v.setOnTouchListener((vv, e) -> {
            if (!press) return false;
            int ac = e.getActionMasked();
            if (ac == MotionEvent.ACTION_DOWN) vv.animate().scaleX(0.9f).scaleY(0.9f).setDuration(90).start();
            else if (ac == MotionEvent.ACTION_UP || ac == MotionEvent.ACTION_CANCEL) vv.animate().scaleX(1f).scaleY(1f).setDuration(150).start();
            return false;
        });
        v.setOnClickListener(vv -> launch(a, vv));
        v.setOnLongClickListener(vv -> { vv.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS); showMenu(a); return true; });
        return v;
    }

    private View widgets() {
        LinearLayout r = new LinearLayout(this);
        r.setPadding(Ui.dp(18), Ui.dp(6), Ui.dp(18), Ui.dp(8));
        int side = (Ui.sw() - Ui.dp(36) - Ui.dp(14)) / 2;
        r.addView(widgetCol(new HomeWidgets.Batt(this), "Baterai", side), new LinearLayout.LayoutParams(side, -2));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(side, -2);
        cp.leftMargin = Ui.dp(14);
        r.addView(widgetCol(new HomeWidgets.Cal(this), "Kalender", side), cp);
        return r;
    }

    /** Widget kaca persegi dengan nama di bawahnya. */
    private View widgetCol(View w, String name, int side) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        w.setBackground(Ui.glass(26));
        col.addView(w, new LinearLayout.LayoutParams(side, side));
        TextView t = Ui.tv(this, name, 11, 0xFFFFFFFF, false);
        t.setShadowLayer(4, 0, 1, 0x99000000);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
        tp.topMargin = Ui.dp(6);
        col.addView(t, tp);
        return col;
    }

    /** Lingkaran persen baterai. */
    static class BatteryRing extends View {
        int pct = 100;
        boolean charging;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final BroadcastReceiver rx = new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) { read(i); }
        };
        BatteryRing(Context c) { super(c); }
        void read(Intent i) {
            if (i == null) return;
            int l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), s = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            if (l >= 0) pct = l * 100 / s;
            int st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL;
            invalidate();
        }
        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            read(getContext().registerReceiver(rx, new IntentFilter(Intent.ACTION_BATTERY_CHANGED)));
        }
        @Override protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            try { getContext().unregisterReceiver(rx); } catch (Exception e) { }
        }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), s = Ui.dp(8), m = s / 2;
            RectF r = new RectF(m, m, w - m, w - m);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(s);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(0x33FFFFFF);
            c.drawArc(r, 0, 360, false, p);
            p.setColor(pct <= 20 && !charging ? 0xFFFF453A : 0xFF30D158);
            c.drawArc(r, -90, 360f * pct / 100f, false, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFFFFFFF);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(Ui.dp(18));
            p.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
            c.drawText(pct + "%", w / 2, w / 2 + Ui.dp(6), p);
        }
    }

    // ---------------------------------------------------------------- Perpustakaan App

    private View library() {
        LinearLayout p = new LinearLayout(this);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setPadding(Ui.dp(20), Ui.dp(8), Ui.dp(20), 0);
        p.addView(Ui.tv(this, "Pustaka App", 28, 0xFFFFFFFF, true));
        EditText et = new EditText(this);
        et.setHint("Cari app");
        et.setHintTextColor(0x99FFFFFF);
        et.setTextColor(0xFFFFFFFF);
        et.setSingleLine(true);
        et.setTextSize(15);
        et.setBackground(Ui.glass(14));
        et.setPadding(Ui.dp(14), Ui.dp(10), Ui.dp(14), Ui.dp(10));
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(-1, -2);
        ep.topMargin = Ui.dp(12);
        ep.bottomMargin = Ui.dp(10);
        p.addView(et, ep);
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        sv.addView(list, new FrameLayout.LayoutParams(-1, -2));
        p.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        fillLibrary(list, "");
        et.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(Editable s) { fillLibrary(list, s.toString()); }
        });
        return p;
    }

    private void fillLibrary(final LinearLayout list, String q) {
        list.removeAllViews();
        String ql = q.trim().toLowerCase();
        if (ql.isEmpty() && libCat < 0) { libGrid(list); return; }
        if (ql.isEmpty()) {
            TextView back = Ui.tv(this, "‹ Pustaka App  ·  " + Apps.CATS[libCat], 16, 0xFF0A84FF, false);
            back.setPadding(Ui.dp(4), Ui.dp(6), 0, Ui.dp(10));
            back.setOnClickListener(v -> { libCat = -1; fillLibrary(list, ""); });
            list.addView(back);
            for (App a : all) if (a.cat == libCat && a.builtin == 0) list.addView(appRow(a, null));
            return;
        }
        String lastLetter = "";
        for (App a : all) {
            if (!a.label.toLowerCase().contains(ql)) continue;
            list.addView(appRow(a, null));
        }
    }

    /** Pustaka App ala iPhone: kartu kategori berisi 4 ikon mini. */
    private void libGrid(final LinearLayout list) {
        int gapPx = Ui.dp(12);
        int cardW = (Ui.sw() - Ui.dp(40) - gapPx) / 2;
        LinearLayout row = null;
        int shown = 0;
        for (int ci = 0; ci < Apps.CATS.length; ci++) {
            final int cat = ci;
            List<App> in = new ArrayList<>();
            for (App a : all) if (a.cat == cat && a.builtin == 0) in.add(a);
            if (in.isEmpty()) continue;
            if (shown % 2 == 0) {
                row = new LinearLayout(this);
                LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
                rp.bottomMargin = gapPx;
                list.addView(row, rp);
            }
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(Ui.card(26));
            card.setPadding(Ui.dp(12), Ui.dp(12), Ui.dp(12), Ui.dp(10));
            int mini = (cardW - Ui.dp(24) - Ui.dp(10)) / 2;
            for (int r = 0; r < 2; r++) {
                LinearLayout rr = new LinearLayout(this);
                for (int k = 0; k < 2; k++) {
                    int n = r * 2 + k;
                    ImageView iv = new ImageView(this);
                    iv.setScaleType(ImageView.ScaleType.FIT_XY);
                    if (n < in.size()) iv.setImageBitmap(in.get(n).icon);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(mini, mini);
                    lp.rightMargin = k == 0 ? Ui.dp(10) : 0;
                    lp.bottomMargin = r == 0 ? Ui.dp(10) : 0;
                    rr.addView(iv, lp);
                }
                card.addView(rr);
            }
            TextView t = Ui.tv(this, Apps.CATS[ci] + (in.size() > 4 ? "  ·  " + in.size() : ""), 13, 0xFFFFFFFF, true);
            t.setPadding(Ui.dp(2), Ui.dp(8), 0, 0);
            card.addView(t);
            card.setOnClickListener(v -> { libCat = cat; fillLibrary(list, ""); });
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(cardW, -2);
            if (shown % 2 == 0) cp.rightMargin = gapPx;
            row.addView(card, cp);
            shown++;
        }
    }

    private View appRow(App a, Runnable after) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(Ui.dp(10), Ui.dp(8), Ui.dp(10), Ui.dp(8));
        r.setBackground(Ui.card(16));
        ImageView iv = new ImageView(this);
        iv.setImageBitmap(a.icon);
        r.addView(iv, new LinearLayout.LayoutParams(Ui.dp(42), Ui.dp(42)));
        TextView t = Ui.tv(this, a.label, 16, 0xFFFFFFFF, false);
        t.setPadding(Ui.dp(14), 0, 0, 0);
        r.addView(t);
        r.setOnClickListener(v -> { if (after != null) after.run(); launch(a, v); });
        r.setOnLongClickListener(v -> { showMenu(a); return true; });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(6);
        r.setLayoutParams(lp);
        return r;
    }

    // ---------------------------------------------------------------- Aksi

    private void launch(App a, View v) {
        closeAll();
        if (a.builtin == 1) { startActivity(new Intent(this, SettingsActivity.class)); return; }
        if (a.builtin == 2) { startActivity(new Intent(this, AboutActivity.class)); return; }
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(a.cn)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        try {
            Bundle o = v != null ? ActivityOptions.makeScaleUpAnimation(v, 0, 0, v.getWidth(), v.getHeight()).toBundle() : null;
            startActivity(i, o);
        } catch (Exception e) {
            Toast.makeText(this, "Tidak bisa membuka " + a.label, Toast.LENGTH_SHORT).show();
        }
    }

    private Set<String> hiddenSet() {
        Set<String> s = new HashSet<>();
        String v = P.str(this, "hidden", "");
        if (!v.isEmpty()) for (String x : v.split(",")) s.add(x);
        return s;
    }

    private void saveHidden(Set<String> s) { P.setStr(this, "hidden", String.join(",", s)); }

    private String resolvePkg(Intent i) {
        ResolveInfo r = getPackageManager().resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY);
        if (r == null) return null;
        String p = r.activityInfo.packageName;
        return p.equals("android") ? null : p;
    }

    private App find(String pkg) {
        for (App a : all) if (a.pkg.equals(pkg)) return a;
        return null;
    }

    private List<App> dockApps() {
        String csv = P.str(this, "dock", "");
        List<App> out = new ArrayList<>();
        if (csv.isEmpty()) {
            String[] pk = {
                resolvePkg(new Intent(Intent.ACTION_DIAL)),
                resolvePkg(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING)),
                resolvePkg(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))),
                resolvePkg(new Intent(MediaStore.ACTION_IMAGE_CAPTURE))
            };
            List<String> names = new ArrayList<>();
            for (String p : pk) {
                App a = p == null ? null : find(p);
                if (a != null && !out.contains(a)) { out.add(a); names.add(a.pkg); }
            }
            if (!names.isEmpty()) { P.setStr(this, "dock", String.join(",", names)); lastSig = P.sig(this); }
            return out;
        }
        for (String p : csv.split(",")) { App a = find(p); if (a != null) out.add(a); }
        return out;
    }

    private void toggleDock(App a) {
        List<String> names = new ArrayList<>();
        for (App d : dockApps()) names.add(d.pkg);
        if (names.contains(a.pkg)) names.remove(a.pkg);
        else { if (names.size() >= 5) names.remove(0); names.add(a.pkg); }
        P.setStr(this, "dock", names.isEmpty() ? "" : String.join(",", names));
        lastSig = "";
        buildUi();
        lastSig = P.sig(this);
    }

    // ---------------------------------------------------------------- Lapisan (menu, spotlight, notifikasi)

    private void showLayer(View v) {
        closeLayer();
        layer = v;
        root.addView(v, new FrameLayout.LayoutParams(-1, -1));
        v.setAlpha(0);
        v.animate().alpha(1).setDuration(180).start();
    }

    private void closeLayer() {
        if (layer != null) {
            hideKb();
            root.removeView(layer);
            layer = null;
        }
    }

    private void closeAll() {
        closeLayer();
        if (ccOpen) closeCC();
    }

    private void hideKb() {
        InputMethodManager im = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        im.hideSoftInputFromWindow(root.getWindowToken(), 0);
    }

    private TextView menuItem(String t, int color, Runnable r) {
        TextView v = Ui.tv(this, t, 16, color, false);
        v.setPadding(Ui.dp(18), 0, Ui.dp(18), 0);
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setMinHeight(Ui.dp(50));
        v.setOnClickListener(x -> { closeLayer(); r.run(); });
        return v;
    }

    private void showMenu(App a) {
        FrameLayout l = new FrameLayout(this);
        l.setBackgroundColor(0x80000000);
        l.setOnClickListener(v -> closeLayer());
        LinearLayout m = new LinearLayout(this);
        m.setOrientation(LinearLayout.VERTICAL);
        m.setBackground(Ui.rect(0xF21C1C1E, 22));
        m.setClickable(true);

        LinearLayout hd = new LinearLayout(this);
        hd.setGravity(Gravity.CENTER_VERTICAL);
        hd.setPadding(Ui.dp(16), Ui.dp(14), Ui.dp(16), Ui.dp(10));
        ImageView iv = new ImageView(this);
        iv.setImageBitmap(a.icon);
        hd.addView(iv, new LinearLayout.LayoutParams(Ui.dp(44), Ui.dp(44)));
        TextView nm = Ui.tv(this, a.label, 17, 0xFFFFFFFF, true);
        nm.setPadding(Ui.dp(12), 0, 0, 0);
        hd.addView(nm);
        m.addView(hd);
        m.addView(menuItem("Buka", 0xFFFFFFFF, () -> launch(a, null)));
        if (a.builtin == 0) {
            boolean inDock = false;
            for (App d : dockApps()) if (d == a) inDock = true;
            m.addView(menuItem(inDock ? "Lepas dari Dock" : "Taruh di Dock", 0xFFFFFFFF, () -> toggleDock(a)));
            Set<String> hs = hiddenSet();
            final boolean isHidden = hs.contains(a.pkg);
            m.addView(menuItem(isHidden ? "Tampilkan di Layar Utama" : "Sembunyikan dari Layar Utama", 0xFFFFFFFF, () -> {
                Set<String> s = hiddenSet();
                if (isHidden) s.remove(a.pkg); else s.add(a.pkg);
                saveHidden(s);
                buildUi();
                lastSig = P.sig(this);
            }));
            m.addView(menuItem("Info App", 0xFFFFFFFF, () -> {
                try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.pkg))); } catch (Exception e) { }
            }));
            m.addView(menuItem("Hapus App", 0xFFFF453A, () -> {
                try { startActivity(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + a.pkg))); } catch (Exception e) { }
            }));
        }
        FrameLayout.LayoutParams mp = new FrameLayout.LayoutParams(Ui.dp(270), -2, Gravity.CENTER);
        l.addView(m, mp);
        m.setScaleX(0.9f);
        m.setScaleY(0.9f);
        m.animate().scaleX(1).scaleY(1).setDuration(200).start();
        showLayer(l);
    }

    private void showSpot() {
        FrameLayout l = new FrameLayout(this);
        l.setBackgroundColor(0xA6000000);
        l.setOnClickListener(v -> closeLayer());
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Ui.dp(16), top + Ui.dp(16), Ui.dp(16), 0);
        final EditText et = new EditText(this);
        et.setHint("Cari app atau web");
        et.setHintTextColor(0x99FFFFFF);
        et.setTextColor(0xFFFFFFFF);
        et.setSingleLine(true);
        et.setTextSize(17);
        et.setBackground(Ui.glass(16));
        et.setPadding(Ui.dp(16), Ui.dp(13), Ui.dp(16), Ui.dp(13));
        col.addView(et, new LinearLayout.LayoutParams(-1, -2));
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        final LinearLayout res = new LinearLayout(this);
        res.setOrientation(LinearLayout.VERTICAL);
        res.setPadding(0, Ui.dp(12), 0, Ui.dp(20));
        sv.addView(res, new FrameLayout.LayoutParams(-1, -2));
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        l.addView(col, new FrameLayout.LayoutParams(-1, -1));
        et.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(Editable s) { fillSpot(res, s.toString().trim()); }
        });
        showLayer(l);
        et.requestFocus();
        h.postDelayed(() -> {
            InputMethodManager im = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            im.showSoftInput(et, 0);
        }, 200);
    }

    private void fillSpot(LinearLayout res, String q) {
        res.removeAllViews();
        if (q.isEmpty()) return;
        String ql = q.toLowerCase();
        int n = 0;
        for (App a : all) {
            if (a.label.toLowerCase().contains(ql)) {
                res.addView(appRow(a, null));
                if (++n >= 8) break;
            }
        }
        TextView web = Ui.tv(this, "Cari \"" + q + "\" di web  ›", 15, 0xFF64D2FF, true);
        web.setPadding(Ui.dp(14), Ui.dp(14), Ui.dp(14), Ui.dp(14));
        web.setBackground(Ui.card(16));
        web.setOnClickListener(v -> {
            closeLayer();
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(q)))); } catch (Exception e) { }
        });
        res.addView(web);
    }

    private void showNotifs() {
        if (CoreService.inst != null && Settings.canDrawOverlays(this)) { CoreService.openNotifs(); return; }
        FrameLayout l = new FrameLayout(this);
        l.setBackgroundColor(0xB3000000);
        l.setOnClickListener(v -> closeLayer());
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Ui.dp(16), top + Ui.dp(18), Ui.dp(16), Ui.dp(30));
        LinearLayout hd = new LinearLayout(this);
        hd.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = Ui.tv(this, "Notifikasi", 30, 0xFFFFFFFF, true);
        hd.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        TextView clr = Ui.tv(this, "Hapus semua", 14, 0xFF30D158, true);
        clr.setOnClickListener(v -> {
            if (NotifService.inst != null) NotifService.inst.cancelAllNotifications();
            closeLayer();
        });
        hd.addView(clr);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.bottomMargin = Ui.dp(14);
        col.addView(hd, hp);
        col.addView(NotifUi.cards(this, this::closeLayer));
        sv.addView(col, new FrameLayout.LayoutParams(-1, -2));
        l.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        showLayer(l);
    }

    @SuppressWarnings("deprecation")
    private void showCC() {
        if (CoreService.inst != null && Settings.canDrawOverlays(this)) { CoreService.openCC(); return; }
        if (ccOpen) return;
        closeLayer();
        cc = new ControlCenter(this, this::closeCC);
        root.addView(cc, new FrameLayout.LayoutParams(-1, -1));
        ccOpen = true;
        if (Build.VERSION.SDK_INT >= 31) content.setRenderEffect(RenderEffect.createBlurEffect(30, 30, Shader.TileMode.CLAMP));
    }

    private void closeCC() {
        if (!ccOpen) return;
        ccOpen = false;
        final ControlCenter x = cc;
        cc = null;
        if (Build.VERSION.SDK_INT >= 31) content.setRenderEffect(null);
        x.animate().alpha(0).setDuration(160).withEndAction(() -> root.removeView(x)).start();
    }

    @Override public void onBackPressed() {
        if (ccOpen || layer != null) { closeAll(); return; }
        if (pager != null && pager.page() != 0) pager.goTo(0);
    }

    // ---------------------------------------------------------------- Gestur

    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        if (ccOpen || layer != null) return super.dispatchTouchEvent(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                x0 = e.getRawX();
                y0 = e.getRawY();
                gest = false;
                zone = y0 < top + Ui.dp(40) ? (x0 > Ui.sw() / 2f ? 1 : 2) : 3;
                break;
            case MotionEvent.ACTION_MOVE: {
                if (!gest) {
                    float dy = e.getRawY() - y0, dx = e.getRawX() - x0;
                    if (dy > Ui.dp(60) && Math.abs(dx) < dy * 0.6f) {
                        if (zone == 3 && pager != null && pager.page() == libIndex) break;
                        gest = true;
                        MotionEvent cancel = MotionEvent.obtain(e);
                        cancel.setAction(MotionEvent.ACTION_CANCEL);
                        super.dispatchTouchEvent(cancel);
                        cancel.recycle();
                        if (zone == 1) showCC(); else if (zone == 2) showNotifs(); else showSpot();
                        return true;
                    }
                }
                if (gest) return true;
                break;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (gest) { gest = false; return true; }
                break;
            default: break;
        }
        return super.dispatchTouchEvent(e);
    }

    /** Scroll horizontal yang selalu berhenti pas di halaman (snap). */
    static class Pager extends HorizontalScrollView {
        final int pw;
        int startX;
        Runnable cb;

        Pager(Context c, int pw) {
            super(c);
            this.pw = pw;
            setHorizontalScrollBarEnabled(false);
            setOverScrollMode(OVER_SCROLL_NEVER);
        }

        int page() { return Math.round(getScrollX() / (float) pw); }
        void goTo(int p) { smoothScrollTo(p * pw, 0); }

        @Override public void fling(int v) { }

        @Override protected void onScrollChanged(int l, int t, int ol, int ot) {
            super.onScrollChanged(l, t, ol, ot);
            if (cb != null) cb.run();
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) startX = getScrollX();
            boolean r = super.onTouchEvent(e);
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                int cur = getScrollX();
                int p0 = Math.round(startX / (float) pw);
                int target = Math.round(cur / (float) pw);
                if (cur - startX > pw * 0.14f) target = p0 + 1;
                else if (startX - cur > pw * 0.14f) target = p0 - 1;
                int max = Math.max(0, (getChildAt(0).getWidth() / pw) - 1);
                target = Math.max(0, Math.min(max, target));
                smoothScrollTo(target * pw, 0);
            }
            return r;
        }
    }
}
