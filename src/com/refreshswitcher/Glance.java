package com.refreshswitcher;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

/** A toast that stays up only for the user-set time (Android's shortest is ~2 s). */
final class Glance {
    private static final Handler H = new Handler(Looper.getMainLooper());
    private static Toast toast;
    private static final Runnable HIDE = () -> { if (toast != null) toast.cancel(); };

    private Glance() { }

    /** Call on the main thread. */
    static void show(Context c, String text) {
        int ms = Extras.toastMs(c);
        H.removeCallbacks(HIDE);
        if (toast != null) toast.cancel();
        toast = Toast.makeText(c.getApplicationContext(), text,
                ms > 2000 ? Toast.LENGTH_LONG : Toast.LENGTH_SHORT);
        toast.show();
        H.postDelayed(HIDE, ms);
    }
}
