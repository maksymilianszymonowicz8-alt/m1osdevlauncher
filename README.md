# M1OS Launcher

An experimental Android launcher and an early step toward the M1OS project.

> **Experimental beta:** this is an early independent project. Expect unfinished features, visual glitches, and bugs. It is not intended to replace a fully featured daily-use launcher yet.

## Current development build

- **Public release:** 1.0 beta (first public release)
- **Current development version:** 1.4
- **Android support:** Android 7.0 (API 24) and newer
- **Primary test device:** Samsung Galaxy Tab 3 GT-P5210 running Android 7.1.2 (LineageOS 14)
- **Target architectures:** x86, ARMv7 and ARM64
- **Downloads:** [GitHub Releases](https://github.com/maksymilianszymonowicz8-alt/m1osdevlauncher/releases)

The public GitHub release name and the internal Android app version are separate. Version 1.4 is the next development update; it is not automatically published as a stable release.

## Features

- Glass-blue M1OS home screen with a separate app drawer
- Live clock and date
- Clock format selection: device default, 12-hour or 24-hour
- Favourites grid showing up to eight apps
- Application search by app name or package name
- Saved drag-and-drop app ordering
- Optional alphabetical app sorting
- Refresh installed-app list
- Reset saved app order
- Glass Blue and Midnight Glass appearance themes
- Responsive four-column phone / five-column tablet app grid
- Animated home, drawer, icon-press and app-launch transitions
- Shortcut to Android system settings from launcher settings

## Development changelog

### Internal version 1.4
- Reworked clock formatting using numeric hour and minute values, with left-to-right text isolation to address reversed digits.
- Added Glass Blue and Midnight Glass themes.
- Added launcher settings for appearance and clock format.
- Added A–Z sorting and custom saved ordering options.
- Added installed-app refresh and app-order reset actions.
- Updated the About screen and app version.

### Internal version 1.3
- Added layered entrance animations for the clock, favourites panel, and bottom shortcuts.
- Added staggered app icon animations.
- Added touch/press feedback for app icons.
- Added an animated scale-up transition when opening an app.
- Added an animated transition when opening the app drawer.

### Internal version 1.2
- Redesigned the home screen to make it visually separate from the app drawer.
- Added a clock/date hero area, favourites section, and All apps / Settings shortcuts.
- Improved returning from another app by hiding the keyboard when the launcher resumes.

### Initial prototype
- Added installed-app discovery and a basic application grid.
- Added basic launcher navigation and app launching.
- Fixed a Kotlin single-line text-field configuration issue.

## Known limitations

- This is experimental software; the new 1.4 changes still need to be built and tested on real devices.
- Custom icon packs, per-app icon replacement, and user-selected photo wallpapers are not implemented.
- Compatibility has only been tested on a limited number of devices. Configured architectures do not guarantee that every device will work.
- An earlier installation attempt showed Android's “Problem parsing the package” message. The cause was not confirmed.

## Installation

1. Open the [Releases page](https://github.com/maksymilianszymonowicz8-alt/m1osdevlauncher/releases).
2. Download the APK asset. If you download an Actions artifact, extract its ZIP first.
3. Open the APK on your Android device and follow the installer.
4. Choose **M1OS Launcher** as the Home app.

If installation fails, report the exact error, device model, Android version, APK filename, and file size.

## Feedback

Bug reports and suggestions are welcome. Please include your device model and Android version, steps to reproduce the issue, and screenshots when useful.

---

M1OS is an independent experimental project. This launcher is not affiliated with Google, Android, or device manufacturers.
