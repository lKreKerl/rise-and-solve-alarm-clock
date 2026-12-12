# Rise & Solve Alarm Clock

Rise & Solve Alarm Clock is an Android alarm clock with optional wake-up challenges. It is written in Kotlin with Jetpack Compose and Material 3.

## Download

Download the signed APK from the [latest GitHub release](https://github.com/lKreKerl/rise-and-solve-alarm-clock/releases/latest). The app supports Android 7.0 (API 24) and later.

To verify the APK, compare its SHA-256 hash with the corresponding entry in `SHA256SUMS.txt` from the same release. On Windows, run the following command in the download folder. Use the APK file name for the version you downloaded.

```powershell
Get-FileHash -Algorithm SHA256 .\Rise-and-Solve-Alarm-Clock-1.2.1.apk
```

## Features

- Open **Settings → Alarm checks** to check Android permissions and the alarm volume. A warning appears above active alarms if a check fails.
- Use **Test** in the editor to hear the tone and try all selected tasks without saving changes. Stop at any time. The preview ends when the app leaves the foreground.
- Alarms stop automatically after 10 minutes by default. Choose 1, 5, 10, 15 or 30 minutes in Settings. Missed alarm notifications require notifications to be enabled.
- If Android restarts a ringing service after reclaiming its process, the app restores the queue, selected challenges and original timeout. An explicit force-stop is different and requires reopening the app.
- Create one-time or weekly alarms, toggle them from the list, and choose a system ringtone globally or per alarm. Saving an alarm enables it and confirms when it will ring. The list shows the time until the next alarm.
- Use the lock-screen alarm notification and an optional five-minute snooze. Scheduled alarms are restored after a reboot or a clock or time zone change.
- Choose from 11 wake-up challenges. Adjust difficulty and repetitions for each. After selecting at least two, open the three-dot menu beside **Wake-up tasks**. Move the slider to choose how many tasks to pick at random each time, or move it all the way to the right for all selected tasks.
- Solve arithmetic, repeat a flashing sequence, catch a moving button, identify the ink color, tap numbers in order, or find the odd symbol. Other challenges include steering a ball through a maze by tilt or arrows, swiping against an arrow, swapping picture tiles, stopping a moving marker, and copying a code.
- With challenges enabled, the ringtone and vibration start after 15 seconds of inactivity. Each touch or answer entry silences both and restarts the timer. Completing the challenges dismisses the alarm. Alarms without challenges ring and vibrate immediately.
- Choose a system, light, or dark theme, an accent color, and either Material or Liquid Glass. The interface is available in English and Russian. On Android 13 and later, you can choose the language in Android's per-app language settings. Earlier versions use the device language.

## Build and run

1. Open the repository in Android Studio with Android SDK 37 and the bundled JDK.
2. Run the `app` configuration on an Android emulator. Use the access prompts on the alarm list if Android requires permissions for exact alarms, notifications, or full-screen alerts.
3. Run the debug build, unit tests, and lint from PowerShell.

   ```powershell
   .\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
   ```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`. For architecture, development constraints, and a manual emulator checklist, see [PROJECT_CONTEXT.md](PROJECT_CONTEXT.md). Future plans are in [ROADMAP.md](ROADMAP.md).
