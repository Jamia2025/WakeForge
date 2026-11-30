package com.wakeforge.alarm;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private LinearLayout content;
    private static final int PERMISSION_REQUEST = 101;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Ui.BG);
        getWindow().setNavigationBarColor(Ui.BG);
    }

    @Override protected void onResume() {
        super.onResume();
        AlarmScheduler.rescheduleAll(this);
        render();
    }

    private boolean needNotificationPermission() {
        return Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED;
    }

    private boolean needFullscreenPermission() {
        if (Build.VERSION.SDK_INT < 34) return false;
        NotificationManager manager = getSystemService(NotificationManager.class);
        return manager != null && !manager.canUseFullScreenIntent();
    }

    private void render() {
        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(Ui.BG);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        content = Ui.column(this);
        content.setPadding(Ui.dp(this, 22), Ui.dp(this, 24), Ui.dp(this, 22), Ui.dp(this, 32));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout bottom = Ui.column(this);
        bottom.setPadding(Ui.dp(this, 22), Ui.dp(this, 13), Ui.dp(this, 22), Ui.dp(this, 18));
        bottom.setBackgroundColor(Ui.BG);
        TextView add = Ui.button(this, "+  CREATE NEW ALARM", true);
        add.setOnClickListener(v -> startActivity(new Intent(this, EditAlarmActivity.class)));
        bottom.addView(add, new LinearLayout.LayoutParams(-1, -2));
        root.addView(bottom, new LinearLayout.LayoutParams(-1, -2));
        Ui.applyInsets(root);
        setContentView(root);

        TextView overline = Ui.text(this, "WAKE / FORGE", 15, Ui.LIME, true);
        overline.setLetterSpacing(0.22f);
        content.addView(overline);
        content.addView(Ui.space(this, 7));
        TextView headline = Ui.text(this, "Own your morning.", 29, Ui.TEXT, true);
        content.addView(headline);
        TextView sub = Ui.text(this,
            new SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(new Date()),
            13, Ui.MUTED, false);
        content.addView(sub, Ui.lp(this, -1, -2, 10, 25));

        AlarmScheduler.Upcoming upcoming = AlarmScheduler.nextUpcoming(this);
        AlarmItem nearest = upcoming == null ? null : upcoming.alarm;
        LinearLayout hero = Ui.column(this);
        hero.setBackground(Ui.hero(this));
        hero.setPadding(Ui.dp(this, 23), Ui.dp(this, 22), Ui.dp(this, 23), Ui.dp(this, 23));
        content.addView(hero, Ui.lp(this, -1, -2, 0, 26));
        TextView heroLabel = Ui.text(this, nearest == null ? "NO UPCOMING ALARM" :
            upcoming.snooze ? "SNOOZE COUNTDOWN" : "NEXT ALARM", 12,
            Ui.LIME, true);
        heroLabel.setLetterSpacing(0.15f);
        hero.addView(heroLabel);
        if (nearest == null) {
            hero.addView(Ui.text(this, "Sleep with a plan.", 23, Ui.TEXT, true),
                Ui.lp(this, -1, -2, 22, 8));
            hero.addView(Ui.text(this, "Create your first alarm below. Your future self will thank you.",
                14, Ui.MUTED, false));
        } else {
            LinearLayout timeRow = Ui.row(this);
            hero.addView(timeRow, Ui.lp(this, -1, -2, 17, 12));
            java.util.Calendar eventTime = java.util.Calendar.getInstance();
            eventTime.setTimeInMillis(upcoming.at);
            int eventHour = eventTime.get(java.util.Calendar.HOUR_OF_DAY);
            int eventMinute = eventTime.get(java.util.Calendar.MINUTE);
            timeRow.addView(Ui.text(this, Ui.time(this, eventHour, eventMinute),
                54, Ui.TEXT, true));
            TextView ampm = Ui.text(this, Ui.ampm(eventHour), 14, Ui.LIME, true);
            LinearLayout.LayoutParams ap = Ui.lp(this, -2, -2, 20, 0);
            ap.leftMargin = Ui.dp(this, 8);
            timeRow.addView(ampm, ap);
            hero.addView(Ui.text(this, (upcoming.snooze ? "Snoozed" :
                AlarmScheduler.when(this, nearest)) + "  •  " + nearest.label,
                14, Ui.TEXT, false));
            hero.addView(Ui.text(this, "●  " + (nearest.missionMode == 2 ? "MATHS + SHAKES" :
                    nearest.missionMode == 1 ? "SHAKE MISSION" : "MATHS MISSION") + "  •  " +
                (nearest.maxVolume ? "MAX VOLUME" : "Alarm volume"), 12, Ui.LIME, true),
                Ui.lp(this, -1, -2, 12, 0));
        }

        LinearLayout section = Ui.row(this);
        content.addView(section, Ui.lp(this, -1, -2, 0, 15));
        section.addView(Ui.text(this, "Your alarms", 21, Ui.TEXT, true), Ui.weight(this, 1));
        List<AlarmItem> alarms = AlarmStore.all(this);
        section.addView(Ui.text(this, alarms.size() + " TOTAL", 11, Ui.MUTED, true));
        if (alarms.isEmpty()) {
            LinearLayout empty = Ui.column(this);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(Ui.dp(this, 18), Ui.dp(this, 30), Ui.dp(this, 18), Ui.dp(this, 30));
            empty.setBackground(Ui.outlined(this, Ui.CARD, 21, Ui.EDGE));
            content.addView(empty);
            empty.addView(Ui.text(this, "⏰", 33, Ui.LIME, true));
            empty.addView(Ui.text(this, "No alarms yet", 17, Ui.TEXT, true), Ui.lp(this, -2, -2, 10, 7));
            empty.addView(Ui.text(this, "Set an alarm to start your routine.", 13, Ui.MUTED, false));
        }
        for (AlarmItem a : alarms) addAlarmCard(a);

        if (!AlarmScheduler.exactPermission(this) || needNotificationPermission() || needFullscreenPermission()) {
            permissionCard();
        }
        helpCard();
    }

    private void addAlarmCard(AlarmItem a) {
        LinearLayout card = Ui.column(this);
        card.setPadding(Ui.dp(this, 18), Ui.dp(this, 16), Ui.dp(this, 18), Ui.dp(this, 17));
        card.setBackground(Ui.outlined(this, Ui.CARD, 20, Ui.EDGE));
        content.addView(card, Ui.lp(this, -1, -2, 0, 12));
        LinearLayout top = Ui.row(this);
        card.addView(top);
        TextView label = Ui.text(this, a.label.isEmpty() ? "Wake up" : a.label, 13,
            a.enabled ? Ui.LIME : Ui.MUTED, true);
        top.addView(label, Ui.weight(this, 1));
        Switch toggle = new Switch(this);
        toggle.setChecked(a.enabled);
        toggle.setThumbTintList(android.content.res.ColorStateList.valueOf(a.enabled ? Ui.LIME : Ui.MUTED));
        top.addView(toggle);
        toggle.setOnCheckedChangeListener((button, checked) -> {
            a.enabled = checked;
            AlarmStore.put(this, a);
            AlarmScheduler.cancel(this, a.id);
            AlarmScheduler.schedule(this, a);
            render();
        });
        LinearLayout middle = Ui.row(this);
        card.addView(middle, Ui.lp(this, -1, -2, 7, 8));
        TextView time = Ui.text(this, Ui.time(this, a.hour, a.minute), 36,
            a.enabled ? Ui.TEXT : Ui.MUTED, true);
        middle.addView(time);
        TextView meridian = Ui.text(this, Ui.ampm(a.hour), 13, Ui.MUTED, true);
        LinearLayout.LayoutParams margin = Ui.lp(this, -2, -2, 15, 0);
        margin.leftMargin = Ui.dp(this, 7);
        middle.addView(meridian, margin);
        TextView detail = Ui.text(this, Ui.days(a.repeatMask) + "  •  " +
            (a.missionMode == 2 ? "Maths + shake" : a.missionMode == 1 ? "Shake to dismiss" : "Maths to dismiss"),
            12, Ui.MUTED, false);
        card.addView(detail);
        LinearLayout actions = Ui.row(this);
        card.addView(actions, Ui.lp(this, -1, -2, 15, 0));
        TextView edit = Ui.pill(this, "EDIT  ›", false);
        actions.addView(edit, Ui.weight(this, 1));
        edit.setOnClickListener(v -> openEdit(a.id));
        TextView test = Ui.pill(this, "TEST SOUND", false);
        LinearLayout.LayoutParams testParams = Ui.lp(this, -2, -2, 0, 0);
        testParams.leftMargin = Ui.dp(this, 9);
        actions.addView(test, testParams);
        test.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                .setTitle("Test this alarm?")
                .setMessage("Your alarm will ring immediately. Complete the maths challenge to stop it.")
                .setPositiveButton("Test now", (d, which) -> {
                    Intent intent = new Intent(this, AlarmService.class);
                    intent.setAction(AlarmService.ACTION_START);
                    intent.putExtra(AlarmScheduler.EXTRA_ID, a.id);
                    try {
                        startForegroundService(intent);
                        Intent screen = new Intent(this, RingingActivity.class);
                        screen.putExtra(AlarmScheduler.EXTRA_ID, a.id);
                        screen.putExtra("test_mode", true);
                        startActivity(screen);
                    } catch (Exception ex) {
                        Toast.makeText(this, "Cannot start test: " + ex.getMessage(), Toast.LENGTH_LONG).show();
                    }
                }).setNegativeButton("Cancel", null).show();
        });
        card.setOnClickListener(v -> openEdit(a.id));
    }

    private void openEdit(long id) {
        Intent intent = new Intent(this, EditAlarmActivity.class);
        intent.putExtra(AlarmScheduler.EXTRA_ID, id);
        startActivity(intent);
    }

    private void permissionCard() {
        LinearLayout card = Ui.column(this);
        card.setPadding(Ui.dp(this, 18), Ui.dp(this, 19), Ui.dp(this, 18), Ui.dp(this, 18));
        card.setBackground(Ui.outlined(this, 0xff322d25, 18, 0xff73643d));
        content.addView(card, Ui.lp(this, -1, -2, 18, 14));
        card.addView(Ui.text(this, "⚠  ACTION NEEDED", 13, 0xffffd38a, true));
        card.addView(Ui.text(this, "Allow reliable alarms", 17, Ui.TEXT, true),
            Ui.lp(this, -1, -2, 10, 5));
        card.addView(Ui.text(this,
            "Allow exact alarms, notifications and lock-screen alerts for on-time ringing.",
            13, 0xffdac9a9, false));
        TextView grant = Ui.button(this, "ENABLE ALARM PERMISSIONS", false);
        card.addView(grant, Ui.lp(this, -1, -2, 14, 0));
        grant.setOnClickListener(v -> requestMissingPermission());
    }

    private void requestMissingPermission() {
        if (needNotificationPermission()) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, PERMISSION_REQUEST);
            return;
        }
        if (!AlarmScheduler.exactPermission(this)) {
            try {
                Intent i = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:" + getPackageName()));
                startActivity(i);
            } catch (Exception e) {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName())));
            }
            return;
        }
        if (needFullscreenPermission()) {
            try {
                Intent i = new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                        Uri.parse("package:" + getPackageName()));
                startActivity(i);
            } catch (Exception e) {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + getPackageName())));
            }
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                                      int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST) render();
    }

    private void helpCard() {
        LinearLayout card = Ui.column(this);
        card.setPadding(Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18));
        card.setBackground(Ui.outlined(this, Ui.CARD, 18, Ui.EDGE));
        content.addView(card, Ui.lp(this, -1, -2, 9, 20));
        card.addView(Ui.text(this, "BUILT FOR HEAVY SLEEPERS", 12, Ui.LIME, true));
        card.addView(Ui.text(this, "Loud alarm, vibration, maths and shake missions. " +
            "For maximum reliability, also turn off battery restrictions for WakeForge.",
            13, Ui.MUTED, false), Ui.lp(this, -1, -2, 9, 13));
        TextView battery = Ui.pill(this, "OPEN BATTERY SETTINGS  ›", false);
        card.addView(battery);
        battery.setOnClickListener(v -> {
            try { startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); }
            catch (Exception e) { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName()))); }
        });
    }
}
