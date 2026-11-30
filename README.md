# WakeForge — Android alarm clock for heavy sleepers

**A complete native Android Studio project (Java, XML/native views, no third-party app libraries, no backend, and no account required).**

## Features

- Beautiful custom midnight-blue interface with neon-lime accents, custom launcher icon and a bundled original 4.5-second repeating alarm tone.
- Unlimited independent alarms; edit, enable/disable, delete, and test any alarm.
- Daily/weekday/custom repeat days and one-time alarms.
- Exact alarms with `AlarmManager.setAlarmClock` when the user grants the Android exact alarm permission; inexact fallback when permission is refused.
- Foreground ringing service with high-priority alarm notification and optional full-screen lock-screen alarm screen.
- Heavy-sleeper challenge modes: **maths**, **shake your phone**, or **maths + shake**.
- 2, 3, or 5 arithmetic questions; easy/medium/hard difficulty; 10, 20, or 40 movement shakes.
- User-configurable snooze delay (5, 10, 15 minutes) and limits (none, 1, 2, 3), enforced per ringing sequence.
- Strong repeating vibration, temporary maximum alarm-stream volume with automatic restoration, optional volume ramp, and optional phone ringtone selection.
- Restores enabled regular alarms after restart, time change, time-zone change, app update and permission grant.
- All alarm settings saved privately on the device, offline.

### Heavy-sleeper defaults

Maths + shake, 3 medium questions, 20 shakes, maximum alarm volume, vibration, and **1 allowed snooze**. The volume ramp is off by default so the ringtone starts at full playback level.

## Android compatibility

- Minimum Android: **Android 8 (API 26)**; designed to work on Android 11 and modern Android versions.
- Compile/target SDK: **35**.
- Android Gradle Plugin: **8.7.3**; Gradle: **8.9**; Java: **17**.

## Get the APK using GitHub Actions (no coding required)

1. Create a new private GitHub repository (for example, `WakeForge`).
2. Unzip this project **and upload all the extracted files and directories**, including the hidden `.github` folder, to the repository root. Do not upload only the ZIP itself.
3. Open the repository's **Actions** tab. Choose **Build WakeForge APK**, then **Run workflow**. Pushing to the main branch also starts a build automatically.
4. Wait until the workflow says **Success**. Open that run and download the **WakeForge-APK** artifact.
5. Extract that artifact ZIP. Inside is `app-debug.apk`. Transfer it to your phone and install it (Android may ask you to allow installing from your file manager).

The GitHub workflow installs the Android SDK and Gradle, builds the project, and uploads the debug APK as an artifact. **Debug APK is intended for private installation and testing**, not a Play Store release.

### Or build from Android Studio

Open this folder as an Android project with Android Studio, use JDK 17 and Gradle 8.9, sync, then choose **Build → Build APK(s)**. APK appears at `app/build/outputs/apk/debug/app-debug.apk`.

**This package includes source and a cloud-build workflow, not a compiled APK.** It was statically checked, but an actual APK build and on-device alarm test require Android SDK/build infrastructure. See `BUILD_STATUS.md`.

## First launch — permissions are essential

1. Open WakeForge and tap **Enable alarm permissions** to grant **Notifications**, **Alarms & reminders**, and **Full-screen notifications** if Android asks.
2. Use **Open battery settings** in the app to exempt WakeForge from aggressive battery restrictions. On OEM phones, also allow auto-start/background execution if that setting exists.
3. Make a test alarm to confirm ringing and lock-screen behavior before relying on it for an important morning.
4. The app can raise the **alarm** audio stream, but **Do Not Disturb**, connected audio devices, OEM battery policies, or other OS-level restrictions may affect sound and notifications. Check your device's relevant settings.

Android apps cannot sound alarms when the phone is completely powered off. No third-party app can guarantee it will defeat all OS restrictions or prevent force-stop/uninstallation.

## Source layout

- `app/src/main/java/com/wakeforge/alarm/AlarmItem.java`: alarm model
- `AlarmStore.java`: local persistent JSON settings
- `AlarmScheduler.java`: exact scheduling, repeat days, snoozes
- `AlarmReceiver.java`, `RestoreReceiver.java`: alarm delivery and reboot recovery
- `AlarmService.java`: foreground audio, vibration, notification and wake lock
- `MainActivity.java`: dashboard, quick test, permission guidance
- `EditAlarmActivity.java`: comprehensive editor
- `RingingActivity.java`: maths and accelerometer shake missions
- `Ui.java`: native UI styling and Android 15 window inset handling
- `app/src/main/res/raw/wake_tone.wav`: original included alarm sound
- `.github/workflows/build-apk.yml`: automatic installable APK build

## Privacy and battery considerations

All stored settings are local. There is no internet permission, tracking, advertising SDK, login, or remote server. An alarm uses a foreground service, repeating sound and optionally a wake lock for up to 30 minutes; repeated ringing uses battery by design.

## Disclaimer

Tested here: source Java parsing, Android XML parsing, resource links, configuration sanity checks. **Not yet tested here:** Android Gradle APK compilation, hardware vibration/sensors, device-specific battery behavior, or notification lock-screen execution.
