package com.wakeforge.alarm;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Synchronous writes ensure an alarm broadcast never reads half-saved state. */
public class AlarmStore {
    private static final String PREFS = "wakeforge_alarms";
    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static synchronized List<AlarmItem> all(Context c) {
        List<AlarmItem> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs(c).getString("alarms", "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject object = arr.optJSONObject(i);
                if (object != null) {
                    AlarmItem a = AlarmItem.fromJson(object);
                    if (a.id > 0) out.add(a);
                }
            }
        } catch (Exception ignored) { }
        Collections.sort(out, Comparator.comparingInt((AlarmItem a) -> a.hour * 60 + a.minute));
        return out;
    }

    public static synchronized AlarmItem get(Context c, long id) {
        for (AlarmItem alarm : all(c)) if (alarm.id == id) return alarm;
        return null;
    }

    public static synchronized long nextId(Context c) {
        long id = prefs(c).getLong("next_id", 1000L) + 1;
        prefs(c).edit().putLong("next_id", id).commit();
        return id;
    }

    public static synchronized void put(Context c, AlarmItem item) {
        List<AlarmItem> alarms = all(c);
        boolean replaced = false;
        for (int i = 0; i < alarms.size(); i++) {
            if (alarms.get(i).id == item.id) {
                alarms.set(i, item);
                replaced = true;
                break;
            }
        }
        if (!replaced) alarms.add(item);
        save(c, alarms);
    }

    public static synchronized void remove(Context c, long id) {
        List<AlarmItem> alarms = all(c);
        alarms.removeIf(a -> a.id == id);
        save(c, alarms);
        prefs(c).edit().remove("snooze_" + id).remove("snooze_until_" + id).commit();
    }

    private static void save(Context c, List<AlarmItem> alarms) {
        JSONArray arr = new JSONArray();
        for (AlarmItem a : alarms) {
            try { arr.put(a.toJson()); } catch (Exception ignored) { }
        }
        prefs(c).edit().putString("alarms", arr.toString()).commit();
    }

    public static long getSnoozeUntil(Context c, long id) {
        return prefs(c).getLong("snooze_until_" + id, 0L);
    }

    public static void setSnoozeUntil(Context c, long id, long due) {
        prefs(c).edit().putLong("snooze_until_" + id, due).commit();
    }

    public static int getSnoozeCount(Context c, long id) {
        return prefs(c).getInt("snooze_" + id, 0);
    }

    public static void setSnoozeCount(Context c, long id, int value) {
        prefs(c).edit().putInt("snooze_" + id, value).commit();
    }
}
