# Build & verification status

**Deliverable:** complete editable Android application source + automated GitHub Actions APK build configuration.

**This environment does not have Android SDK, Gradle, Android build tools, or network access to download them. As a result, an APK was not built here.** The GitHub workflow is included to build an installable APK using GitHub's hosted runner.

Static checks to perform before release:

- [x] Java syntax parse of all application classes using JDK compiler frontend.
- [x] Parse AndroidManifest.xml and resource XML.
- [x] Check internal resource references and manifest activity/service/receiver references.
- [x] Check original WAV validity and icon dimensions.
- [ ] Run `gradle assembleDebug` on an Android SDK environment.
- [ ] Install generated APK on Android 11/Android 14+ devices.
- [ ] Test ring with the phone locked, notifications disabled/enabled, DND on/off, reboot, permission grants/revocations, snooze, shake and maths challenges.

The app's intended reliability depends on Android and manufacturer-specific background-execution permissions. Do not use it as the sole alarm for something critical until it has passed an on-device test.
