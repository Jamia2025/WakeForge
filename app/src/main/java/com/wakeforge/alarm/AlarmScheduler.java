package com.wakeforge.alarm;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Each repeat schedules only its next occurrence; DST/time-zone changes are recalculated. */
public class AlarmScheduler {
    public static final String EXTRA_ID = "alarm_id";
    public static final String EXTRA_SNOOZE = "snoozed_alarm";
    public static final String ACTION_FIRE = "com.wakeforge.alarm.FIRE";
    public static final String ACTION_SNOOZE = "com.wakeforge.alarm.SNOOZE";

    public static long nextTime(AlarmItem alarm, long from) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(from);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        c.set(Calendar.HOUR_OF_DAY, alarm.hour);
        c.set(Calendar.MINUTE, alarm.minute);
        for (int day = 0; day < 8; day++) {
            if (day > 0) c.add(Calendar.DAY_OF_YEAR, 1);
            boolean matches = alarm.repeatMask == 0 ||
                (alarm.repeatMask & (1 << (c.get(Calendar.DAY_OF_WEEK) - 1))) != 0;
            if (matches && c.getTimeInMillis() > from + 1000) return c.getTimeInMillis();
            if (alarm.repeatMask == 0 && day >= 1) break;
        }
        return from + 24L * 3600L * 1000L;
    }

    private static int requestCode(long id, boolean snooze) {
        int code = ((int) id) & 0x3fffffff;
        return snooze ? code | 0x40000000 : code;
    }

    private static PendingIntent eventIntent(Context c, long id, boolean snooze, int flags) {
        Intent i = new Intent(c, AlarmReceiver.class);
        i.setAction(snooze ? ACTION_SNOOZE : ACTION_FIRE);
        i.putExtra(EXTRA_ID, id);
        i.putExtra(EXTRA_SNOOZE, snooze);
        return PendingIntent.getBroadcast(c, requestCode(id, snooze), i,
            flags | PendingIntent.FLAG_IMMUTABLE);
    }

    public static boolean exactPermission(Context c) {
        if (Build.VERSION.SDK_INT < 31) return true;
        AlarmManager manager = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        return manager != null && manager.canScheduleExactAlarms();
    }

    public static void schedule(Context c, AlarmItem alarm) {
        cancelRegular(c, alarm.id);
        if (!alarm.enabled) return;
        scheduleAt(c, alarm.id, nextTime(alarm, System.currentTimeMillis()), false);
    }

    public static void snooze(Context c, AlarmItem a) {
        AlarmManager m = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (m == null) return;
        m.cancel(eventIntent(c, a.id, true, PendingIntent.FLAG_UPDATE_CURRENT));
        long due = System.currentTimeMillis() + a.snoozeMinutes * 60000L;
        AlarmStore.setSnoozeUntil(c, a.id, due);
        scheduleAt(c, a.id, due, true);
    }

    private static void scheduleAt(Context c, long id, long timestamp, boolean snooze) {
        AlarmManager m = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (m == null) return;
        PendingIntent operation = eventIntent(c, id, snooze, PendingIntent.FLAG_UPDATE_CURRENT);
        Intent show = new Intent(c, MainActivity.class);
        PendingIntent showIntent = PendingIntent.getActivity(c, 1, show,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        try {
            if (exactPermission(c)) {
                m.setAlarmClock(new AlarmManager.AlarmClockInfo(timestamp, showIntent), operation);
            } else {
                // Permission refused: best-effort inexact fallback; UI warns the user.
                m.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timestamp, operation);
            }
        } catch (SecurityException e) {
            m.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timestamp, operation);
        }
    }

    private static void cancelRegular(Context c, long id) {
        AlarmManager m = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (m != null) m.cancel(eventIntent(c, id, false, PendingIntent.FLAG_UPDATE_CURRENT));
    }

    public static void clearSnooze(Context c, long id) {
        AlarmManager m = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (m != null) m.cancel(eventIntent(c, id, true, PendingIntent.FLAG_UPDATE_CURRENT));
        AlarmStore.setSnoozeUntil(c, id, 0);
    }

    public static void cancel(Context c, long id) {
        cancelRegular(c, id);
        clearSnooze(c, id);
        AlarmStore.setSnoozeCount(c, id, 0);
    }

    public static void rescheduleAll(Context c) {
        for (AlarmItem a : AlarmStore.all(c)) {
            schedule(c, a);
            long due = AlarmStore.getSnoozeUntil(c, a.id);
            if (due > 0) {
                // Restore pending snoozes even for one-time alarms already marked disabled.
                scheduleAt(c, a.id, Math.max(System.currentTimeMillis() + 2000L, due), true);
            }
        }
    }

    public static class Upcoming {
        public final AlarmItem alarm;
        public final long at;
        public final boolean snooze;
        private Upcoming(AlarmItem a, long time, boolean isSnooze) {
            alarm = a; at = time; snooze = isSnooze;
        }
    }

    public static Upcoming nextUpcoming(Context c) {
        Upcoming best = null;
        long now = System.currentTimeMillis();
        for (AlarmItem a : AlarmStore.all(c)) {
            if (a.enabled) {
                long due = nextTime(a, now);
                if (best == null || due < best.at) best = new Upcoming(a, due, false);
            }
            long snoozeDue = AlarmStore.getSnoozeUntil(c, a.id);
            if (snoozeDue > 0 && (best == null || snoozeDue < best.at)) {
                best = new Upcoming(a, Math.max(snoozeDue, now + 2000), true);
            }
        }
        return best;
    }

    public static AlarmItem nextActive(Context c) {
        AlarmItem best = null;
        long bestTime = Long.MAX_VALUE;
        for (AlarmItem a : AlarmStore.all(c)) {
            if (!a.enabled) continue;
            long t = nextTime(a, System.currentTimeMillis());
            if (t < bestTime) { best = a; bestTime = t; }
        }
        return best;
    }

    public static String when(Context c, AlarmItem a) {
        long t = nextTime(a, System.currentTimeMillis());
        Calendar now = Calendar.getInstance();
        Calendar then = Calendar.getInstance();
        then.setTimeInMillis(t);
        SimpleDateFormat fmt = new SimpleDateFormat("EEE, d MMM", Locale.getDefault());
        if (now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)) return "Today";
        now.add(Calendar.DAY_OF_YEAR, 1);
        if (now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)) return "Tomorrow";
        return fmt.format(new Date(t));
    }
}
