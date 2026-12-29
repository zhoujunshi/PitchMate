package com.pitchmate.studio;

import android.content.Context;
import android.content.SharedPreferences;
import com.pitchmate.studio.dsp.Coach;
import com.pitchmate.studio.dsp.Practice;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

final class History {
    private static SharedPreferences store(Context c) { return c.getSharedPreferences("practice", 0); }

    static JSONArray read(Context c) {
        try { return new JSONArray(store(c).getString("history", "[]")); }
        catch (JSONException ignored) { return new JSONArray(); }
    }

    static void clear(Context c) { store(c).edit().remove("history").apply(); }

    static JSONObject finish(Context c, Practice settings, Coach.Frame f, long seconds, String song, String tip) {
        JSONObject item = new JSONObject();
        try {
            String stamp = new SimpleDateFormat("MM/dd HH:mm", Locale.ROOT).format(new Date());
            String name = settings.profile.label + " · " + settings.reference();
            if (!song.isEmpty() && settings.usesSong()) name = song + " · " + settings.profile.label + (settings.source == Practice.Source.LOCAL ? " · 本地" : "");
            item.put("duration", Practice.duration(seconds)).put("voiced", time(f.voiced));
            boolean free = settings.source == Practice.Source.FREE;
            if (!free) {
                item.put("scored", time(f.scored)).put("tolerance", settings.tolerance).put("fold", settings.fold);
                if (f.scored >= 13) {
                    item.put("meanError", Math.round(f.meanError)).put("low", time(f.low)).put("high", time(f.high));
                }
            }
            item.put("name", name).put("date", stamp).put("result", free ? "自由" : f.rate()).put("tip", tip);
            JSONArray rows = new JSONArray().put(item), previous = read(c);
            for (int i = 0; i < Math.min(29, previous.length()); i++) rows.put(previous.get(i));
            store(c).edit().putString("history", rows.toString()).apply();
        } catch (JSONException ignored) { }
        return item;
    }

    private static String time(int frames) { return String.format(Locale.ROOT, "%.1f 秒", frames * 0.04); }
}
