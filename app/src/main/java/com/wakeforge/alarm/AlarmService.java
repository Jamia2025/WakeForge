package com.wakeforge.alarm;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.util.Log;

public class AlarmService extends Service {
    public static final String ACTION_START = "com.wakeforge.alarm.START_RINGING";
    public static final String ACTION_STOP = "com.wakeforge.alarm.STOP_RINGING";
    public static final String CHANNEL_ID = "wakeforge_active_alarms_v1";
    private static final int NOTIFICATION_ID = 450;
    private static final AudioAttributes ATTRS = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();

    private MediaPlayer media;
    private Vibrator vibrator;
    private AudioManager audio;
    private AudioFocusRequest focusRequest;
    private PowerManager.WakeLock wakeLock;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable volumeRamp;
    private long currentId = -1;
    private int previousAlarmVolume = -1;

    @Override public void onCreate() {
        super.onCreate();
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null) {
            NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "Ringing alarms",
                    NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("WakeForge alarms requiring your attention");
            ch.enableVibration(true);
            ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            nm.createNotificationChannel(ch);
        }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_NOT_STICKY;
        long id = intent.getLongExtra(AlarmScheduler.EXTRA_ID, -1);
        if (ACTION_STOP.equals(intent.getAction())) {
            if (id < 0 || currentId == id) endAlarm();
            return START_NOT_STICKY;
        }
        if (!ACTION_START.equals(intent.getAction())) return START_NOT_STICKY;
        AlarmItem alarm = AlarmStore.get(this, id);
        if (alarm == null) { stopSelf(); return START_NOT_STICKY; }
        if (currentId == id && media != null) return START_NOT_STICKY;
        releaseHardware();
        currentId = id;
        try {
            Notification notification = notificationFor(alarm);
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(NOTIFICATION_ID, notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
            } else {
                startForeground(NOTIFICATION_ID, notification);
            }
        } catch (Exception e) {
            Log.e("WakeForge", "Foreground service startup failed", e);
            endAlarm();
            return START_NOT_STICKY;
        }
        acquireWakeLock();
        startAudio(alarm);
        startVibration(alarm);
        return START_NOT_STICKY;
    }

    private Notification notificationFor(AlarmItem alarm) {
        Intent view = new Intent(this, RingingActivity.class);
        view.putExtra(AlarmScheduler.EXTRA_ID, alarm.id);
        view.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP |
                Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent fullScreen = PendingIntent.getActivity(this, (int)(alarm.id & 0x3fffffff),
                view, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder = new Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("WAKEFORGE • Time to wake up")
            .setContentText(alarm.label + " — solve the challenge to dismiss")
            .setCategory(Notification.CATEGORY_ALARM)
            .setPriority(Notification.PRIORITY_MAX)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(fullScreen)
            .setOngoing(true)
            .setAutoCancel(false);
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT < 34 || (nm != null && nm.canUseFullScreenIntent())) {
            builder.setFullScreenIntent(fullScreen, true);
        }
        return builder.build();
    }

    private void acquireWakeLock() {
        try {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "wakeforge:alarmSound");
            wakeLock.acquire(30 * 60 * 1000L);
        } catch (Exception e) { Log.w("WakeForge", "Wake lock unavailable", e); }
    }

    private void startAudio(AlarmItem alarm) {
        audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        try {
            if (audio != null) {
                previousAlarmVolume = audio.getStreamVolume(AudioManager.STREAM_ALARM);
                if (alarm.maxVolume) {
                    int max = audio.getStreamMaxVolume(AudioManager.STREAM_ALARM);
                    audio.setStreamVolume(AudioManager.STREAM_ALARM, max, 0);
                }
                focusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                    .setAudioAttributes(ATTRS).build();
                audio.requestAudioFocus(focusRequest);
            }
        } catch (Exception e) { Log.w("WakeForge", "Cannot adjust alarm volume", e); }
        try {
            media = new MediaPlayer();
            media.setAudioAttributes(ATTRS);
            Uri source = (alarm.soundUri == null || alarm.soundUri.isEmpty())
                ? Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.wake_tone)
                : Uri.parse(alarm.soundUri);
            try {
                media.setDataSource(this, source);
            } catch (Exception brokenCustomSound) {
                media.reset();
                media.setAudioAttributes(ATTRS);
                media.setDataSource(this, Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.wake_tone));
            }
            media.setLooping(true);
            media.prepare();
            final long start = android.os.SystemClock.uptimeMillis();
            if (alarm.gradualVolume) media.setVolume(0.25f, 0.25f);
            else media.setVolume(1f, 1f);
            media.start();
            if (alarm.gradualVolume) {
                volumeRamp = new Runnable() {
                    @Override public void run() {
                        if (media == null) return;
                        float elapsed = (android.os.SystemClock.uptimeMillis() - start) / 45000f;
                        float volume = Math.min(1f, 0.25f + Math.max(0f, elapsed) * 0.75f);
                        try { media.setVolume(volume, volume); } catch (Exception ignored) { }
                        if (volume < 1f) handler.postDelayed(this, 1500);
                    }
                };
                handler.postDelayed(volumeRamp, 1500);
            }
        } catch (Exception e) {
            Log.e("WakeForge", "Bundled sound could not play", e);
            if (media != null) { media.release(); media = null; }
            try {
                Uri fallback = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
                if (fallback != null) {
                    media = new MediaPlayer();
                    media.setAudioAttributes(ATTRS);
                    media.setDataSource(this, fallback);
                    media.setLooping(true);
                    media.prepare();
                    media.start();
                }
            } catch (Exception ignored) { }
        }
    }

    private void startVibration(AlarmItem alarm) {
        if (!alarm.vibrate) return;
        try {
            if (Build.VERSION.SDK_INT >= 31) {
                VibratorManager manager = getSystemService(VibratorManager.class);
                vibrator = manager == null ? null : manager.getDefaultVibrator();
            } else vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (vibrator != null && vibrator.hasVibrator()) {
                vibrator.vibrate(VibrationEffect.createWaveform(
                    new long[]{0, 700, 350, 700, 800}, 0));
            }
        } catch (Exception ignored) { }
    }

    private void releaseHardware() {
        if (volumeRamp != null) handler.removeCallbacks(volumeRamp);
        volumeRamp = null;
        if (media != null) {
            try { media.stop(); } catch (Exception ignored) { }
            try { media.release(); } catch (Exception ignored) { }
            media = null;
        }
        if (vibrator != null) { vibrator.cancel(); vibrator = null; }
        if (audio != null) {
            if (focusRequest != null) {
                try { audio.abandonAudioFocusRequest(focusRequest); } catch (Exception ignored) { }
                focusRequest = null;
            }
            if (previousAlarmVolume >= 0) {
                try { audio.setStreamVolume(AudioManager.STREAM_ALARM, previousAlarmVolume, 0); }
                catch (Exception ignored) { }
            }
        }
        previousAlarmVolume = -1;
        audio = null;
        if (wakeLock != null) {
            try { if (wakeLock.isHeld()) wakeLock.release(); } catch (Exception ignored) { }
            wakeLock = null;
        }
    }

    private void endAlarm() {
        releaseHardware();
        currentId = -1;
        try { stopForeground(STOP_FOREGROUND_REMOVE); } catch (Exception ignored) { }
        stopSelf();
    }

    @Override public void onDestroy() {
        releaseHardware();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
