# M1OS Launcher

An experimental Android launcher and an early step toward the M1OS project.

> **Pre-release / testing build:** this project is still under active development. Expect unfinished features, visual glitches, and bugs. Back up your current launcher settings before testing.

## Current development build

- **Version:** 1.3
- **Status:** Experimental
- **Intended Android version:** Android 7.0 (API 24) and newer
- **Test device:** Samsung Galaxy Tab 3 GT-P5210 running Android 7.1.2 (LineageOS 14)
- **Download:** A public, verified APK release is not available yet. Do not treat GitHub Actions' temporary ZIP artifact as an APK; extract it and install the `.apk` inside. A proper GitHub Release will be published after the APK build and installation are verified.

## What's included

- M1OS-inspired blue/glass home screen
- Clock and date using the device's system time
- Favourites area and a separate app drawer
- App search
- Reorderable app icons (drag one icon onto another)
- Animated screen and icon transitions
- Launcher selection through Android's HOME app setting

## Changelog

### 1.3 — animation update
- Added animated entrance for the home screen and app drawer.
- Added staggered app icon entrance animations.
- Added a small press animation when touching app icons.
- Added an animated app-launch transition.
- Continued work on making the home screen feel distinct from the app drawer.

### 1.2 — home screen update
- Redesigned the home screen around a clock, favourites, and action tiles.
- Improved returning from apps so the keyboard is hidden.
- Continued work on app ordering and launcher navigation.

### Earlier development
- Initial launcher prototype with app listing and basic navigation.
- Fixed an EditText single-line configuration issue.

## Known issues and things to test

These are reported or still under testing; not all are confirmed in every build:

- **Package parsing / installation:** one test download was reported to show Android's “Problem parsing the package” message. The exact cause has not been confirmed. The APK must be downloaded completely and installed as an `.apk`, not as the surrounding ZIP artifact.
- **Home screen layout:** the home screen has previously looked too much like the app drawer; the layout is being refined.
- **Clock display:** an incorrect time was reported in an earlier test. The current implementation reads the device's system clock, but should still be checked on different devices and time formats.
- **Keyboard visibility:** the keyboard previously appeared after returning from another app. A fix was added, but this needs testing on more devices.
- **Animations:** transitions are still being polished and may not feel consistent on slower hardware.
- **Icon customization:** custom icon packs and per-app icon replacement are not implemented yet.
- **Device compatibility:** only limited testing has been done. Different Android versions, screen sizes, and CPU architectures may behave differently.

## Installation

1. Download the APK file (not the Actions artifact ZIP).
2. If you downloaded an artifact ZIP, extract it first.
3. Open the `.apk` file on your Android device and follow the installer.
4. Choose **M1OS Launcher** as the Home app when Android asks.

If installation fails, report the exact error, Android version, device model, APK filename, and file size.

## Feedback

Bug reports and suggestions are welcome. Please include your device model and Android version, steps to reproduce the issue, and screenshots when useful.

---

M1OS is an independent experimental project. This launcher is not affiliated with Google, Android, or device manufacturers.
