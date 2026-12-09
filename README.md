# Refresh Switcher

A small Android accessibility app for Honor/Huawei tablets (used on a MagicPad 2 and a MatePad 11). It sets the screen refresh rate (`Settings.Secure hw_screen_freq`: 0 Standard, 1 High, 2 Dynamic) to **High** while a chosen app (StarNote by default) is in front, and puts back your usual mode when you leave it.

**Install:** download the newest APK from [`release/`](release/). After that, the app can update itself: open it, open the ⋮ menu, tap **Toast & updates**, then **Check for update**.

## How this repo is put together

The original 1.0 source was lost, so later versions are built on top of the 1.0 APK without decompiling it:

| Path | What it is |
|---|---|
| `original/refreshswitcher-1.0.apk` | The 1.0 build. Its `classes.dex` (MainActivity, SwitcherService, Refresh, BootReceiver, WatchdogReceiver) is copied unchanged into every build. |
| `src/` | New code, compiled into `classes2.dex` (see below). |
| `stubs/` | Compile-only stubs of the 1.0 classes that the new code calls (`Refresh`, `MainActivity`). Their signatures must match the 1.0 dex. They are not packaged. |
| `AndroidManifest.xml`, `res/` | Manifest and resources reconstructed from 1.0, plus later additions. `stable-ids.txt` pins the resource IDs that the 1.0 dex expects. |
| `release/` | Released APKs, plus `latest.json`, which the in-app updater reads. |
| `keystore/rs.jks` | Signing key. **Not in this repo**; the owner keeps it locally. Builds must be signed with it, or they won't install over the existing app. |

### What the new code adds

- **Switch toast** (`KeepAliveService`, `Glance`): a brief "High refresh" / "Dynamic refresh" toast after each switch. It watches `hw_screen_freq` and waits 400 ms, so the High/Dynamic/High flicker during app launch shows only one toast. You can turn it off, and choose how long it stays up (0.3 to 3.5 s, default 0.7 s; Android's own shortest toast is about 2 s, so the app hides it early). A manual change in Settings also shows a toast.
- **Keep-alive** (`KeepAliveService`): a foreground service with a silent ongoing notification (channel "Keep running", which you can hide). Every 60 s it checks that the accessibility service is running and calls the existing 1.0 repair code if it isn't. If the service is stopped or the app is swiped away, it restarts itself about 3 s later.
- **⋮ menu on the 1.0 main screen** (`MenuHook`, `App`): the 1.0 screen can't be edited, so `App` wraps its window callback, which is how the action bar builds its menu. The menu has **Toast & updates** (`ExtrasActivity`) and **Show log**.
- **Show log** (shared kit in `src/com/refreshswitcher/kit/`, only its log screen is used here): keep-alive events, toasts, update checks, plus each entry of 1.0's own switch history, mirrored from its prefs. HONOR drops app lines from logcat, so the log is kept in the app's storage.
- **Updater** (`Updater`, `InstallReceiver`): fetches `release/latest.json` from this repo, downloads the APK, checks its SHA-256, and installs it with PackageInstaller. On Android 12+ an app updating itself usually needs no confirmation tap. It needs "Install unknown apps" allowed for Refresh Switcher; Android asks for it the first time.

1.0 already had a watchdog alarm, a boot/update receiver, auto-repair of the accessibility setting, and a battery-optimisation exemption prompt.

To change 1.0 behaviour itself (for example the switching logic or the main screen), the 1.0 classes would have to be decompiled and rewritten in `src/`. This repo doesn't include that.

## Build and release

You need JDK 17 and the Android SDK (platform 35, build-tools 35.0.0), laid out as `~/.androidtools/{jdk-17.0.20.1+1,sdk}`. To use a different location, set `ANDROID_TOOLS`. You also need `keystore/rs.jks`. Then, in Git Bash:

```bash
bash build.sh                                  # -> build/RefreshSwitcher-<version>.apk
adb install -r build/RefreshSwitcher-<version>.apk
```

To publish an update the app can find:

1. Bump `versionCode` and `versionName` in `AndroidManifest.xml`.
2. Run `bash release.sh "What changed"`. It builds, copies the APK into `release/` and rewrites `release/latest.json`.
3. Commit and push to `main`.

After a fresh install (not an update), grant the permissions again:

```bash
adb shell pm grant com.refreshswitcher android.permission.WRITE_SECURE_SETTINGS
adb shell dumpsys deviceidle whitelist +com.refreshswitcher
adb shell appops set com.refreshswitcher REQUEST_INSTALL_PACKAGES allow
# then turn on Settings > Accessibility > Refresh Switcher (or append
# com.refreshswitcher/com.refreshswitcher.SwitcherService to secure enabled_accessibility_services)
```

On Honor/Huawei, set App launch for this app to "Manage manually".
