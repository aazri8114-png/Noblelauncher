package com.azri.launcher;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import java.util.Calendar;
import java.util.Locale;

/** Ikon app bawaan digambar ulang persis gaya iOS (Telepon hijau, Kamera abu, Kalkulator hitam, dst). */
class IosArt {
    private static boolean eq(String l, String... names) {
        for (String n : names) if (l.equals(n)) return true;
        return false;
    }

    /** Jenis ikon iOS untuk sebuah app, atau null kalau bukan app bawaan yang dikenal. */
    static String kind(String label) {
        String l = label.toLowerCase(Locale.ROOT).trim();
        if (eq(l, "telepon", "phone", "dialer", "panggilan", "telepon ")) return "phone";
        if (eq(l, "pesan", "messages", "messaging", "sms", "pesan teks")) return "messages";
        if (eq(l, "kamera", "camera")) return "camera";
        if (eq(l, "setelan", "pengaturan", "settings")) return "settings";
        if (eq(l, "kalkulator", "calculator")) return "calculator";
        if (eq(l, "jam", "clock")) return "clock";
        if (eq(l, "kalender", "calendar")) return "calendar";
        if (eq(l, "galeri", "gallery", "album", "foto", "photos")) return "photos";
        if (eq(l, "catatan", "notes", "memo")) return "notes";
        if (eq(l, "musik", "music", "pemutar musik")) return "music";
        if (eq(l, "cuaca", "weather")) return "weather";
        if (eq(l, "peta", "maps")) return "maps";
        if (eq(l, "email", "mail", "surel")) return "mail";
        if (eq(l, "internet", "browser", "peramban", "samsung internet", "chrome ")) return "safari";
        if (eq(l, "kontak", "contacts", "kontak telepon", "contact")) return "contacts";
        if (eq(l, "play store", "app store", "v-appstore", "vivo store", "galaxy store", "google play", "toko play", "appgallery", "getapps")) return "appstore";
        if (eq(l, "file", "files", "manajer file", "file manager", "my files", "berkas", "file saya")) return "files";
        if (eq(l, "perekam suara", "rekam suara", "recorder", "voice recorder", "perekam", "sound recorder")) return "voice";
        if (eq(l, "video", "vidio", "video player", "pemutar video", "tv")) return "tv";
        if (eq(l, "tips", "tip", "petunjuk")) return "tips";
        if (eq(l, "radio", "radio fm", "fm radio")) return "radio";
        if (eq(l, "kompas", "compass")) return "compass";
        if (eq(l, "pengingat", "reminders", "tugas", "to-do")) return "reminders";
        return null;
    }

    /** Pengenalan lewat nama paket dulu (lebih pasti), baru nama label. */
    static String kind(String label, String pkg) {
        String p = pkg == null ? "" : pkg;
        if (p.equals("com.android.vending") || p.equals("com.bbk.appstore") || p.equals("com.vivo.appstore") || p.equals("com.sec.android.app.samsungapps")
                || p.equals("com.huawei.appmarket") || p.equals("com.heytap.market") || p.equals("com.xiaomi.mipicks")) return "appstore";
        if (p.equals("com.google.android.contacts") || p.equals("com.android.contacts")) return "contacts";
        if (p.equals("com.google.android.apps.photos")) return "photos";
        if (p.equals("com.google.android.apps.maps")) return "maps";
        if (p.equals("com.google.android.apps.nbu.files") || p.equals("com.android.documentsui") || p.equals("com.google.android.documentsui")) return "files";
        return kind(label);
    }

    private static void grad(Canvas c, Paint p, float s, int top, int bot) {
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, 0, 0, s, top, bot, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, s, s, p);
        p.setShader(null);
    }

    static Bitmap draw(String kind, int size) {
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float s = size;
        switch (kind) {
            case "phone": {
                grad(c, p, s, 0xFF6BE675, 0xFF1FC24A);
                p.setStyle(Paint.Style.STROKE);
                p.setColor(0xFFFFFFFF);
                p.setStrokeWidth(0.19f * s);
                p.setStrokeCap(Paint.Cap.ROUND);
                float cx = 0.62f * s, cy = 0.38f * s, r = 0.36f * s;
                c.drawArc(new RectF(cx - r, cy - r, cx + r, cy + r), 95, 85, false, p);
                break;
            }
            case "messages": {
                grad(c, p, s, 0xFF6BE675, 0xFF1FC24A);
                p.setColor(0xFFFFFFFF);
                c.drawOval(new RectF(0.15f * s, 0.2f * s, 0.85f * s, 0.67f * s), p);
                Path t = new Path();
                t.moveTo(0.27f * s, 0.58f * s); t.lineTo(0.2f * s, 0.79f * s); t.lineTo(0.47f * s, 0.65f * s); t.close();
                c.drawPath(t, p);
                break;
            }
            case "camera": {
                grad(c, p, s, 0xFFE5E5EA, 0xFF8E8E93);
                p.setColor(0xFF2C2C2E);
                c.drawRoundRect(new RectF(0.14f * s, 0.32f * s, 0.86f * s, 0.74f * s), 0.08f * s, 0.08f * s, p);
                c.drawRoundRect(new RectF(0.34f * s, 0.24f * s, 0.6f * s, 0.36f * s), 0.04f * s, 0.04f * s, p);
                p.setColor(0xFF48484A);
                c.drawCircle(0.5f * s, 0.53f * s, 0.15f * s, p);
                p.setColor(0xFF111113);
                c.drawCircle(0.5f * s, 0.53f * s, 0.1f * s, p);
                p.setColor(0xFFFFD60A);
                c.drawCircle(0.76f * s, 0.4f * s, 0.022f * s, p);
                break;
            }
            case "settings": {
                grad(c, p, s, 0xFFC7C7CC, 0xFF8E8E93);
                p.setColor(0xFF3A3A3C);
                Glyphs.draw(c, "gear", s / 2, s / 2, s * 0.34f, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(0.09f * s);
                c.drawCircle(s / 2, s / 2, 0.19f * s, p);
                break;
            }
            case "calculator": {
                grad(c, p, s, 0xFF2C2C2E, 0xFF000000);
                p.setStyle(Paint.Style.FILL);
                for (int j = 0; j < 4; j++) for (int i = 0; i < 4; i++) {
                    int col = i == 3 ? 0xFFFF9F0A : (j == 0 ? 0xFFA5A5A5 : 0xFF3A3A3C);
                    p.setColor(col);
                    c.drawCircle(s * (0.185f + 0.21f * i), s * (0.37f + 0.16f * j), 0.068f * s, p);
                }
                p.setColor(0xFFFFFFFF);
                p.setTextAlign(Paint.Align.RIGHT);
                p.setTextSize(0.2f * s);
                p.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
                c.drawText("0", 0.88f * s, 0.26f * s, p);
                break;
            }
            case "clock": {
                grad(c, p, s, 0xFF1C1C1E, 0xFF000000);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(s / 2, s / 2, 0.4f * s, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setColor(0xFF1C1C1E);
                p.setStrokeWidth(0.02f * s);
                for (int k = 0; k < 12; k++) {
                    double a = Math.PI * k / 6;
                    float r1 = 0.34f * s, r2 = k % 3 == 0 ? 0.28f * s : 0.31f * s;
                    c.drawLine(s / 2 + (float) Math.cos(a) * r1, s / 2 + (float) Math.sin(a) * r1,
                            s / 2 + (float) Math.cos(a) * r2, s / 2 + (float) Math.sin(a) * r2, p);
                }
                p.setStrokeWidth(0.035f * s);
                c.drawLine(s / 2, s / 2, s / 2 - 0.12f * s, s / 2 - 0.1f * s, p);
                c.drawLine(s / 2, s / 2, s / 2 + 0.05f * s, s / 2 - 0.22f * s, p);
                p.setColor(0xFFFF9F0A);
                p.setStrokeWidth(0.012f * s);
                c.drawLine(s / 2, s / 2, s / 2 + 0.17f * s, s / 2 + 0.1f * s, p);
                break;
            }
            case "calendar": {
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFFFFFFF);
                c.drawRect(0, 0, s, s, p);
                String[] d = {"MIN", "SEN", "SEL", "RAB", "KAM", "JUM", "SAB"};
                Calendar cal = Calendar.getInstance();
                p.setTextAlign(Paint.Align.CENTER);
                p.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
                p.setColor(0xFFFF3B30);
                p.setTextSize(0.16f * s);
                c.drawText(d[cal.get(Calendar.DAY_OF_WEEK) - 1], s / 2, 0.29f * s, p);
                p.setColor(0xFF1C1C1E);
                p.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
                p.setTextSize(0.56f * s);
                c.drawText(String.valueOf(cal.get(Calendar.DAY_OF_MONTH)), s / 2, 0.81f * s, p);
                break;
            }
            case "photos": {
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFFFFFFF);
                c.drawRect(0, 0, s, s, p);
                int[] cols = {0xFFFF9F0A, 0xFFFFD60A, 0xFF30D158, 0xFF64D2FF, 0xFF0A84FF, 0xFFBF5AF2, 0xFFFF375F, 0xFFFF453A};
                for (int i = 0; i < 8; i++) {
                    c.save();
                    c.rotate(45 * i, s / 2, s / 2);
                    p.setColor((cols[i] & 0x00FFFFFF) | 0xCC000000);
                    c.drawOval(new RectF(s / 2 - 0.09f * s, s / 2 - 0.36f * s, s / 2 + 0.09f * s, s / 2 - 0.02f * s), p);
                    c.restore();
                }
                break;
            }
            case "notes": {
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFFFFFFF);
                c.drawRect(0, 0, s, s, p);
                p.setColor(0xFFFFD60A);
                c.drawRect(0, 0, s, 0.24f * s, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(0.012f * s);
                p.setColor(0xFFD1D1D6);
                for (int i = 0; i < 4; i++) c.drawLine(0.14f * s, (0.4f + 0.14f * i) * s, 0.86f * s, (0.4f + 0.14f * i) * s, p);
                break;
            }
            case "safari": {
                grad(c, p, s, 0xFFFFFFFF, 0xFFE5E5EA);
                p.setStyle(Paint.Style.FILL);
                p.setShader(new LinearGradient(0, 0.12f * s, 0, 0.88f * s, 0xFF5AC8FA, 0xFF0A84FF, Shader.TileMode.CLAMP));
                c.drawCircle(s / 2, s / 2, 0.38f * s, p);
                p.setShader(null);
                c.save();
                c.rotate(45, s / 2, s / 2);
                Path up = new Path(), dn = new Path();
                up.moveTo(s / 2, s / 2 - 0.27f * s); up.lineTo(s / 2 + 0.065f * s, s / 2); up.lineTo(s / 2 - 0.065f * s, s / 2); up.close();
                dn.moveTo(s / 2, s / 2 + 0.27f * s); dn.lineTo(s / 2 + 0.065f * s, s / 2); dn.lineTo(s / 2 - 0.065f * s, s / 2); dn.close();
                p.setColor(0xFFFF453A);
                c.drawPath(up, p);
                p.setColor(0xFFFFFFFF);
                c.drawPath(dn, p);
                c.restore();
                break;
            }
            case "music": {
                grad(c, p, s, 0xFFFF6B81, 0xFFFA233B);
                p.setColor(0xFFFFFFFF);
                Glyphs.draw(c, "note", s / 2, s / 2, s * 0.3f, p);
                break;
            }
            case "mail": {
                grad(c, p, s, 0xFF4FB4FF, 0xFF1B6FF0);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFFFFFFF);
                c.drawRoundRect(new RectF(0.17f * s, 0.3f * s, 0.83f * s, 0.7f * s), 0.06f * s, 0.06f * s, p);
                p.setStyle(Paint.Style.STROKE);
                p.setColor(0xFF1B6FF0);
                p.setStrokeWidth(0.026f * s);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeJoin(Paint.Join.ROUND);
                Path f = new Path();
                f.moveTo(0.2f * s, 0.34f * s); f.lineTo(0.5f * s, 0.55f * s); f.lineTo(0.8f * s, 0.34f * s);
                c.drawPath(f, p);
                break;
            }
            case "weather": {
                grad(c, p, s, 0xFF52A8FF, 0xFF1E6FE8);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFFFD60A);
                c.drawCircle(0.36f * s, 0.36f * s, 0.16f * s, p);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(0.4f * s, 0.66f * s, 0.13f * s, p);
                c.drawCircle(0.57f * s, 0.6f * s, 0.17f * s, p);
                c.drawCircle(0.73f * s, 0.68f * s, 0.11f * s, p);
                c.drawRect(0.4f * s, 0.66f * s, 0.73f * s, 0.79f * s, p);
                break;
            }
            case "maps": {
                grad(c, p, s, 0xFFDCEBC8, 0xFFC9E0B0);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setColor(0xFFFFFFFF);
                p.setStrokeWidth(0.1f * s);
                c.drawLine(-0.05f * s, 0.75f * s, 1.05f * s, 0.3f * s, p);
                p.setColor(0xFFFFD60A);
                p.setStrokeWidth(0.06f * s);
                c.drawLine(0.25f * s, -0.05f * s, 0.65f * s, 1.05f * s, p);
                p.setColor(0xFFFF453A);
                Glyphs.draw(c, "pin", s / 2, 0.46f * s, s * 0.22f, p);
                break;
            }
            case "contacts": {
                grad(c, p, s, 0xFFF4F4F8, 0xFFD2D2D8);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF8E8E93);
                c.drawCircle(0.46f * s, 0.36f * s, 0.14f * s, p);
                c.drawOval(new RectF(0.2f * s, 0.54f * s, 0.72f * s, 1.0f * s), p);
                int[] tabs = {0xFFFF9F0A, 0xFF30D158, 0xFF0A84FF, 0xFFFF453A, 0xFFBF5AF2};
                for (int i = 0; i < 5; i++) {
                    p.setColor(tabs[i]);
                    c.drawRoundRect(new RectF(0.86f * s, (0.16f + 0.14f * i) * s, 1.02f * s, (0.26f + 0.14f * i) * s), 0.03f * s, 0.03f * s, p);
                }
                break;
            }
            case "appstore": {
                grad(c, p, s, 0xFF1AC8FC, 0xFF1A6FF0);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setColor(0xFFFFFFFF);
                p.setStrokeWidth(0.075f * s);
                c.drawLine(0.5f * s, 0.24f * s, 0.7f * s, 0.7f * s, p);
                c.drawLine(0.5f * s, 0.24f * s, 0.3f * s, 0.7f * s, p);
                c.drawLine(0.36f * s, 0.56f * s, 0.64f * s, 0.56f * s, p);
                c.drawLine(0.24f * s, 0.74f * s, 0.4f * s, 0.74f * s, p);
                break;
            }
            case "files": {
                grad(c, p, s, 0xFFFFFFFF, 0xFFEDEDF2);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF3C9BFF);
                c.drawRoundRect(new RectF(0.18f * s, 0.26f * s, 0.46f * s, 0.42f * s), 0.04f * s, 0.04f * s, p);
                p.setColor(0xFF1E7BF0);
                c.drawRoundRect(new RectF(0.18f * s, 0.34f * s, 0.82f * s, 0.72f * s), 0.05f * s, 0.05f * s, p);
                break;
            }
            case "voice": {
                grad(c, p, s, 0xFF2C2C2E, 0xFF000000);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(0.04f * s);
                float[] hs = {0.12f, 0.26f, 0.42f, 0.2f, 0.34f, 0.16f, 0.08f};
                for (int i = 0; i < hs.length; i++) {
                    p.setColor(i == 3 ? 0xFFFF453A : 0xFFE5E5EA);
                    float x = (0.2f + 0.1f * i) * s;
                    c.drawLine(x, s / 2 - hs[i] * s / 2, x, s / 2 + hs[i] * s / 2, p);
                }
                break;
            }
            case "tv": {
                grad(c, p, s, 0xFF2C2C2E, 0xFF000000);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFFFFFFF);
                p.setTextAlign(Paint.Align.CENTER);
                p.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
                p.setTextSize(0.36f * s);
                c.drawText("tv", s / 2, 0.62f * s, p);
                break;
            }
            case "tips": {
                grad(c, p, s, 0xFFFFD84A, 0xFFFFB400);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(0.5f * s, 0.42f * s, 0.2f * s, p);
                c.drawRoundRect(new RectF(0.42f * s, 0.6f * s, 0.58f * s, 0.74f * s), 0.03f * s, 0.03f * s, p);
                break;
            }
            case "radio": {
                grad(c, p, s, 0xFFB150E7, 0xFF872EC4);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(0.5f * s, 0.42f * s, 0.07f * s, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(0.045f * s);
                c.drawArc(new RectF(0.3f * s, 0.22f * s, 0.7f * s, 0.62f * s), 140, 260, false, p);
                c.drawArc(new RectF(0.2f * s, 0.12f * s, 0.8f * s, 0.72f * s), 140, 260, false, p);
                c.drawLine(0.5f * s, 0.52f * s, 0.5f * s, 0.78f * s, p);
                break;
            }
            case "compass": {
                grad(c, p, s, 0xFF3A3A3C, 0xFF111113);
                p.setStyle(Paint.Style.STROKE);
                p.setColor(0xFFE5E5EA);
                p.setStrokeWidth(0.03f * s);
                c.drawCircle(s / 2, s / 2, 0.36f * s, p);
                p.setStyle(Paint.Style.FILL);
                Path n = new Path(), so = new Path();
                n.moveTo(s / 2, s / 2 - 0.26f * s); n.lineTo(s / 2 + 0.07f * s, s / 2); n.lineTo(s / 2 - 0.07f * s, s / 2); n.close();
                so.moveTo(s / 2, s / 2 + 0.26f * s); so.lineTo(s / 2 + 0.07f * s, s / 2); so.lineTo(s / 2 - 0.07f * s, s / 2); so.close();
                p.setColor(0xFFFF453A);
                c.drawPath(n, p);
                p.setColor(0xFFE5E5EA);
                c.drawPath(so, p);
                break;
            }
            case "reminders": {
                grad(c, p, s, 0xFFFFFFFF, 0xFFF0F0F5);
                int[] dots = {0xFFFF9F0A, 0xFF0A84FF, 0xFFFF453A};
                for (int i = 0; i < 3; i++) {
                    float y = (0.28f + 0.22f * i) * s;
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(dots[i]);
                    c.drawCircle(0.24f * s, y, 0.055f * s, p);
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeCap(Paint.Cap.ROUND);
                    p.setStrokeWidth(0.02f * s);
                    p.setColor(0xFFD1D1D6);
                    c.drawLine(0.38f * s, y, 0.82f * s, y, p);
                }
                break;
            }
            default:
                grad(c, p, s, 0xFF8E8E93, 0xFF48484A);
        }
        return b;
    }
}
