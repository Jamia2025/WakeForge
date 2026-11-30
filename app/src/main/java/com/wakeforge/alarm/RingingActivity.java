package com.wakeforge.alarm;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Random;

/** Alarm dismisses only after the selected real-world challenge(s) are completed. */
public class RingingActivity extends Activity implements SensorEventListener {
    private AlarmItem alarm;
    private boolean testMode = false;
    private int solved = 0;
    private int shakes = 0;
    private int expectedAnswer;
    private TextView progress, question, feedback, shakeProgress, snooze;
    private EditText answer;
    private LinearLayout mathCard, shakeCard;
    private ProgressBar shakeBar;
    private SensorManager sensorManager;
    private Sensor accelerometer;
    private boolean sensorRegistered = false;
    private final float[] gravity = new float[3];
    private long previousShakeTime = 0;
    private final Random random = new Random();

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED |
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setStatusBarColor(0xff261d23);
        getWindow().setNavigationBarColor(0xff261d23);
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        accelerometer = sensorManager == null ? null : sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        testMode = getIntent().getBooleanExtra("test_mode", false);
        alarm = AlarmStore.get(this, getIntent().getLongExtra(AlarmScheduler.EXTRA_ID, -1));
        if (alarm == null) { finish(); return; }
        if (saved != null) {
            solved = Math.max(0, Math.min(alarm.questionCount, saved.getInt("solved", 0)));
            shakes = Math.max(0, Math.min(alarm.shakeCount, saved.getInt("shakes", 0)));
        }
        render();
        if (requiresMath() && solved < alarm.questionCount) createQuestion();
        showCurrentStage();
    }

    @Override protected void onResume() {
        super.onResume();
        registerSensorIfNeeded();
    }

    @Override protected void onPause() {
        unregisterSensor();
        super.onPause();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        long id = intent.getLongExtra(AlarmScheduler.EXTRA_ID, -1);
        if (alarm == null || id != alarm.id) {
            unregisterSensor();
            testMode = intent.getBooleanExtra("test_mode", false);
            alarm = AlarmStore.get(this, id);
            if (alarm == null) { finish(); return; }
            solved = 0;
            shakes = 0;
            render();
            if (requiresMath()) createQuestion();
            showCurrentStage();
        }
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        out.putInt("solved", solved);
        out.putInt("shakes", shakes);
        super.onSaveInstanceState(out);
    }

    private boolean requiresMath() {
        // A phone with no accelerometer safely falls back to maths.
        return alarm.missionMode != 1 || accelerometer == null;
    }
    private boolean requiresShake() {
        return alarm.missionMode != 0 && accelerometer != null;
    }
    private boolean shakeStage() {
        return requiresShake() && (!requiresMath() || solved >= alarm.questionCount);
    }

    private void render() {
        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(0xff261d23);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout main = Ui.column(this);
        main.setGravity(Gravity.CENTER_HORIZONTAL);
        main.setPadding(Ui.dp(this, 24), Ui.dp(this, 34), Ui.dp(this, 24), Ui.dp(this, 26));
        scroll.addView(main);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        Ui.applyInsets(root);
        setContentView(root);

        TextView status = Ui.text(this, "●  WAKEFORGE IS RINGING", 13, 0xfff4b1a8, true);
        status.setLetterSpacing(0.12f);
        main.addView(status);
        TextView time = Ui.text(this,
            Ui.time(this, alarm.hour, alarm.minute) + " " + Ui.ampm(alarm.hour),
            45, Ui.TEXT, true);
        main.addView(time, Ui.lp(this, -2, -2, 24, 8));
        main.addView(Ui.text(this, alarm.label, 18, 0xffe2ced2, false));
        main.addView(Ui.space(this, 35));

        mathCard = Ui.column(this);
        mathCard.setPadding(Ui.dp(this, 21), Ui.dp(this, 22), Ui.dp(this, 21), Ui.dp(this, 21));
        mathCard.setBackground(Ui.outlined(this, 0xff3a2930, 24, 0xff76525b));
        main.addView(mathCard, Ui.lp(this, -1, -2, 0, 0));
        progress = Ui.text(this, "", 12, Ui.LIME, true);
        progress.setLetterSpacing(0.14f);
        mathCard.addView(progress);
        mathCard.addView(Ui.text(this, "PROVE YOU'RE AWAKE", 13, 0xffdfb9c3, true),
            Ui.lp(this, -1, -2, 13, 5));
        question = Ui.text(this, "", 34, Ui.TEXT, true);
        question.setGravity(Gravity.CENTER);
        mathCard.addView(question, Ui.lp(this, -1, -2, 18, 21));
        answer = new EditText(this);
        answer.setSingleLine(true);
        answer.setGravity(Gravity.CENTER);
        answer.setTextColor(Ui.TEXT);
        answer.setHintTextColor(Ui.MUTED);
        answer.setTextSize(27);
        answer.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        answer.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED);
        answer.setImeOptions(EditorInfo.IME_ACTION_DONE);
        answer.setHint("Your answer");
        answer.setBackground(Ui.outlined(this, 0xff251d26, 16, 0xff84646c));
        answer.setPadding(Ui.dp(this, 13), Ui.dp(this, 15), Ui.dp(this, 13), Ui.dp(this, 15));
        mathCard.addView(answer);
        feedback = Ui.text(this, "", 12, 0xfffac2c2, true);
        feedback.setGravity(Gravity.CENTER);
        mathCard.addView(feedback, Ui.lp(this, -1, -2, 10, 8));
        TextView verify = Ui.button(this, "CHECK ANSWER  →", true);
        mathCard.addView(verify);
        verify.setOnClickListener(v -> submitAnswer());
        answer.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE ||
                (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                submitAnswer();
                return true;
            }
            return false;
        });

        shakeCard = Ui.column(this);
        shakeCard.setPadding(Ui.dp(this, 21), Ui.dp(this, 24), Ui.dp(this, 21), Ui.dp(this, 25));
        shakeCard.setBackground(Ui.outlined(this, 0xff3a2930, 24, 0xff76525b));
        main.addView(shakeCard, Ui.lp(this, -1, -2, 0, 0));
        shakeCard.addView(Ui.text(this, "FINAL WAKE-UP MISSION", 12, Ui.LIME, true));
        shakeCard.addView(Ui.text(this, "Shake your phone!", 26, Ui.TEXT, true),
            Ui.lp(this, -1, -2, 20, 8));
        shakeCard.addView(Ui.text(this, "Move the phone firmly back and forth. " +
            "Keep a good grip and stay clear of nearby objects.",
            14, 0xffdfb9c3, false), Ui.lp(this, -1, -2, 0, 24));
        shakeProgress = Ui.text(this, "0 / 20", 34, Ui.LIME, true);
        shakeProgress.setGravity(Gravity.CENTER);
        shakeCard.addView(shakeProgress);
        shakeBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        shakeBar.setMax(alarm.shakeCount);
        shakeBar.setProgressTintList(android.content.res.ColorStateList.valueOf(Ui.LIME));
        shakeBar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff6c515b));
        shakeCard.addView(shakeBar, Ui.lp(this, -1, 14, 18, 0));

        String hint = requiresMath() && requiresShake() ?
            "First solve the maths, then complete the shake mission." :
            accelerometer == null && alarm.missionMode != 0 ?
                "Motion sensor unavailable: maths challenge is enabled instead." :
                "Complete the mission to dismiss the alarm.";
        main.addView(Ui.text(this, hint, 13, 0xffdabcc3, false),
            Ui.lp(this, -1, -2, 20, 18));
        snooze = Ui.button(this, "", false);
        main.addView(snooze, Ui.lp(this, -1, -2, 0, 10));
        snooze.setOnClickListener(v -> snoozeAlarm());
        TextView warning = Ui.text(this, "No shortcuts. Your day starts now.", 12,
            0xffc49da8, false);
        warning.setGravity(Gravity.CENTER);
        main.addView(warning, Ui.lp(this, -1, -2, 10, 0));
        updateSnooze();
    }

    private void showCurrentStage() {
        boolean shaking = shakeStage();
        mathCard.setVisibility(shaking ? View.GONE : View.VISIBLE);
        shakeCard.setVisibility(shaking ? View.VISIBLE : View.GONE);
        shakeProgress.setText(shakes + " / " + alarm.shakeCount);
        shakeBar.setProgress(shakes);
        registerSensorIfNeeded();
    }

    private void registerSensorIfNeeded() {
        if (!sensorRegistered && accelerometer != null && shakeStage() &&
                sensorManager != null && hasWindowFocus()) {
            sensorRegistered = sensorManager.registerListener(this, accelerometer,
                    SensorManager.SENSOR_DELAY_GAME);
        }
    }

    private void unregisterSensor() {
        if (sensorRegistered && sensorManager != null) sensorManager.unregisterListener(this);
        sensorRegistered = false;
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) registerSensorIfNeeded();
    }

    @Override public void onSensorChanged(SensorEvent event) {
        if (!shakeStage() || event.sensor.getType() != Sensor.TYPE_ACCELEROMETER) return;
        // High-pass-filter gravity to count deliberate movements, not ordinary device tilt.
        float magnitudeSquared = 0;
        for (int i = 0; i < 3; i++) {
            gravity[i] = 0.8f * gravity[i] + 0.2f * event.values[i];
            float linear = event.values[i] - gravity[i];
            magnitudeSquared += linear * linear;
        }
        long now = SystemClock.elapsedRealtime();
        if (magnitudeSquared > 145f && now - previousShakeTime >= 360) {
            previousShakeTime = now;
            shakes++;
            shakeProgress.setText(shakes + " / " + alarm.shakeCount);
            shakeBar.setProgress(shakes);
            if (shakes >= alarm.shakeCount) finishMission();
        }
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) { }

    private void updateSnooze() {
        int used = AlarmStore.getSnoozeCount(this, alarm.id);
        int left = testMode ? 0 : Math.max(0, alarm.maxSnoozes - used);
        snooze.setVisibility(left > 0 ? View.VISIBLE : View.GONE);
        snooze.setText("SNOOZE " + alarm.snoozeMinutes + " MIN  •  " + left + " LEFT");
    }

    private int between(int from, int to) { return from + random.nextInt(to - from + 1); }

    private void createQuestion() {
        int a, b;
        String operator;
        if (alarm.difficulty == 0) {
            a = between(12, 45); b = between(11, 39);
            expectedAnswer = a + b; operator = "+";
        } else if (alarm.difficulty == 1) {
            if (random.nextBoolean()) {
                a = between(7, 15); b = between(6, 12);
                expectedAnswer = a * b; operator = "×";
            } else {
                a = between(35, 99); b = between(18, 57);
                expectedAnswer = a + b; operator = "+";
            }
        } else {
            a = between(16, 35); b = between(7, 14);
            expectedAnswer = a * b; operator = "×";
        }
        question.setText(a + " " + operator + " " + b + " = ?");
        progress.setText("QUESTION " + (solved + 1) + " / " + alarm.questionCount);
        feedback.setText("");
        answer.setText("");
    }

    private void submitAnswer() {
        String typed = answer.getText().toString().trim();
        int submitted;
        try { submitted = Integer.parseInt(typed); }
        catch (NumberFormatException e) {
            feedback.setText("Enter a number to continue.");
            return;
        }
        if (submitted != expectedAnswer) {
            feedback.setText("Not quite. Try again.");
            answer.selectAll();
            return;
        }
        solved++;
        if (solved >= alarm.questionCount) {
            if (requiresShake()) showCurrentStage();
            else finishMission();
        } else createQuestion();
    }

    private void finishMission() {
        unregisterSensor();
        if (!testMode) AlarmStore.setSnoozeCount(this, alarm.id, 0);
        stopAlarm();
        Toast.makeText(this, "Alarm dismissed. Have a great morning!", Toast.LENGTH_LONG).show();
        finish();
    }

    private void snoozeAlarm() {
        int used = AlarmStore.getSnoozeCount(this, alarm.id);
        if (used >= alarm.maxSnoozes) { updateSnooze(); return; }
        AlarmStore.setSnoozeCount(this, alarm.id, used + 1);
        AlarmScheduler.snooze(this, alarm);
        unregisterSensor();
        stopAlarm();
        Toast.makeText(this, "Snoozed for " + alarm.snoozeMinutes + " minutes",
            Toast.LENGTH_SHORT).show();
        finish();
    }

    private void stopAlarm() {
        Intent stop = new Intent(this, AlarmService.class);
        stop.setAction(AlarmService.ACTION_STOP);
        stop.putExtra(AlarmScheduler.EXTRA_ID, alarm.id);
        try { startService(stop); }
        catch (Exception e) { stopService(new Intent(this, AlarmService.class)); }
    }

    @Override public void onBackPressed() {
        Toast.makeText(this, "Complete the challenge to dismiss.", Toast.LENGTH_SHORT).show();
    }
}
