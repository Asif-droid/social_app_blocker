# Social Block

A minimal Android app that lets you set a daily time limit per app and actually
stops that app from being used once the limit is hit — even if you tap its icon.

## How the blocking works

Android doesn't let a third-party app kill or "disable" another app. Instead,
this app uses an **Accessibility Service**, which is allowed to observe which
app is currently in the foreground. Here's the flow:

1. `BlockAccessibilityService` gets notified every time the foreground window changes.
2. If the newly-foregrounded app is on your limit list, it starts a 1-second
   ticking timer that adds to that app's "used today" counter (stored in SharedPreferences).
3. On every check, if that app's usage has reached its daily limit, the service
   immediately launches `BlockActivity` — a full-screen "time's up" screen — and
   sends the underlying app to the background. Net effect: the app opens for a
   split second and is instantly replaced by the block screen.
4. Usage counters reset automatically at midnight (by day-string comparison).

No overlay/"draw over other apps" permission is needed — this approach launches
its own activity on top rather than drawing over the target app.

## Project structure

```
app/src/main/java/com/example/socialblock/
  AppLimit.kt                 - simple data class (package, name, minutes/day)
  PrefsManager.kt              - SharedPreferences storage for limits + daily usage
  BlockAccessibilityService.kt - the core watcher/enforcer
  BlockActivity.kt             - full-screen "time's up" screen
  MainActivity.kt              - list of your configured apps + limits
  AppLimitAdapter.kt           - RecyclerView adapter for that list
  AddAppActivity.kt            - pick an installed app + set its minute limit
```

## Building it

### Option A: Android Studio (if you get access to it later)
1. Open this folder in Android Studio (Giraffe or newer recommended).
2. Let Gradle sync — it will pull in AndroidX/Material dependencies automatically.
3. Run on a device or emulator (minSdk 26 / Android 8.0+).

### Option B: No Android Studio — build in the cloud with GitHub Actions
This project includes `.github/workflows/build.yml`, which builds a debug APK
on GitHub's servers automatically. Steps:

1. Create a new **public or private** repo on github.com (any name, e.g. `social-block`).
2. Push this project into it:
   ```
   cd SocialBlock
   git init
   git add .
   git commit -m "Initial commit"
   git branch -M main
   git remote add origin https://github.com/<your-username>/social-block.git
   git push -u origin main
   ```
3. On GitHub, open the **Actions** tab of your repo — a "Build APK" workflow run
   will start automatically (takes ~3-5 minutes).
4. Once it finishes (green check), click into the run, scroll to **Artifacts**,
   and download `SocialBlock-debug-apk` — that's a zip containing `app-debug.apk`.
5. Transfer that APK to your Android phone (email it to yourself, Google Drive,
   USB, etc.), tap it, and allow "install from unknown sources" if prompted.

No local install of anything is required for this option — just a free GitHub account.

### Option C: Cloud dev environment (if you want to edit + rebuild repeatedly)
Gitpod (gitpod.io) or GitHub Codespaces both give you a full Linux terminal in
the browser, connected to your repo. From that terminal you can just run:
```
sdkmanager "platform-tools" "platforms;android-34" "build-tools;34.0.0"
gradle assembleDebug
```
This is heavier to set up than Option B but useful if you want a persistent
place to tweak code and rebuild without pushing to GitHub every time. Check
each platform's current free-tier limits before relying on it.

## Using it

1. Launch the app. It will prompt you to enable the Accessibility Service
   (Settings → Accessibility → Social Block → turn on). This is required —
   without it, no blocking happens.
2. Tap **+**, pick an app from your installed apps, and set a daily minute limit.
3. That's it. Once you've used that app for the limit you set, the next time
   you (or muscle memory) tap it open, you'll land on the block screen instead.

## Notes / things you may want to extend

- **Usage granularity**: currently ticks in 1-second increments only while the
  app is actually in the foreground, so background activity doesn't count against you.
- **Editing a limit**: tapping "Add" on an app you've already limited lets you
  update its minute value (it pre-fills the current value).
- **Removing a limit**: tap the trash icon next to an app in the main list.
- **Per-app icons**: not included to keep this minimal — easy to add via
  `packageManager.getApplicationIcon(packageName)` in the adapter if you want them.
- **Stronger enforcement**: some users additionally disable "recent apps" access
  to the blocked app or add a PIN-protected "cheat day" override — both are
  reasonable extensions of `BlockActivity`/`PrefsManager` if you want them later.
