package com.azri.launcher;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/** Mengambil lirik (berwaktu kalau ada) dari LRCLIB, database lirik komunitas yang gratis tanpa API key. */
class Lyrics {
    interface Cb { void on(long[] times, String[] lines, boolean synced); }

    private static final Map<String, Object[]> CACHE = new HashMap<>();
    private static final Pattern TS = Pattern.compile("\\[(\\d+):(\\d+)(?:[.:](\\d+))?\\]");

    private static class L { long t; String s; }

    static void fetch(final String title, final String artist, final long durMs, final Cb cb) {
        final String key = title + "|" + artist;
        Object[] hit = CACHE.get(key);
        if (hit != null) { cb.on((long[]) hit[0], (String[]) hit[1], (Boolean) hit[2]); return; }
        new Thread(() -> {
            long[] t = new long[0];
            String[] l = new String[0];
            boolean synced = false;
            try {
                String json = get("https://lrclib.net/api/get?track_name=" + enc(clean(title)) + "&artist_name=" + enc(artist)
                        + (durMs > 1000 ? "&duration=" + durMs / 1000 : ""));
                JSONObject o = null;
                if (json != null) o = new JSONObject(json);
                if (o == null || (str(o, "syncedLyrics").isEmpty() && str(o, "plainLyrics").isEmpty())) {
                    String s = get("https://lrclib.net/api/search?q=" + enc(clean(title) + " " + artist));
                    if (s != null) {
                        JSONArray a = new JSONArray(s);
                        o = null;
                        for (int i = 0; i < a.length() && i < 5; i++) {
                            JSONObject c = a.getJSONObject(i);
                            if (!str(c, "syncedLyrics").isEmpty()) { o = c; break; }
                            if (o == null && !str(c, "plainLyrics").isEmpty()) o = c;
                        }
                    }
                }
                if (o != null) {
                    String sy = str(o, "syncedLyrics");
                    if (!sy.isEmpty()) {
                        List<L> list = parseLrc(sy);
                        t = new long[list.size()];
                        l = new String[list.size()];
                        for (int i = 0; i < list.size(); i++) { t[i] = list.get(i).t; l[i] = list.get(i).s; }
                        synced = t.length > 0;
                    } else {
                        String[] pl = str(o, "plainLyrics").split("\n");
                        List<String> keep = new ArrayList<>();
                        for (String x : pl) if (!x.trim().isEmpty()) keep.add(x.trim());
                        l = keep.toArray(new String[0]);
                        t = new long[l.length];
                    }
                }
            } catch (Exception e) { }
            final long[] ft = t;
            final String[] fl = l;
            final boolean fs = synced;
            CACHE.put(key, new Object[]{ft, fl, fs});
            NotifService.MAIN.post(() -> cb.on(ft, fl, fs));
        }).start();
    }

    private static String str(JSONObject o, String k) {
        try { return o.isNull(k) ? "" : o.getString(k); } catch (Exception e) { return ""; }
    }

    private static String enc(String s) {
        try { return URLEncoder.encode(s, "UTF-8"); } catch (Exception e) { return s; }
    }

    /** Buang "(feat. ...)", "[Official]" dan sejenisnya supaya pencarian lebih kena. */
    private static String clean(String t) {
        return t.replaceAll("\\(.*?\\)|\\[.*?\\]", "").replaceAll("\\s+", " ").trim();
    }

    private static List<L> parseLrc(String lrc) {
        List<L> out = new ArrayList<>();
        for (String line : lrc.split("\n")) {
            Matcher m = TS.matcher(line);
            List<Long> ts = new ArrayList<>();
            int end = 0;
            while (m.find() && m.start() == end) {
                long mm = Long.parseLong(m.group(1)), ss = Long.parseLong(m.group(2));
                String f = m.group(3);
                long ms = f == null ? 0 : (f.length() == 1 ? Long.parseLong(f) * 100 : f.length() == 2 ? Long.parseLong(f) * 10 : Long.parseLong(f.substring(0, 3)));
                ts.add(mm * 60000 + ss * 1000 + ms);
                end = m.end();
            }
            String text = line.substring(end).trim();
            if (ts.isEmpty() || text.isEmpty()) continue;
            for (long t : ts) { L l = new L(); l.t = t; l.s = text; out.add(l); }
        }
        Collections.sort(out, (a, b) -> Long.compare(a.t, b.t));
        return out;
    }

    private static String get(String u) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection();
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);
            c.setRequestProperty("User-Agent", "NobleLauncher/1.3 (Android)");
            if (c.getResponseCode() != 200) return null;
            BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String ln;
            while ((ln = r.readLine()) != null) sb.append(ln).append('\n');
            r.close();
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }
}
