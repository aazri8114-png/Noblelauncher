package com.azri.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.app.role.RoleManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/** Setelan Noble Launcher dengan gaya iOS Settings (daftar berkelompok + ikon warna). */
public class SettingsActivity extends Activity {
    private LinearLayout col;
    private ScrollView sv;

    private static final int BLUE = 0xFF0A84FF, GREEN = 0xFF30D158, RED = 0xFFFF453A, ORANGE = 0xFFFF9F0A,
            PURPLE = 0xFFBF5AF2, INDIGO = 0xFF5E5CE6, GRAY = 0xFF8E8E93, TEAL = 0xFF40C8E0, PINK = 0xFFFF375F;

    @SuppressWarnings("deprecation")
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0xFF000000));
        sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Ui.dp(16), Ui.statusH(this) + Ui.dp(8), Ui.dp(16), Ui.dp(40));
        sv.addView(col);
        setContentView(sv);
        if (getIntent().getBooleanExtra("pickwall", false)) {
            try { startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), 9); } catch (Exception e) { }
        }
    }

    @Override protected void onResume() {
        super.onResume();
        final int y = sv.getScrollY();
        build();
        sv.post(() -> sv.scrollTo(0, y));
        CoreService.start(this);
    }

    // ---------------------------------------------------------------- util UI

    private LinearLayout group() {
        LinearLayout g = new LinearLayout(this);
        g.setOrientation(LinearLayout.VERTICAL);
        g.setBackground(Ui.group(12));
        col.addView(g, new LinearLayout.LayoutParams(-1, -2));
        return g;
    }

    private void header(String t) {
        TextView v = Ui.tv(this, t.toUpperCase(), 12, 0xFF8E8E93, false);
        v.setPadding(Ui.dp(16), Ui.dp(24), 0, Ui.dp(7));
        col.addView(v);
    }

    private void note(String t) {
        TextView v = Ui.tv(this, t, 12, 0xFF8E8E93, false);
        v.setPadding(Ui.dp(16), Ui.dp(7), Ui.dp(16), 0);
        col.addView(v);
    }

    private void divider(LinearLayout g, boolean icon) {
        View d = new View(this);
        d.setBackgroundColor(0xFF38383A);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, 1);
        p.leftMargin = Ui.dp(icon ? 58 : 16);
        g.addView(d, p);
    }

    private View iconBox(String glyph, int color) {
        GlyphView v = new GlyphView(this, glyph);
        v.setClickable(false);
        v.bgMode = 2;
        v.rad = 7;
        v.on = true;
        v.onColor = color;
        v.scale = 0.58f;
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(Ui.dp(30), Ui.dp(30));
        p.rightMargin = Ui.dp(13);
        v.setLayoutParams(p);
        return v;
    }

    private LinearLayout line(LinearLayout g, String glyph, int color, int padV) {
        if (g.getChildCount() > 0) divider(g, glyph != null);
        LinearLayout l = new LinearLayout(this);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(Ui.dp(16), Ui.dp(padV), Ui.dp(14), Ui.dp(padV));
        if (glyph != null) l.addView(iconBox(glyph, color));
        g.addView(l, new LinearLayout.LayoutParams(-1, -2));
        return l;
    }

    private void row(LinearLayout g, String glyph, int color, String title, String value, int valueColor, Runnable r) {
        LinearLayout l = line(g, glyph, color, 11);
        l.addView(Ui.tv(this, title, 17, 0xFFFFFFFF, false), new LinearLayout.LayoutParams(0, -2, 1));
        if (value != null) l.addView(Ui.tv(this, value, 17, valueColor, false));
        if (r != null) {
            l.addView(Ui.tv(this, "  ›", 22, 0xFF636366, false));
            l.setOnClickListener(v -> r.run());
        }
    }

    private void toggle(LinearLayout g, String glyph, int color, String title, String key, boolean def) {
        LinearLayout l = line(g, glyph, color, 7);
        l.addView(Ui.tv(this, title, 17, 0xFFFFFFFF, false), new LinearLayout.LayoutParams(0, -2, 1));
        IosSwitch s = new IosSwitch(this);
        s.setChecked(P.bool(this, key, def));
        s.onChange(on -> {
            P.setBool(this, key, on);
            CoreService.start(this);
            preview();
        });
        l.addView(s);
    }

    private void seek(LinearLayout g, String glyph, int color, String title, String key, int min, int max, int def, String unit) {
        if (g.getChildCount() > 0) divider(g, true);
        LinearLayout outer = new LinearLayout(this);
        outer.setGravity(Gravity.CENTER_VERTICAL);
        outer.setPadding(Ui.dp(16), Ui.dp(10), Ui.dp(16), Ui.dp(8));
        outer.addView(iconBox(glyph, color));
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        final TextView t = Ui.tv(this, title + "  " + P.num(this, key, def) + unit, 17, 0xFFFFFFFF, false);
        l.addView(t);
        SeekBar s = new SeekBar(this);
        s.setMax(max - min);
        s.setProgress(P.num(this, key, def) - min);
        s.setProgressTintList(ColorStateList.valueOf(BLUE));
        s.setThumbTintList(ColorStateList.valueOf(0xFFFFFFFF));
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar sb, int p, boolean u) { t.setText(title + "  " + (p + min) + unit); }
            public void onStartTrackingTouch(SeekBar sb) { }
            public void onStopTrackingTouch(SeekBar sb) {
                P.setNum(SettingsActivity.this, key, sb.getProgress() + min);
                CoreService.start(SettingsActivity.this);
                preview();
            }
        });
        l.addView(s);
        outer.addView(l, new LinearLayout.LayoutParams(0, -2, 1));
        g.addView(outer, new LinearLayout.LayoutParams(-1, -2));
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 9 && res == RESULT_OK && data != null && data.getData() != null) {
            try {
                java.io.InputStream in = getContentResolver().openInputStream(data.getData());
                android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
                o.inSampleSize = 2;
                android.graphics.Bitmap src = android.graphics.BitmapFactory.decodeStream(in, null, o);
                in.close();
                int W = Ui.sw(), H = Ui.sh();
                float sc = Math.max(W / (float) src.getWidth(), H / (float) src.getHeight());
                android.graphics.Bitmap out = android.graphics.Bitmap.createBitmap(W, H, android.graphics.Bitmap.Config.ARGB_8888);
                android.graphics.Canvas cv = new android.graphics.Canvas(out);
                float w = src.getWidth() * sc, h = src.getHeight() * sc;
                cv.drawBitmap(src, null, new android.graphics.RectF((W - w) / 2, (H - h) / 2, (W + w) / 2, (H + h) / 2),
                        new android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG));
                java.io.FileOutputStream fo = new java.io.FileOutputStream(new java.io.File(getFilesDir(), "wall.jpg"));
                out.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, fo);
                fo.close();
                P.setNum(this, "wall", -1);
                build();
            } catch (Throwable t) {
                android.widget.Toast.makeText(this, "Gagal memuat foto", android.widget.Toast.LENGTH_SHORT).show();
            }
        }
        if ((req == 10 || req == 11) && res == RESULT_OK && data != null && data.getData() != null) {
            try {
                savePhoto(data.getData(), req == 11);
                if (req == 11) P.setNum(this, "depthMode", 2);
                build();
                regen();
            } catch (Throwable t) {
                android.widget.Toast.makeText(this, "Gagal memuat foto", android.widget.Toast.LENGTH_SHORT).show();
            }
        }
    }

    /** Buat ulang mask kedalaman sekarang, kasih tahu hasilnya. */
    private void regen() {
        android.widget.Toast.makeText(this, "Memproses efek kedalaman...", android.widget.Toast.LENGTH_SHORT).show();
        Depth.generate(this, ok -> {
            if (isFinishing() || isDestroyed()) return;
            android.widget.Toast.makeText(this, ok ? "Objek ketemu, efek kedalaman siap"
                    : "Efek belum jalan, baca keterangan Status di bawah.", android.widget.Toast.LENGTH_LONG).show();
            build();
        });
    }

    /** Simpan foto pilihan: png = potongan transparan apa adanya, selain itu wallpaper dipotong pas layar (JPEG). */
    private void savePhoto(Uri uri, boolean png) throws Exception {
        int W = Ui.sw(), H = Ui.sh();
        android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        java.io.InputStream in = getContentResolver().openInputStream(uri);
        android.graphics.BitmapFactory.decodeStream(in, null, o);
        in.close();
        int sample = 1;
        while (o.outWidth / (sample * 2) >= W && o.outHeight / (sample * 2) >= H) sample *= 2;
        o = new android.graphics.BitmapFactory.Options();
        o.inSampleSize = sample;
        in = getContentResolver().openInputStream(uri);
        android.graphics.Bitmap src = android.graphics.BitmapFactory.decodeStream(in, null, o);
        in.close();
        if (src == null) throw new Exception("decode");
        java.io.FileOutputStream fo;
        if (png) {
            fo = new java.io.FileOutputStream(Depth.cutFile(this));
            src.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, fo);
        } else {
            fo = new java.io.FileOutputStream(Depth.lockWallFile(this));
            Depth.cover(src, W, H).compress(android.graphics.Bitmap.CompressFormat.JPEG, 94, fo);
        }
        fo.close();
    }

    private LinearLayout previewBox;

    /** Pratinjau bentuk ikon langsung dari setelan. */
    private void preview() {
        if (previewBox == null) return;
        Apps.cfg(this);
        previewBox.removeAllViews();
        int sz = Ui.dp(P.num(this, "icon", 58));
        int shape = P.num(this, "shape", 2);
        String[] ks = {"phone", "messages", "camera", "music", "safari"};
        for (String k : ks) {
            android.widget.ImageView iv = new android.widget.ImageView(this);
            iv.setScaleType(android.widget.ImageView.ScaleType.FIT_XY);
            iv.setImageBitmap(Apps.finish(IosArt.draw(k, sz), sz, shape));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, sz, 1);
            lp.leftMargin = lp.rightMargin = Ui.dp(4);
            previewBox.addView(iv, lp);
        }
    }

    private void choose(String title, String[] items, String key) {
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(title)
                .setItems(items, (d, which) -> { P.setNum(this, key, which); build(); CoreService.start(this); })
                .show();
    }

    // ---------------------------------------------------------------- izin

    private boolean isDefaultHome() {
        ResolveInfo r = getPackageManager().resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY);
        return r != null && getPackageName().equals(r.activityInfo.packageName);
    }

    private void requestHome() {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                RoleManager rm = (RoleManager) getSystemService(Context.ROLE_SERVICE);
                if (rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                    startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_HOME), 7);
                    return;
                }
            }
            startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
        } catch (Exception e) {
            try { startActivity(new Intent(Settings.ACTION_SETTINGS)); } catch (Exception e2) { }
        }
    }

    private void perm(LinearLayout g, String glyph, int color, String title, boolean ok, Runnable r) {
        row(g, glyph, color, title, ok ? "Aktif" : "Aktifkan", ok ? GREEN : ORANGE, ok ? null : r);
    }

    private void go(String action, boolean pkg) {
        try {
            Intent i = new Intent(action);
            if (pkg) i.setData(Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (Exception e) { }
    }

    // ---------------------------------------------------------------- halaman

    private void build() {
        col.removeAllViews();
        TextView back = Ui.tv(this, "‹ Kembali", 17, BLUE, false);
        back.setPadding(Ui.dp(4), Ui.dp(4), 0, Ui.dp(4));
        back.setOnClickListener(v -> finish());
        col.addView(back);
        TextView title = Ui.tv(this, "Setelan", 34, 0xFFFFFFFF, true);
        title.setPadding(Ui.dp(4), Ui.dp(6), 0, Ui.dp(14));
        col.addView(title);

        // Kartu profil ala Apple ID
        LinearLayout prof = new LinearLayout(this);
        prof.setGravity(Gravity.CENTER_VERTICAL);
        prof.setPadding(Ui.dp(14), Ui.dp(14), Ui.dp(14), Ui.dp(14));
        prof.setBackground(Ui.group(12));
        ImageView logo = new ImageView(this);
        logo.setImageBitmap(AboutActivity.logo(Ui.dp(60)));
        prof.addView(logo, new LinearLayout.LayoutParams(Ui.dp(60), Ui.dp(60)));
        LinearLayout pt = new LinearLayout(this);
        pt.setOrientation(LinearLayout.VERTICAL);
        pt.setPadding(Ui.dp(14), 0, 0, 0);
        pt.addView(Ui.tv(this, "Noble Launcher", 20, 0xFFFFFFFF, true));
        pt.addView(Ui.tv(this, "Versi 2.2.2 · azribanyakyapping", 13, 0xFF8E8E93, false));
        prof.addView(pt, new LinearLayout.LayoutParams(0, -2, 1));
        prof.addView(Ui.tv(this, "›", 22, 0xFF636366, false));
        prof.setOnClickListener(v -> startActivity(new Intent(this, AboutActivity.class)));
        col.addView(prof, new LinearLayout.LayoutParams(-1, -2));

        header("Izin dan akses");
        LinearLayout g = group();
        perm(g, "home", BLUE, "Jadikan Launcher utama", isDefaultHome(), this::requestHome);
        perm(g, "layers", PURPLE, "Tampil di atas aplikasi lain", Settings.canDrawOverlays(this), () -> go(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, true));
        perm(g, "bell", RED, "Akses notifikasi", NotifService.enabled(this), () -> go(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS, false));
        perm(g, "sun", ORANGE, "Ubah setelan sistem (kecerahan)", Settings.System.canWrite(this), () -> go(Settings.ACTION_MANAGE_WRITE_SETTINGS, true));
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        perm(g, "moon", INDIGO, "Akses Jangan Ganggu", nm.isNotificationPolicyAccessGranted(), () -> go(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS, false));
        if (Build.VERSION.SDK_INT >= 33) {
            perm(g, "bell", PINK, "Izin notifikasi Noble", checkSelfPermission("android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED,
                    () -> requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1));
        }
        note("Launcher utama membuat tombol Home membuka Noble. \"Tampil di atas aplikasi lain\" dibutuhkan Dynamic Island, Control Center, dan Layar Kunci. Akses notifikasi untuk notifikasi dan musik.");

        header("Panel atas");
        g = group();
        toggle(g, "down", BLUE, "Ganti panel status bar iOS", "strip", true);
        perm(g, "layers", INDIGO, "Aksesibilitas (cadangan panel iOS)", ShadeService.enabled(this), () -> go(Settings.ACTION_ACCESSIBILITY_SETTINGS, false));
        note("Geser turun dari sisi kanan atas layar membuka Control Center Noble, dari sisi kiri membuka Notifikasi. Kalau panel bawaan HP masih muncul (biasanya di Samsung/Vivo/Oppo), aktifkan Aksesibilitas: Noble menutup panel bawaan dan langsung membuka Control Center. Panel bawaan mungkin terlihat sekejap. Di layar Aksesibilitas pilih \"Noble Launcher (panel iOS)\".");

        toggle(g, "info", GRAY, "Mode diagnostik (tampilkan nama jendela)", "diag", false);

        header("Bentuk & ukuran ikon");
        g = group();
        previewBox = new LinearLayout(this);
        previewBox.setGravity(Gravity.CENTER);
        previewBox.setPadding(Ui.dp(8), Ui.dp(14), Ui.dp(8), Ui.dp(14));
        g.addView(previewBox, new LinearLayout.LayoutParams(-1, -2));
        preview();
        row(g, "grid", INDIGO, "Bentuk ikon", Apps.SHAPES[Math.min(6, P.num(this, "shape", 2))], GRAY,
                () -> choose("Bentuk ikon", Apps.SHAPES, "shape"));
        seek(g, "grid", PINK, "Kebulatan sudut (bentuk Membulat)", "iconrad", 0, 50, 27, "%");
        seek(g, "grid", ORANGE, "Ukuran ikon", "icon", 40, 76, 58, " dp");
        seek(g, "grid", GREEN, "Zoom isi ikon", "iconzoom", 100, 140, 100, "%");
        row(g, "image", TEAL, "Warna ikon", Apps.TINTS[Math.min(4, P.num(this, "icontint", 0))], GRAY, () -> choose("Warna ikon", Apps.TINTS, "icontint"));
        toggle(g, "sun", ORANGE, "Kilau kaca", "icongloss", true);
        toggle(g, "grid", GRAY, "Garis tepi tipis", "iconborder", true);
        toggle(g, "grid", BLUE, "Animasi tekan ikon", "iconpress", true);
        seek(g, "layers", BLUE, "Ukuran ikon dock", "dockicon", 40, 76, 58, " dp");
        seek(g, "layers", INDIGO, "Jarak antar baris", "rowgap", 0, 20, 0, " dp");
        row(g, "grid", BLUE, "Kolom ikon", P.num(this, "cols", 4) + " kolom", GRAY, () ->
                new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle("Kolom ikon")
                        .setItems(new String[]{"3 kolom", "4 kolom", "5 kolom", "6 kolom"}, (d, w) -> { P.setNum(this, "cols", w + 3); build(); }).show());
        row(g, "eye", RED, "Kembalikan ke bawaan", null, 0, () -> {
            for (String k : new String[]{"shape", "iconrad", "icon", "iconzoom", "icontint", "icongloss", "iconborder", "iconpress", "dockicon", "rowgap", "cols", "labels", "labelsize", "labelcolor", "labelbold"})
                P.sp(this).edit().remove(k).apply();
            build();
        });

        header("Nama ikon");
        g = group();
        toggle(g, "text", GRAY, "Nama di bawah ikon", "labels", true);
        seek(g, "text", BLUE, "Ukuran nama", "labelsize", 9, 15, 11, " sp");
        row(g, "text", ORANGE, "Warna nama", new String[]{"Putih", "Hitam", "Kuning", "Abu-abu"}[Math.min(3, P.num(this, "labelcolor", 0))], GRAY,
                () -> choose("Warna nama", new String[]{"Putih", "Hitam", "Kuning", "Abu-abu"}, "labelcolor"));
        toggle(g, "text", PINK, "Nama tebal", "labelbold", false);

        header("Tampilan");
        g = group();
        toggle(g, "grid", PINK, "Ikon app bawaan ala iOS", "iosicons", true);
        row(g, "image", TEAL, "Wallpaper", P.num(this, "wall", 0) < 0 ? "Foto sendiri" : Ui.WALL_NAMES[P.num(this, "wall", 0)], GRAY, () -> choose("Wallpaper", Ui.WALL_NAMES, "wall"));
        row(g, "image", PINK, "Pakai foto dari galeri (blur kaca penuh)", null, 0, () -> {
            Intent pick = new Intent(Intent.ACTION_GET_CONTENT).setType("image/*");
            try { startActivityForResult(pick, 9); } catch (Exception e) { }
        });
        seek(g, "layers", TEAL, "Blur wallpaper Home", "homeBlur", 0, 100, 70, "%");
        toggle(g, "layers", BLUE, "Blur kaca di Control Center (butuh Aksesibilitas)", "blur", true);
        row(g, "eye", GREEN, "Tampilkan app tersembunyi", null, 0, () -> { P.setStr(this, "hidden", ""); build(); });

        header("Dynamic Island");
        g = group();
        toggle(g, "island", 0xFF1C1C1E, "Aktifkan Dynamic Island", "island", true);
        row(g, "island", PINK, "Gaya", IslandView.STYLES[Math.min(5, P.num(this, "islandStyle", 0))], GRAY, () -> choose("Gaya Dynamic Island", IslandView.STYLES, "islandStyle"));
        row(g, "island", BLUE, "Ukuran pil", new String[]{"Kecil", "Normal", "Besar"}[Math.min(2, P.num(this, "islandSize", 1))], GRAY,
                () -> choose("Ukuran pil", new String[]{"Kecil", "Normal", "Besar"}, "islandSize"));
        row(g, "text", GRAY, "Isi pil saat diam", new String[]{"Kosong", "Jam", "Baterai"}[Math.min(2, P.num(this, "islandInfo", 0))], GRAY,
                () -> choose("Isi pil saat diam", new String[]{"Kosong", "Jam", "Baterai"}, "islandInfo"));
        row(g, "layers", ORANGE, "Animasi", new String[]{"Pegas", "Halus", "Pegas kuat"}[Math.min(2, P.num(this, "islandAnim", 0))], GRAY,
                () -> choose("Animasi", new String[]{"Pegas", "Halus", "Pegas kuat"}, "islandAnim"));
        toggle(g, "island", GRAY, "Selalu tampilkan pil", "islandAlways", true);
        toggle(g, "bolt", PINK, "Ekualizer saat musik main", "islandEq", true);
        toggle(g, "image", TEAL, "Sampul album di pil", "islandArt", true);
        toggle(g, "bell", RED, "Notifikasi masuk", "islandNotif", true);
        toggle(g, "note", PINK, "Musik yang diputar", "islandMusic", true);
        toggle(g, "bolt", GREEN, "Saat charger dicolok", "islandCharge", true);
        seek(g, "down", BLUE, "Posisi vertikal", "islandY", -20, 40, 0, " dp");
        row(g, "bell", RED, "Coba: notifikasi", null, 0, () -> CoreService.demo(0));
        row(g, "note", PINK, "Coba: musik", null, 0, () -> CoreService.demo(1));
        row(g, "bolt", GREEN, "Coba: charger", null, 0, () -> CoreService.demo(2));
        note("Tap pil untuk melebar. Geser pil ke bawah untuk membuka Control Center dari app mana pun.");

        header("Layar Kunci");
        g = group();
        toggle(g, "lock", BLUE, "Layar kunci iOS", "lock", false);
        toggle(g, "note", PINK, "Pemutar musik dan lirik di layar kunci", "lockMusic", true);
        row(g, "lock", INDIGO, "Pratinjau layar kunci", null, 0, () -> startActivity(new Intent(this, LockActivity.class)));

        note("Lirik diambil dari LRCLIB (butuh internet) dan tidak ada untuk semua lagu. Layar kunci Noble tampil di atas layar kunci Android. Kalau HP kamu memakai PIN, pola, atau sidik jari, Android tetap memintanya setelah kamu geser ke atas.");

        header("Efek kedalaman (jam di belakang objek)");
        g = group();
        row(g, "text", PURPLE, "Gaya jam", P.num(this, "lockClock", 0) == 0 ? "Kaca tinggi" : "Klasik", GRAY,
                () -> choose("Gaya jam", new String[]{"Kaca tinggi", "Klasik"}, "lockClock"));
        toggle(g, "layers", BLUE, "Efek kedalaman", "depth", true);
        row(g, "image", PINK, "Foto wallpaper layar kunci", Depth.lockWallFile(this).exists() ? "Foto sendiri" : "Sama dengan Home", GRAY, () -> {
            Intent pick = new Intent(Intent.ACTION_GET_CONTENT).setType("image/*");
            try { startActivityForResult(pick, 10); } catch (Exception e) { }
        });
        if (Depth.lockWallFile(this).exists()) {
            row(g, "eye", GREEN, "Pakai wallpaper Home di layar kunci", null, 0, () -> { Depth.lockWallFile(this).delete(); build(); regen(); });
        }
        row(g, "grid", TEAL, "Cara memotong objek", Depth.MODES[Math.min(2, P.num(this, "depthMode", 0))], GRAY,
                () -> new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle("Cara memotong objek")
                        .setItems(Depth.MODES, (d, w) -> { P.setNum(this, "depthMode", w); P.setNum(this, "depthFb", 0); build(); regen(); }).show());
        row(g, "image", ORANGE, "Pilih PNG potongan (untuk cara PNG)", Depth.cutFile(this).exists() ? "Sudah dipilih" : null, GRAY, () -> {
            Intent pick = new Intent(Intent.ACTION_GET_CONTENT).setType("image/png");
            try { startActivityForResult(pick, 11); } catch (Exception e) { }
        });
        seek(g, "sun", BLUE, "Sensitivitas tepi (cara langit)", "depthSens", 0, 100, 50, "");
        seek(g, "down", INDIGO, "Tinggi jam", "depthH", 24, 40, 34, "%");
        seek(g, "text", PINK, "Tebal angka jam", "clockW", 12, 40, 26, "%");
        seek(g, "layers", TEAL, "Bening kaca", "clockGlass", 0, 100, 50, "%");
        row(g, "bolt", GREEN, "Buat ulang potongan objek sekarang", null, 0, this::regen);
        note("Status: " + Depth.status(this));
        note("Efek kedalaman paling bagus dengan foto yang punya objek jelas (gunung, orang, bangunan). Cara Otomatis memakai AI Google: model diunduh sekali lewat Google Play Services (butuh internet), kalau belum siap Noble memakai cara langit dulu. Untuk hasil sempurna, pilih \"PNG potongan\": foto yang sama dengan latar sudah dihapus (hasil remove background). Untuk system wallpaper yang tidak bisa dibaca, pilih foto lewat \"Foto wallpaper layar kunci\".");


        header("Tentang");
        g = group();
        row(g, "info", BLUE, "Tentang Noble Launcher", null, 0, () -> startActivity(new Intent(this, AboutActivity.class)));
    }
}
