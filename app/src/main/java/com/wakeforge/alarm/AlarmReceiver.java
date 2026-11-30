package com.wakeforge.alarm;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        long id = intent.getLongExtra(AlarmScheduler.EXTRA_ID, -1);
        boolean snoozed = intent.getBooleanExtra(AlarmScheduler.EXTRA_SNOOZE, false);
        AlarmItem alarm = AlarmStore.get(context, id);
        if (alarm == null || (!snoozed && !alarm.enabled)) return;
        if (snoozed) {
            if (AlarmStore.getSnoozeUntil(context, id) == 0) return;
            AlarmStore.setSnoozeUntil(context, id, 0);
        } else {
            AlarmScheduler.clearSnooze(context, id);
            AlarmStore.setSnoozeCount(context, id, 0);
            if (alarm.repeatMask == 0) {
                alarm.enabled = false; // One-time alarm has fired.
                AlarmStore.put(context, alarm);
            } else {
                AlarmScheduler.schedule(context, alarm);
            }
        }
        Intent service = new Intent(context, AlarmService.class);
        service.setAction(AlarmService.ACTION_START);
        service.putExtra(AlarmScheduler.EXTRA_ID, id);
        try {
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(service);
            else context.startService(service);
        } catch (Exception e) {
            Log.e("WakeForge", "Could not start alarm service", e);
        }
    }
}
