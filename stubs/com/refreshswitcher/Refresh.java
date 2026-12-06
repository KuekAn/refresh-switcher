package com.refreshswitcher;

import android.content.Context;

/**
 * Compile-time stub only. Never packaged: at runtime these calls link to the
 * real Refresh class in the original classes.dex. Signatures were taken from
 * dexdump of the 1.0 APK and must match exactly.
 */
final class Refresh {
    static int currentMode(Context c) { throw new RuntimeException("stub"); }
    static String modeName(int mode) { throw new RuntimeException("stub"); }
    static boolean serviceRunning(Context c) { throw new RuntimeException("stub"); }
    static boolean canWrite(Context c) { throw new RuntimeException("stub"); }
    static void scheduleWatchdog(Context c) { throw new RuntimeException("stub"); }
    static void repairServiceAsync(Context c, String reason, Runnable after) { throw new RuntimeException("stub"); }
}
