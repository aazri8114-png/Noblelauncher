package com.azri.launcher;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Shader;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Halaman Tentang bergaya iOS: logo, versi, pengembang, sosmed, fitur. */
public class AboutActivity extends Activity {
    private LinearLayout col;

    @SuppressWarnings("deprecation")
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0xFF000000));
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(Ui.dp(16), Ui.statusH(this) + Ui.dp(8), Ui.dp(16), Ui.dp(40));
        sv.addView(col);
        setContentView(sv);

        String ver = "2.2.2";
        long code = 9;
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            ver = pi.versionName;
            code = Build.VERSION.SDK_INT >= 28 ? pi.getLongVersionCode() : pi.versionCode;
        } catch (Exception e) { }

        TextView back = Ui.tv(this, "‹ Setelan", 17, 0xFF0A84FF, false);
        back.setPadding(Ui.dp(4), Ui.dp(4), 0, Ui.dp(4));
        back.setOnClickListener(v -> finish());
        col.addView(back, new LinearLayout.LayoutParams(-1, -2));

        ImageView logo = new ImageView(this);
        logo.setImageBitmap(logo(Ui.dp(120)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(120), Ui.dp(120));
        lp.topMargin = Ui.dp(16);
        col.addView(logo, lp);
        TextView name = Ui.tv(this, "Noble Launcher", 28, 0xFFFFFFFF, true);
        name.setPadding(0, Ui.dp(16), 0, 0);
        col.addView(name);
        TextView v = Ui.tv(this, "Versi " + ver + " (build " + code + ")", 15, 0xFF8E8E93, false);
        v.setPadding(0, Ui.dp(4), 0, Ui.dp(6));
        col.addView(v);

        LinearLayout g = group();
        row(g, "Nama aplikasi", "Noble Launcher", null);
        row(g, "Versi", ver, null);
        row(g, "Build", String.valueOf(code), null);
        row(g, "Pengembang", "azribanyakyapping", null);
        row(g, "Paket", getPackageName(), null);
        row(g, "Android", Build.VERSION.RELEASE + " (SDK " + Build.VERSION.SDK_INT + ")", null);
        row(g, "Perangkat", Build.MANUFACTURER + " " + Build.MODEL, null);

        header("Sosial media pengembang");
        g = group();
        row(g, "TikTok", "@realajriinii", "https://www.tiktok.com/@realajriinii");
        row(g, "Telegram", "@nobledevelopment", "https://t.me/nobledevelopment");

        header("Fitur");
        g = group();
        String[] f = {
            "Liquid glass: panel, dock, kartu, dan Control Center memakai blur latar asli dengan kilau tepi kaca",
            "Badge angka notifikasi merah di ikon app, animasi buka app, saklar gaya iOS",
            "Pustaka App berkategori (Sosial, Hiburan, Permainan, Produktivitas, Utilitas) dengan pencarian",
            "Layar utama gaya iPhone: ikon squircle, dock kaca, halaman, titik halaman",
            "Ikon bisa diatur: 7 bentuk (membulat, lingkaran, squircle, kotak, daun, tetesan, segi enam), kebulatan, ukuran, zoom, warna, kilau, nama ikon, ukuran dock, jarak baris, 3-6 kolom",
            "Dynamic Island dengan 6 gaya, 3 ukuran, ekualizer, sampul album, dan 3 animasi",
            "Control Center menggantikan panel atas: Wi-Fi, Bluetooth, pesawat, data, senter, kecerahan, volume, musik, kalkulator, timer, kamera",
            "Layar kunci iOS: jam besar, notifikasi, senter, kamera, plus pemutar musik dengan lirik berjalan",
            "Pusat notifikasi iOS (geser turun dari kiri atas)",
            "Spotlight: geser turun di layar utama untuk cari app atau web",
            "Pustaka App dengan pencarian (halaman paling kanan)",
            "Widget jam dan baterai, wallpaper pilihan, menu tekan-lama ikon",
        };
        for (String s : f) row(g, s, null, null);

        header("Yang perlu diketahui");
        g = group();
        row(g, "Android tidak mengizinkan app mengganti layar kunci sistem atau status bar. Noble Launcher meniru tampilannya lewat jendela overlay, dan PIN, pola, atau sidik jari tetap ditangani Android. Wi-Fi, Bluetooth, dan data membuka panel sistem karena Android melarang app mengubahnya langsung.", null, null);

        TextView foot = Ui.tv(this, "© 2026 azribanyakyapping", 12, 0xFF636366, false);
        foot.setPadding(0, Ui.dp(24), 0, 0);
        col.addView(foot);
    }

    private LinearLayout group() {
        LinearLayout g = new LinearLayout(this);
        g.setOrientation(LinearLayout.VERTICAL);
        g.setBackground(Ui.group(12));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = Ui.dp(12);
        col.addView(g, p);
        return g;
    }

    private void header(String t) {
        TextView h = Ui.tv(this, t.toUpperCase(), 12, 0xFF8E8E93, false);
        h.setPadding(Ui.dp(16), Ui.dp(22), 0, 0);
        col.addView(h, new LinearLayout.LayoutParams(-1, -2));
    }

    private void row(LinearLayout g, String title, String value, String url) {
        if (g.getChildCount() > 0) {
            View d = new View(this);
            d.setBackgroundColor(0xFF38383A);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, 1);
            p.leftMargin = Ui.dp(16);
            g.addView(d, p);
        }
        LinearLayout l = new LinearLayout(this);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(Ui.dp(16), Ui.dp(12), Ui.dp(16), Ui.dp(12));
        TextView t = Ui.tv(this, title, value == null ? 15 : 17, value == null ? 0xFFE5E5EA : 0xFFFFFFFF, false);
        l.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        if (value != null) {
            TextView vv = Ui.tv(this, value, 16, url != null ? 0xFF0A84FF : 0xFF8E8E93, false);
            vv.setGravity(Gravity.END);
            l.addView(vv, new LinearLayout.LayoutParams(-2, -2));
        }
        if (url != null) {
            l.addView(Ui.tv(this, "  ›", 22, 0xFF636366, false));
            l.setOnClickListener(x -> {
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Exception e) { }
            });
        }
        g.addView(l, new LinearLayout.LayoutParams(-1, -2));
    }

    /** Logo Noble Launcher: squircle gradasi, huruf N, dan pil Dynamic Island. */
    static Bitmap logo(int s) {
        Bitmap content = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(content);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0, 0, s, s, new int[]{0xFF64D2FF, 0xFF5E5CE6, 0xFFBF5AF2}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, s, s, p);
        p.setShader(null);
        float u = s / 108f;

        Path n = new Path();
        n.moveTo(39 * u, 75 * u); n.lineTo(39 * u, 37 * u); n.lineTo(69 * u, 75 * u); n.lineTo(69 * u, 37 * u);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeWidth(10 * u);
        p.setColor(0x40000000);
        c.save();
        c.translate(0, 2.5f * u);
        c.drawPath(n, p);
        c.restore();
        p.setColor(0xFFFFFFFF);
        c.drawPath(n, p);

        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF000000);
        c.drawRoundRect(new RectF(42 * u, 15 * u, 66 * u, 23 * u), 4 * u, 4 * u, p);

        Paint gp = new Paint();
        gp.setShader(new LinearGradient(0, 0, 0, s * 0.5f, 0x40FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, s, s * 0.5f, gp);

        Bitmap out = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas oc = new Canvas(out);
        oc.drawBitmap(content, 0, 0, null);
        Paint m = new Paint(Paint.ANTI_ALIAS_FLAG);
        m.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        oc.drawPath(Ui.squircle(s), m);
        Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
        st.setStyle(Paint.Style.STROKE);
        st.setStrokeWidth(Math.max(1f, s * 0.012f));
        st.setColor(0x40FFFFFF);
        oc.drawPath(Ui.squircle(s), st);
        return out;
    }
}
