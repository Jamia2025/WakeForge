package com.wakeforge.alarm;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.graphics.Color;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class EditAlarmActivity extends Activity {
    private static final int PICK_RINGTONE = 201;
    private AlarmItem alarm;
    private EditText nameInput;
    private TextView timeValue;
    private TextView repeatHint;
    private final TextView[] dayChips = new TextView[7];
    private TextView soundChoice;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.BG);
        getWindow().setNavigationBarColor(Ui.BG);
        long alarmId = getIntent().getLongExtra(AlarmScheduler.EXTRA_ID, -1);
        alarm = alarmId < 0 ? null : AlarmStore.get(this, alarmId);
        if (alarm == null) {
            alarm = new AlarmItem();
            alarm.id = -1;
        }
        render();
    }

    private void render() {
        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(Ui.BG);
        ScrollView scroller = new ScrollView(this);
        scroller.setFillViewport(true);
        scroller.setVerticalScrollBarEnabled(false);
        LinearLayout body = Ui.column(this);
        body.setPadding(Ui.dp(this, 22), Ui.dp(this, 24), Ui.dp(this, 22), Ui.dp(this, 32));
        scroller.addView(body);
        root.addView(scroller, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout footer = Ui.column(this);
        footer.setPadding(Ui.dp(this, 22), Ui.dp(this, 12), Ui.dp(this, 22), Ui.dp(this, 18));
        TextView save = Ui.button(this, "SAVE ALARM  ✓", true);
        footer.addView(save);
        save.setOnClickListener(v -> saveAlarm());
        root.addView(footer);
        Ui.applyInsets(root);
        setContentView(root);

        TextView back = Ui.text(this, "‹  ALL ALARMS", 13, Ui.LIME, true);
        back.setOnClickListener(v -> finish());
        body.addView(back);
        body.addView(Ui.text(this, alarm.id < 0 ? "New alarm" : "Edit alarm", 31,
            Ui.TEXT, true), Ui.lp(this, -1, -2, 17, 7));
        body.addView(Ui.text(this, "Make it impossible to oversleep.", 14,
            Ui.MUTED, false), Ui.lp(this, -1, -2, 0, 25));

        LinearLayout timeCard = Ui.column(this);
        timeCard.setBackground(Ui.hero(this));
        timeCard.setGravity(Gravity.CENTER);
        timeCard.setPadding(Ui.dp(this, 18), Ui.dp(this, 25), Ui.dp(this, 18), Ui.dp(this, 23));
        body.addView(timeCard, Ui.lp(this, -1, -2, 0, 21));
        timeCard.addView(Ui.text(this, "WAKE-UP TIME", 12, Ui.LIME, true));
        timeValue = Ui.text(this, Ui.time(this, alarm.hour, alarm.minute) + " " + Ui.ampm(alarm.hour),
            40, Ui.TEXT, true);
        timeValue.setGravity(Gravity.CENTER);
        timeCard.addView(timeValue, Ui.lp(this, -1, -2, 10, 10));
        TextView setTime = Ui.pill(this, "TAP TO CHANGE TIME", false);
        timeCard.addView(setTime);
        timeCard.setOnClickListener(v -> pickTime());
        setTime.setOnClickListener(v -> pickTime());

        section(body, "LABEL", "What are you getting up for?");
        nameInput = new EditText(this);
        nameInput.setSingleLine(true);
        nameInput.setText(alarm.label);
        nameInput.setSelectAllOnFocus(false);
        nameInput.setTextSize(16);
        nameInput.setTextColor(Ui.TEXT);
        nameInput.setHintTextColor(Ui.MUTED);
        nameInput.setHint("e.g. Morning class");
        nameInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        nameInput.setPadding(Ui.dp(this, 15), Ui.dp(this, 13), Ui.dp(this, 15), Ui.dp(this, 13));
        nameInput.setBackground(Ui.outlined(this, Ui.CARD, 15, Ui.EDGE));
        body.addView(nameInput, Ui.lp(this, -1, -2, 0, 22));

        section(body, "REPEAT", "Select the days. No days means one-time alarm.");
        LinearLayout dayRow = Ui.row(this);
        body.addView(dayRow, Ui.lp(this, -1, -2, 0, 10));
        String[] days = {"S", "M", "T", "W", "T", "F", "S"};
        for (int i = 0; i < days.length; i++) {
            final int day = i;
            TextView chip = Ui.text(this, days[i], 13, Ui.TEXT, true);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(0, Ui.dp(this, 11), 0, Ui.dp(this, 11));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
            if (i > 0) p.leftMargin = Ui.dp(this, 6);
            dayRow.addView(chip, p);
            dayChips[i] = chip;
            chip.setOnClickListener(v -> {
                alarm.repeatMask ^= (1 << day);
                updateDayChips();
            });
        }
        repeatHint = Ui.text(this, "", 12, Ui.MUTED, false);
        body.addView(repeatHint, Ui.lp(this, -1, -2, 0, 24));
        updateDayChips();

        section(body, "DISMISSAL MISSION", "Choose how you prove you are awake.");
        options(body, new String[]{"Maths", "Shake", "Both"},
            new int[]{0, 1, 2}, alarm.missionMode, v -> alarm.missionMode = v);
        body.addView(Ui.text(this, "MATHS QUESTIONS", 11, Ui.MUTED, true),
            Ui.lp(this, -1, -2, 17, 9));
        options(body, new String[]{"2 questions", "3 questions", "5 questions"},
            new int[]{2, 3, 5}, alarm.questionCount, v -> alarm.questionCount = v);
        body.addView(Ui.space(this, 12));
        options(body, new String[]{"Easy", "Medium", "Hard"}, new int[]{0,1,2},
            alarm.difficulty, v -> alarm.difficulty = v);
        body.addView(Ui.text(this, "PHONE SHAKES", 11, Ui.MUTED, true),
            Ui.lp(this, -1, -2, 17, 9));
        options(body, new String[]{"10 shakes", "20 shakes", "40 shakes"},
            new int[]{10, 20, 40}, alarm.shakeCount, v -> alarm.shakeCount = v);
        body.addView(Ui.space(this, 25));

        section(body, "SNOOZE", "Control how many second chances you get.");
        body.addView(Ui.text(this, "SNOOZE DURATION", 11, Ui.MUTED, true),
            Ui.lp(this, -1, -2, 0, 9));
        options(body, new String[]{"5 min", "10 min", "15 min"}, new int[]{5, 10, 15},
            alarm.snoozeMinutes, v -> alarm.snoozeMinutes = v);
        body.addView(Ui.text(this, "MAXIMUM SNOOZES", 11, Ui.MUTED, true),
            Ui.lp(this, -1, -2, 16, 9));
        options(body, new String[]{"None", "1 time", "2 times", "3 times"},
            new int[]{0, 1, 2, 3}, alarm.maxSnoozes, v -> alarm.maxSnoozes = v);
        body.addView(Ui.space(this, 24));

        section(body, "ALARM SOUND & POWER", "Use a loud alarm that gets your attention.");
        switchRow(body, "Force maximum alarm volume", "Temporarily raises the phone's alarm stream.",
            alarm.maxVolume, value -> alarm.maxVolume = value);
        switchRow(body, "Build volume gradually", "Ramps the alarm from 25% to 100% over 45 seconds.",
            alarm.gradualVolume, value -> alarm.gradualVolume = value);
        switchRow(body, "Strong repeating vibration", "Uses a double-pulse vibration pattern.",
            alarm.vibrate, value -> alarm.vibrate = value);
        soundChoice = Ui.button(this,
            alarm.soundUri.isEmpty() ? "♫  SOUND: WAKEFORGE SIREN" : "♫  SOUND: CUSTOM RINGTONE", false);
        body.addView(soundChoice, Ui.lp(this, -1, -2, 14, 15));
        soundChoice.setOnClickListener(v -> pickRingtone());

        if (alarm.id >= 0) {
            TextView delete = Ui.button(this, "DELETE ALARM", false);
            delete.setTextColor(0xfff9a8a8);
            body.addView(delete, Ui.lp(this, -1, -2, 12, 0));
            delete.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Delete alarm?")
                .setMessage("This alarm and any pending snooze will be cancelled.")
                .setPositiveButton("Delete", (d, w) -> {
                    AlarmScheduler.cancel(this, alarm.id);
                    AlarmStore.remove(this, alarm.id);
                    finish();
                }).setNegativeButton("Keep", null).show());
        }
    }

    private void section(LinearLayout body, String title, String description) {
        TextView head = Ui.text(this, title, 12, Ui.LIME, true);
        head.setLetterSpacing(0.12f);
        body.addView(head, Ui.lp(this, -1, -2, 0, 5));
        body.addView(Ui.text(this, description, 13, Ui.MUTED, false),
            Ui.lp(this, -1, -2, 0, 12));
    }

    private void pickTime() {
        TimePickerDialog dialog = new TimePickerDialog(this, (picker, hour, minute) -> {
            alarm.hour = hour;
            alarm.minute = minute;
            timeValue.setText(Ui.time(this, hour, minute) + " " + Ui.ampm(hour));
        }, alarm.hour, alarm.minute, false);
        dialog.setTitle("Choose wake-up time");
        dialog.show();
    }

    private void updateDayChips() {
        for (int i = 0; i < dayChips.length; i++) {
            boolean selected = (alarm.repeatMask & (1 << i)) != 0;
            dayChips[i].setTextColor(selected ? Ui.BG : Ui.TEXT);
            dayChips[i].setBackground(Ui.outlined(this,
                selected ? Ui.LIME : Ui.CARD_LIGHT, 13, selected ? Ui.LIME : Ui.EDGE));
        }
        repeatHint.setText(Ui.days(alarm.repeatMask));
    }

    private interface ValueChange { void changed(int newValue); }
    private void options(LinearLayout body, String[] labels, int[] values, int current, ValueChange onChange) {
        LinearLayout row = Ui.row(this);
        body.addView(row);
        TextView[] choices = new TextView[labels.length];
        for (int i = 0; i < labels.length; i++) {
            final int choice = i;
            boolean active = values[i] == current;
            choices[i] = Ui.pill(this, labels[i], active);
            choices[i].setTextSize(labels.length > 3 ? 11 : 12);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            if (i > 0) lp.leftMargin = Ui.dp(this, 6);
            row.addView(choices[i], lp);
            choices[i].setOnClickListener(v -> {
                onChange.changed(values[choice]);
                for (int j = 0; j < choices.length; j++) {
                    boolean picked = choice == j;
                    choices[j].setTextColor(picked ? Ui.BG : Ui.TEXT);
                    choices[j].setBackground(Ui.outlined(this,
                        picked ? Ui.LIME : Ui.CARD_LIGHT, 14, picked ? Ui.LIME : Ui.EDGE));
                }
            });
        }
    }

    private interface FlagChange { void changed(boolean newValue); }
    private void switchRow(LinearLayout body, String title, String description,
                           boolean initial, FlagChange callback) {
        LinearLayout row = Ui.row(this);
        row.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 9), Ui.dp(this, 12));
        row.setBackground(Ui.outlined(this, Ui.CARD, 15, Ui.EDGE));
        body.addView(row, Ui.lp(this, -1, -2, 0, 8));
        LinearLayout textCol = Ui.column(this);
        row.addView(textCol, new LinearLayout.LayoutParams(0, -2, 1));
        textCol.addView(Ui.text(this, title, 14, Ui.TEXT, true));
        textCol.addView(Ui.text(this, description, 11, Ui.MUTED, false),
            Ui.lp(this, -1, -2, 5, 0));
        Switch toggle = new Switch(this);
        toggle.setChecked(initial);
        LinearLayout.LayoutParams p = Ui.lp(this, -2, -2, 0, 0);
        p.leftMargin = Ui.dp(this, 10);
        row.addView(toggle, p);
        toggle.setOnCheckedChangeListener((button, value) -> callback.changed(value));
        row.setOnClickListener(v -> toggle.setChecked(!toggle.isChecked()));
    }

    private void pickRingtone() {
        Intent intent = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER);
        intent.putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE,
            RingtoneManager.TYPE_ALARM | RingtoneManager.TYPE_NOTIFICATION);
        intent.putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Choose optional alarm ringtone");
        intent.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false);
        intent.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true);
        if (!alarm.soundUri.isEmpty()) {
            intent.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(alarm.soundUri));
        }
        try { startActivityForResult(intent, PICK_RINGTONE); }
        catch (Exception e) { Toast.makeText(this, "Ringtone picker unavailable", Toast.LENGTH_SHORT).show(); }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == PICK_RINGTONE && result == RESULT_OK && data != null) {
            Uri chosen = data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI);
            alarm.soundUri = chosen == null ? "" : chosen.toString();
            soundChoice.setText(alarm.soundUri.isEmpty()
                ? "♫  SOUND: WAKEFORGE SIREN" : "♫  SOUND: CUSTOM RINGTONE");
        }
    }

    private void saveAlarm() {
        String label = nameInput.getText().toString().trim();
        alarm.label = label.isEmpty() ? "Wake up" : label;
        alarm.enabled = true;
        if (alarm.id < 0) alarm.id = AlarmStore.nextId(this);
        AlarmScheduler.cancel(this, alarm.id);
        AlarmStore.put(this, alarm);
        AlarmScheduler.schedule(this, alarm);
        Toast.makeText(this, "Alarm saved • " + AlarmScheduler.when(this, alarm),
            Toast.LENGTH_SHORT).show();
        finish();
    }
}
