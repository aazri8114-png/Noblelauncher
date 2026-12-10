package com.azri.launcher;

import android.content.Context;
import android.content.SharedPreferences;

/** Setelan launcher. */
class P {
    static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences("nl", Context.MODE_PRIVATE);
    }
    static int num(Context c, String k, int d) { return sp(c).getInt(k, d); }
    static void setNum(Context c, String k, int v) { sp(c).edit().putInt(k, v).apply(); }
    static boolean bool(Context c, String k, boolean d) { return sp(c).getBoolean(k, d); }
    static void setBool(Context c, String k, boolean v) { sp(c).edit().putBoolean(k, v).apply(); }
    static String str(Context c, String k, String d) { return sp(c).getString(k, d); }
    static void setStr(Context c, String k, String v) { sp(c).edit().putString(k, v).apply(); }

    /** Tanda perubahan setelan yang butuh gambar ulang Home. */
    static String sig(Context c) {
        return num(c, "wall", 0) + "|" + new java.io.File(c.getFilesDir(), "wall.jpg").lastModified() + "|" + num(c, "homeBlur", 70) + "|" + num(c, "cols", 4) + "|" + num(c, "icon", 58) + "|" + num(c, "shape", 2)
                + "|" + bool(c, "iosicons", true) + "|" + bool(c, "labels", true) + "|" + str(c, "hidden", "") + "|" + str(c, "dock", "")
                + "|" + num(c, "iconrad", 27) + "|" + num(c, "iconzoom", 100) + "|" + num(c, "icontint", 0) + "|" + bool(c, "icongloss", true) + "|" + bool(c, "iconborder", true)
                + "|" + num(c, "dockicon", 58) + "|" + num(c, "rowgap", 0) + "|" + num(c, "labelsize", 11) + "|" + num(c, "labelcolor", 0) + "|" + bool(c, "labelbold", false) + "|" + bool(c, "iconpress", true);
    }
}
