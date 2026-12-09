package com.refreshswitcher;

import android.app.Activity;
import android.app.Application;
import android.content.SharedPreferences;
import android.os.Bundle;

import com.refreshswitcher.kit.DebugLog;
import com.refreshswitcher.kit.Kit;

/**
 * Runs whenever the process starts for any reason (accessibility bind, boot,
 * watchdog alarm, opening the app):
 *  - starts the keep-alive service,
 *  - adds the overflow menu to the 1.0 main screen (see MenuHook),
 *  - mirrors 1.0's own switch history into the shared debug log.
 */
public class App extends Application {
    /** Strong reference: SharedPreferences only keeps listeners weakly. */
    private static SharedPreferences.OnSharedPreferenceChangeListener mirror;

    @Override
    public void onCreate() {
        super.onCreate();
        Kit.configure("Refresh Switcher", SwitcherService.class, MainActivity.class);
        KeepAliveService.start(this);
        mirrorSwitchLog();
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override public void onActivityPostCreated(Activity a, Bundle b) {
                if (a instanceof MainActivity) MenuHook.install(a);
            }
            @Override public void onActivityCreated(Activity a, Bundle b) { }
            @Override public void onActivityStarted(Activity a) { }
            @Override public void onActivityResumed(Activity a) { }
            @Override public void onActivityPaused(Activity a) { }
            @Override public void onActivityStopped(Activity a) { }
            @Override public void onActivitySaveInstanceState(Activity a, Bundle b) { }
            @Override public void onActivityDestroyed(Activity a) { }
        });
    }

    /** 1.0 keeps its last 40 events newest-first in prefs "refresh_switcher", key "log". */
    private void mirrorSwitchLog() {
        SharedPreferences p = getSharedPreferences("refresh_switcher", MODE_PRIVATE);
        mirror = (sp, key) -> {
            if (!"log".equals(key)) return;
            String all = sp.getString("log", "");
            if (all.isEmpty()) return;
            String newest = all.split("\n", 2)[0];
            int cut = newest.indexOf("  ");   // drop 1.0's own timestamp
            DebugLog.add(this, "switch: " + (cut >= 0 ? newest.substring(cut + 2) : newest));
        };
        p.registerOnSharedPreferenceChangeListener(mirror);
    }
}
