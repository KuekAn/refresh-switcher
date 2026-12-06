package com.refreshswitcher;

import android.content.Context;
import android.content.SharedPreferences;

/** Settings added in 1.3. Kept apart from the 1.0 "refresh_switcher" prefs file. */
final class Extras {
    static final String UPDATE_URL =
            "https://raw.githubusercontent.com/KuekAn/refresh-switcher/main/release/latest.json";
    static final String RELEASE_BASE =
            "https://raw.githubusercontent.com/KuekAn/refresh-switcher/main/release/";

    static final int TOAST_MIN_MS = 300;
    static final int TOAST_MAX_MS = 3500;
    static final int TOAST_STEP_MS = 100;
    static final int TOAST_DEFAULT_MS = 700;

    private static final String FILE = "extras";
    private static final String KEY_TOAST_ON = "toast_on";
    private static final String KEY_TOAST_MS = "toast_ms";

    private Extras() { }

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    static boolean toastOn(Context c) { return p(c).getBoolean(KEY_TOAST_ON, true); }
    static void setToastOn(Context c, boolean on) { p(c).edit().putBoolean(KEY_TOAST_ON, on).apply(); }

    static int toastMs(Context c) {
        int ms = p(c).getInt(KEY_TOAST_MS, TOAST_DEFAULT_MS);
        return Math.max(TOAST_MIN_MS, Math.min(TOAST_MAX_MS, ms));
    }
    static void setToastMs(Context c, int ms) { p(c).edit().putInt(KEY_TOAST_MS, ms).apply(); }
}
