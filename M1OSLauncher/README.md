# M1OS Launcher 1.1

An Android home-screen launcher prototype with a glass-blue M1OS visual identity.

## Features
- Android HOME app: choose M1OS Launcher as the default Home app.
- Installed-app grid with launch support.
- Search apps from the home screen and app drawer.
- Animated app drawer transition.
- Long-press an app and drag it onto another app to reorder the grid. Order is saved locally.
- Quick actions for Discover/About, All Apps and Android Settings.
- Live clock and date.
- M1 cyan geometric launcher icon.
- Minimum Android version: Android 7.0 (API 24).
- ABI filters include x86, armeabi-v7a and arm64-v8a for broad device support, including the Intel x86 Galaxy Tab 3 target.

## Build
Open this folder in Android Studio (Giraffe or newer recommended), allow Gradle sync, then choose **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

The generated debug APK is normally at:
`app/build/outputs/apk/debug/app-debug.apk`

Install it on the device, press Home, and select **M1OS Launcher**. You can change the default launcher later in Android Settings > Home app (wording varies by ROM).

## Compatibility notes
- `minSdk 24` means Android 7.0 Nougat or newer.
- `targetSdk 28` keeps the prototype compatible with older Android versions while avoiding modern target-SDK behavior changes.
- The Galaxy Tab 3 GT-P5210 uses Intel x86. The project includes x86 ABI support; test on the actual ROM because vendor firmware and Android build differences can still affect behavior.

## Version
1.1 (versionCode 2)
