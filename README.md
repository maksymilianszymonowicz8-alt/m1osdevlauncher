# M1OS Launcher

An experimental Android launcher and an early step toward the M1OS project.

> **Experimental beta:** this is an early independent project. Expect unfinished features, visual glitches, and bugs. It is not intended to replace a fully featured daily-use launcher yet.

## Current release

- **Public release:** 1.0 beta
- **App version inside the APK:** 1.3
- **Android support:** Android 7.0 (API 24) and newer
- **Test device:** Samsung Galaxy Tab 3 GT-P5210 running Android 7.1.2 (LineageOS 14)
- **Download:** [GitHub Releases](https://github.com/maksymilianszymonowicz8-alt/m1osdevlauncher/releases)

The public GitHub release is named **1.0 beta**, while the APK's internal Android version is **1.3**. These are separate labels: the first is the public release name, and the second is the app version set in the project.

## What's included

- Blue, glass-inspired M1OS home screen
- Live clock and date using the device's system time
- Favourites section with up to eight apps
- Separate app drawer with application search
- App icons loaded from installed applications
- Drag-and-drop app reordering
- Home, drawer, icon-press, and app-launch animations
- Quick shortcuts to All apps and Android Settings

## Changelog

### Public release — 1.0 beta
First public GitHub release. This release packages the current launcher build (internal app version 1.3).

- Blue/glass-inspired home screen with M1OS branding.
- Large live clock and date.
- Favourites grid showing up to eight installed apps.
- Separate application drawer with search.
- Drag-and-drop app ordering, saved on the device.
- Animated home-screen entrance, staggered app icons, touch feedback, drawer transition, and app-launch transition.
- Shortcuts to the app drawer and Android Settings.

### Development update — internal version 1.3
- Added layered entrance animations for the clock, favourites panel, and bottom shortcuts.
- Added staggered app icon animations.
- Added touch/press feedback for app icons.
- Added an animated scale-up transition when opening an app.
- Added an animated transition when opening the app drawer.

### Development update — internal version 1.2
- Redesigned the home screen to make it visually separate from the app drawer.
- Added a clock/date hero area, favourites section, and All apps / Settings shortcuts.
- Improved returning from another app by hiding the keyboard when the launcher resumes.

### Initial prototype
- Added installed-app discovery and a basic application grid.
- Added basic launcher navigation and app launching.
- Fixed a Kotlin single-line text-field configuration issue.

## Known issues and limitations

- This is an early beta and may contain bugs or visual glitches.
- Custom icon packs and per-app icon replacement are not implemented.
- The layout and animations may need refinement on different screen sizes and slower devices.
- Compatibility has only been tested on a limited number of devices. The project is configured for x86, ARMv7, and ARM64, but that does not guarantee every device will work.
- One installation attempt previously showed Android's “Problem parsing the package” message. The cause was not confirmed, so installation should be tested on more devices.

## Installation

1. Open the [Releases page](https://github.com/maksymilianszymonowicz8-alt/m1osdevlauncher/releases).
2. Download the `.apk` asset. If you download an Actions artifact, extract its ZIP first.
3. Open the APK on your Android device and follow the installer.
4. Choose **M1OS Launcher** as the Home app.

If installation fails, report the exact error, device model, Android version, APK filename, and file size.

## Feedback

Bug reports and suggestions are welcome. Please include your device model and Android version, steps to reproduce the issue, and screenshots when useful.

---

M1OS is an independent experimental project. This launcher is not affiliated with Google, Android, or device manufacturers.
