# Jelly Widgets

[![Android](https://github.com/Sayandeep1013/JellyWidgetApp/actions/workflows/android.yml/badge.svg)](https://github.com/Sayandeep1013/JellyWidgetApp/actions/workflows/android.yml)

An Android 8+ clock, focus timer and water tracker. This is the native Java preview of the Jelly Widgets prototype. The interactive views use Canvas, and Android launchers host RemoteViews.

## Try the APK

1. Open [Android builds](https://github.com/Sayandeep1013/JellyWidgetApp/actions/workflows/android.yml) while signed into GitHub. Choose a completed run and download **Jelly-Widgets-debug** under Artifacts.
2. Extract the ZIP and install the APK. The app appears as **Jelly Preview**. It uses `studio.jellico.pocket.preview`, so the original v0.2 installation and its data can stay on the phone.
3. Open the app, tap Clock, Focus or Water, and confirm the launcher prompt. If pinning is unsupported, long-press a blank spot on the home screen and open Widgets.
4. Use **Jelly only** to remove all three backgrounds. Tap **Restore backgrounds** to bring back the cards.

The APK is a test build. New CI runners may sign with different debug keys. Android may require uninstalling **Jelly Preview** before installing a later preview, which removes that preview's data. Never upload a private keystore to Git.

## Home screen gestures

| Widget | Interaction |
| --- | --- |
| Clock | Tap the hours to toggle 12/24 h. Tap minutes for a brief month/day display. Tap the center jelly to open the stretchable clock. Tap outside to dismiss. |
| Focus | Tap to start or pause 25 minutes. While running, it displays the finish time. Tap the arrow to reset, or the small digits in transparent mode. |
| Water | Tap the drop to log one of eight glasses. Tap the arrow or the transparent-mode dots to undo. The count resets with the local date. |

Android 12 and newer can require **Alarms & reminders** to update the custom digits every minute. Without access, a system TextClock displays live time and the pink jelly still opens the floating clock. The minute alarm does not wake a sleeping phone. Battery restrictions may delay a refresh. The app stores settings locally and does not request network access.

Launchers control drag and long-press gestures. Use the app or floating clock for continuous stretching. Press animations depend on the host's drawable support.

## Build from source

Use JDK 17, Gradle 8.11.1, Android SDK 35 and Python 3.12. Set `ANDROID_HOME` and ensure the Python environment is active.

```sh
python3 -m venv .venv
. .venv/bin/activate
python3 -m pip install -r art/requirements.txt
gradle :app:assembleDebug :app:testDebugUnitTest
```

Find the build under `app/build/outputs/apk/debug/`. The art task generates the glossy sprites and press animations from source. It downloads Fredoka Bold from Google Fonts at build time. [Fredoka license](https://github.com/google/fonts/blob/main/ofl/fredoka/OFL.txt).

## Validation

The Android workflow builds the APK, runs state tests and installs the same APK on fresh API 30 and 35 virtual devices. Launcher checks exercise the pinning flow, clock, timer, water and background controls. See the separate API artifacts for screenshots and logs. OEM launcher behavior still requires testing on the target phone.

When reporting a bug, include the phone model, Android version, launcher, build number, widget size, theme mode, and whether the issue appeared after a tap, unlock, resize or launcher restart.
