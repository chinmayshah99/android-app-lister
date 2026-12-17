# App Lister

**You don't need `QUERY_ALL_PACKAGES` to list the apps on a phone.**

This is a tiny Android app (Kotlin, no extra libraries) that lists every app a user can open, with its icon, name and package name, and opens it on tap. It uses only a `<queries>` block in the manifest: no permissions and no Google Play declaration.

On a test Samsung phone it found **142 apps**, every app in the app drawer.

## The point

Since Android 11 (API 30), apps can't see what else is installed unless they declare it ("package visibility"). The usual reflex is to add `QUERY_ALL_PACKAGES`. But for listing apps users can actually open, this is enough:

```xml
<queries>
    <intent>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent>
</queries>
```

It returns the same list of openable apps that `QUERY_ALL_PACKAGES` would, without the overhead that comes with the permission.

**What it doesn't return** is packages with no launcher icon:

- **System packages:** most of a phone's 300–500 packages are system components (settings providers, Bluetooth, carrier services, Google Play services and so on). None of them can be opened by the user anyway.
- **A few icon-less apps the user installed:** some keyboards, plugins and add-ons, widget-only apps, live wallpapers and watch faces, and companion helpers. On a typical phone this is roughly 0–5% of the apps the user installed.

So `<queries>` covers practically every app the user installed or can open. The gap is mostly system plumbing.

## `<queries>` vs `QUERY_ALL_PACKAGES`

| | `<queries>` with MAIN + LAUNCHER (used here) | `QUERY_ALL_PACKAGES` permission |
|---|---|---|
| How it's declared | `<queries>` block in the manifest | `<uses-permission android:name="android.permission.QUERY_ALL_PACKAGES" />` |
| What the app can see | Every app with a launcher icon (plus your own app and a few system packages) | Every installed package, including system components and apps with no icon |
| Runtime prompt | None | None (granted at install) |
| Google Play policy | No declaration form | Restricted: needs a declaration and an allowed use case (launchers, antivirus, device management, file managers, etc.). Apps that don't qualify get rejected or removed |
| Privacy footprint | Only apps the user already sees in their app drawer | The full app inventory, which can reveal sensitive apps (banking, health, dating, religion) |

### What happens if you change the filter

- **Remove `LAUNCHER` from `<queries>` (keep `MAIN`)**: the app is allowed to see more (any app with a `MAIN` activity), but this app still lists the same apps, because the code asks for `CATEGORY_LAUNCHER`. To show the extra apps you'd also have to drop `addCategory(...)` in `MainActivity.kt`, and many of those entries won't open cleanly.
- **Remove the whole `<queries>` block**: on Android 11+ the list shrinks to a handful of system apps.
- **Remove `LAUNCHER` from the activity's own `<intent-filter>`**: this only affects App Lister itself. Its icon disappears from the app drawer, but the list of other apps doesn't change.

### Implications

- **Publishing:** with `<queries>`, there's no `QUERY_ALL_PACKAGES` declaration to file or justify. Google's policies change, though, so check the current Play [package visibility policy](https://support.google.com/googleplay/android-developer/answer/10158779) before you ship, especially if you send the list of installed apps off the device.
- **Privacy and user trust:** `<queries>` only exposes what the user already sees on their home screen. Even so, the list of installed apps is personal data. If it leaves the device, you need a privacy policy and a disclosure.
- **Coverage:** you miss icon-less packages. That's exactly right for "show me apps I can open". It isn't enough for an app manager, security scanner or backup tool. Those genuinely need `QUERY_ALL_PACKAGES`.
- **Work profiles and other users:** neither option lists apps in a work profile. That needs `LauncherApps` (`getActivityList` per `UserHandle`).
- **Older devices:** on Android 10 and below there are no visibility limits, so every app is visible either way. The `<queries>` block is ignored there.

### Conclusion

If your app needs to **list or launch the apps a user can open**, use `<queries>` with `MAIN` + `LAUNCHER`. You get practically the same list as `QUERY_ALL_PACKAGES` gives for that purpose, with no permission, no Play declaration and a much smaller privacy footprint. Use `QUERY_ALL_PACKAGES` only if you truly need **every** installed package (an app manager, antivirus or device-admin tool) and can justify it to Google Play.

## Make it yourself, step by step

You don't need this repo to build the same thing. In any Android project:

1. **Create a project.** In Android Studio choose *New Project → Empty Views Activity* (or *No Activity*), language Kotlin, minimum SDK 24 or higher.

2. **Declare package visibility.** In `app/src/main/AndroidManifest.xml`, add the `<queries>` block shown above inside `<manifest>`, above `<application>`. No `<uses-permission>` is needed.

3. **Query the launchable apps.** In your activity:

   ```kotlin
   val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
   val apps = packageManager.queryIntentActivities(intent, 0)
       .filter { it.activityInfo.packageName != packageName } // hide your own app
       .sortedBy { it.loadLabel(packageManager).toString().lowercase() }

   apps.forEach {
       val label = it.loadLabel(packageManager)
       val pkg = it.activityInfo.packageName
       val icon = it.loadIcon(packageManager)
       Log.i("AppLister", "$label ($pkg)")
   }
   ```

4. **Show them.** Put them in any list (a `ListView`, `RecyclerView` or Compose `LazyColumn`). See [`MainActivity.kt`](app/src/main/java/com/example/applister/MainActivity.kt) for a ListView version with no extra libraries.

5. **Launch one on tap.** Do this from a click handler, so the app is in the foreground:

   ```kotlin
   packageManager.getLaunchIntentForPackage(pkg)?.let { startActivity(it) }
   ```

6. **Run it on a phone.**
   - On the phone, turn on *Developer options* (tap *Build number* 7 times in *Settings → About phone*), then turn on *USB debugging*.
   - Connect it by USB and tap **Allow** on the "Allow USB debugging?" prompt.
   - Press **Run** in Android Studio, or use the commands below.

7. **Check it worked.** The app should list every app from your app drawer. You can also see the printed list with:

   ```bash
   adb logcat -s AppLister
   ```

   If you only see a few system apps, the `<queries>` block is missing or in the wrong place.

## Build & install

```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Requires JDK 17 and the Android SDK (set `sdk.dir` in `local.properties` or `ANDROID_HOME`). Min SDK 24, target SDK 35.
