# App Lister

A tiny Android app (Kotlin, no extra libraries) that lists every app on the device that has a launcher icon, with its icon, name and package name. Tap a row to open that app.

It uses a `<queries>` block in the manifest (MAIN + LAUNCHER intent) for Android 11+ package visibility, so it does **not** need the `QUERY_ALL_PACKAGES` permission.

## Build & install

```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Requires JDK 17 and the Android SDK (set `sdk.dir` in `local.properties` or `ANDROID_HOME`). Min SDK 24, target SDK 35.
