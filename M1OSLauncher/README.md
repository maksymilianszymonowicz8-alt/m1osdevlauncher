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


## M1OS 2.0 AI Edition (development branch)

This branch adds the M1 AI entry in the launcher dock, cloud chat, voice dictation
through Android speech recognition, and local installed-app search.

### Cloud AI backend

The APK is a client, not an AI model host. Configure an HTTPS base URL in M1 AI
> Settings. The app sends requests to:

POST https://YOUR-BACKEND/v1/chat/completions

The backend must accept an OpenAI-compatible Chat Completions request with
model and messages, and return JSON containing
choices[0].message.content. The model name is configurable in the app.

Security: keep the model-provider API key on the backend (for example, in a
server environment variable). Never place provider secrets in Kotlin source,
Gradle files, the APK, or a public GitHub repository. The app requires HTTPS.
The backend should add authentication, rate limiting, request-size limits, and
abuse protection before public deployment.

### Current scope and limitations

- Chat: real cloud requests through the configured backend; no canned answer mode.
- Voice: Android speech-recognition service converts speech to text, then sends it
  to the configured cloud backend. Speech recognition availability depends on the
  device and installed speech service.
- Search: searches apps installed on the device and launches a selected result.
- Chat history is held in memory for the current activity session and is not saved
  to disk.
- A backend URL and provider account are required; the repository does not contain
  a deployed AI service or API credentials.
