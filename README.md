<p align="center">
  <img src="docs/images/icon.png" width="128" alt="Jelly Widgets pink jelly mascot">
</p>

<h1 align="center">Jelly Widgets</h1>

<p align="center">
  <a href="https://github.com/Sayandeep1013/JellyWidgetApp/actions/workflows/android.yml"><img src="https://github.com/Sayandeep1013/JellyWidgetApp/actions/workflows/android.yml/badge.svg" alt="Android build and tests"></a>
  <a href="https://github.com/Sayandeep1013/JellyWidgetApp/releases"><img src="https://img.shields.io/github/v/release/Sayandeep1013/JellyWidgetApp?color=e60056" alt="Latest release"></a>
  <img src="https://img.shields.io/badge/Android-8%2B-3DDC84.svg" alt="Android 8 or newer">
</p>

<p align="center"><b>Give your home screen a little wobble.</b><br>
A jelly clock, a focus rocket and a water drop. Offline, with no account.</p>

Tap the rocket to start 25 minutes of focus. Tap the drop each time you finish a glass.
Touch the pink jelly between the clock digits to open a floating clock you can stretch.
Switch on **Jelly only** to let your wallpaper show through.

## Download

<p align="center">
  <a href="https://github.com/Sayandeep1013/JellyWidgetApp/releases/latest"><img src="https://raw.githubusercontent.com/Kunzisoft/Github-badge/main/get-it-on-github.png" alt="Get it on GitHub" height="78"></a>
</p>

**v0.3** · [Release notes](release/notes.md) · [All releases](https://github.com/Sayandeep1013/JellyWidgetApp/releases)

Android 8.0 or newer. Choose the APK from the release assets. The **Jelly Preview**
build in Actions is an independent test installation.

## At a glance

<p align="center">
  <img src="docs/images/app.png" width="23%" alt="The three interactive previews and their pin buttons">
  <img src="docs/images/solid.png" width="23%" alt="Clock, water and focus widgets with pastel backgrounds">
  <img src="docs/images/transparent.png" width="23%" alt="Jelly only mode showing the wallpaper between the digits and under the drop and rocket">
  <img src="docs/images/floating.png" width="23%" alt="The floating jelly clock over the launcher">
</p>

<p align="center"><sub>App · Home screen · Jelly only · Floating clock<br>Captured on the Android 15 Pixel emulator by GitHub Actions.</sub></p>

## What it does

| Widget | Tap | What changes |
| --- | --- | --- |
| Clock | Hours | Switch between 12-hour and 24-hour time. |
| Clock | Minutes | Show the month and day briefly, then return to the time. |
| Clock | Pink jelly | Open a floating clock. Pull a digit, let it spring back, then tap outside to close. |
| Focus | Rocket | Start or pause a 25-minute session. The running widget shows the finish time. |
| Water | Drop | Add one glass, up to eight. The count resets with the local date. |

Use the curved arrow to reset focus or undo a glass. In **Jelly only**, tap the small
numbers under the rocket to reset, or the dots under the drop to undo. The background
choice applies to all pinned widgets.

### Why does the clock sometimes show plain text?

On Android 12 and later, **Enable live jelly digits** opens the system's
**Alarms & reminders** setting. This lets the app schedule a minute update for the
custom artwork. Without it, Android's own clock keeps time. You can still tap the
pink jelly for the floating version. The minute alarm doesn't wake a sleeping phone.

### Why can't I drag a digit directly on the launcher?

Android launchers handle long presses and dragging to move or resize widgets.
The widget accepts taps. Continuous stretching works in the floating clock and the
app. Launchers can differ in how they show press animations.

## Install (Android)

1. Download the APK on your phone. Open it and allow installation from that source if Android asks.
2. Open **Jelly Widgets**. Tap **Clock**, **Focus** or **Water**, then confirm placement.
3. If your launcher doesn't offer the prompt, long-press a blank spot on the home screen and choose **Widgets → Jelly Widgets**.
4. To turn off the cards, tap **Jelly only**. Tap **Restore backgrounds** to bring them back.

The release uses `studio.jellico.widgets`. It can coexist with the original v0.2
prototype and the preview. Settings and widget placements are separate. Pin the new
widgets before removing old ones.

## Privacy

No account, ads, analytics or internet permission. The timer, daily count, clock
format and background choice are stored locally. Uninstalling the app clears that data.

## How it is built

- Native Java and Canvas for the app and floating clock. Android RemoteViews for the launcher.
- Python generates the glossy digits, mascot and press animations from source. The art task downloads [Fredoka Bold](https://github.com/google/fonts/blob/main/ofl/fredoka/OFL.txt) during the build.
- GitHub Actions runs unit tests and pins the widgets on Android 11 and 15. The tests tap the clock, pause the timer, log and undo a glass, restart the launcher, and restore the backgrounds.

Use JDK 17, Android SDK 35, Gradle 8.11.1 and Python 3.12. Set `ANDROID_HOME` and run from the repository root.

```sh
python3 -m venv .venv
. .venv/bin/activate
python3 -m pip install -r art/requirements.txt
gradle :app:assembleDebug :app:testDebugUnitTest
```

The preview APK is in `app/build/outputs/apk/debug/`. See [release signing](release/README.md)
for signing, verification and key recovery.

## Found a bug?

[Open an issue](https://github.com/Sayandeep1013/JellyWidgetApp/issues/new). Include the
phone model, Android version, launcher, widget size, background setting and what
happened just before the problem. Crop private details out of screenshots.
