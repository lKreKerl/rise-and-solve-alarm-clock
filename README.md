# AlarmNew

AlarmNew is an Android alarm clock with optional wake-up challenges. It is written in Kotlin with Jetpack Compose and Material 3.

## Features

- Create one-time or weekly alarms, toggle them from the list, and choose a system ringtone globally or per alarm. Saving an alarm enables it and confirms when it will ring. The list shows the time until the next alarm.
- Use the lock-screen alarm notification and an optional five-minute snooze. Scheduled alarms are restored after a reboot or a clock or time zone change.
- Require arithmetic, a flashing-tile memory sequence, or a moving-button challenge to dismiss an alarm. Configure difficulty and repetitions for each, then require all selected challenges or a fresh random subset at each ring.
- Challenge alarms start with vibration and 15 seconds of silence on the challenge screen. Touches and answer input restart the timer. The ringtone plays after 15 seconds of inactivity, and completing the challenges dismisses the alarm.
- Choose a system, light, or dark theme, an accent color, and either Material or Liquid Glass. The interface is available in English and Russian. On Android 13 and later, you can choose the language in Android's per-app language settings. Earlier versions use the device language.

## Build and run

1. Open the repository in Android Studio with Android SDK 37 and the bundled JDK. AlarmNew supports Android 7.0 (API 24) and later.
2. Run the `app` configuration on an Android emulator. Use the access prompts on the alarm list if Android requires permissions for exact alarms, notifications, or full-screen alerts.
3. Run the debug build, unit tests, and lint from PowerShell.

   ```powershell
   .\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
   ```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`. For architecture, development constraints, and a manual emulator checklist, see [PROJECT_CONTEXT.md](PROJECT_CONTEXT.md).
