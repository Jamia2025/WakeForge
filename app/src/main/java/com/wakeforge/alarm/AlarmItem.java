package com.wakeforge.alarm;

import org.json.JSONException;
import org.json.JSONObject;

/** All settings for one alarm. Days use Calendar.SUNDAY ... Calendar.SATURDAY. */
public class AlarmItem {
    public long id;
    public int hour = 7;
    public int minute = 0;
    public String label = "Wake up";
    public int repeatMask = 0;
    public boolean enabled = true;
    public boolean vibrate = true;
    public boolean maxVolume = true;
    public boolean gradualVolume = false;
    public int difficulty = 1; // 0 easy, 1 medium, 2 hard
    public int questionCount = 3;
    public int missionMode = 2; // 0 maths, 1 shake, 2 both
    public int shakeCount = 20;
    public int snoozeMinutes = 10;
    public int maxSnoozes = 1;
    public String soundUri = ""; // empty = bundled alarm tone

    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", id);
        o.put("hour", hour);
        o.put("minute", minute);
        o.put("label", label);
        o.put("repeatMask", repeatMask);
        o.put("enabled", enabled);
        o.put("vibrate", vibrate);
        o.put("maxVolume", maxVolume);
        o.put("gradualVolume", gradualVolume);
        o.put("difficulty", difficulty);
        o.put("questionCount", questionCount);
        o.put("missionMode", missionMode);
        o.put("shakeCount", shakeCount);
        o.put("snoozeMinutes", snoozeMinutes);
        o.put("maxSnoozes", maxSnoozes);
        o.put("soundUri", soundUri);
        return o;
    }

    public static AlarmItem fromJson(JSONObject o) {
        AlarmItem a = new AlarmItem();
        a.id = o.optLong("id", 0);
        a.hour = o.optInt("hour", 7);
        a.minute = o.optInt("minute", 0);
        a.label = o.optString("label", "Wake up");
        a.repeatMask = o.optInt("repeatMask", 0);
        a.enabled = o.optBoolean("enabled", true);
        a.vibrate = o.optBoolean("vibrate", true);
        a.maxVolume = o.optBoolean("maxVolume", true);
        a.gradualVolume = o.optBoolean("gradualVolume", false);
        a.difficulty = Math.max(0, Math.min(2, o.optInt("difficulty", 1)));
        a.questionCount = Math.max(1, Math.min(10, o.optInt("questionCount", 3)));
        a.missionMode = Math.max(0, Math.min(2, o.optInt("missionMode", 2)));
        a.shakeCount = Math.max(5, Math.min(100, o.optInt("shakeCount", 20)));
        a.snoozeMinutes = Math.max(1, Math.min(30, o.optInt("snoozeMinutes", 10)));
        a.maxSnoozes = Math.max(0, Math.min(10, o.optInt("maxSnoozes", 1)));
        a.soundUri = o.optString("soundUri", "");
        return a;
    }
}
