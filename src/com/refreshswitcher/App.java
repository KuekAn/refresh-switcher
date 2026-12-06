package com.refreshswitcher;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;

/**
 * Runs whenever the process starts for any reason (accessibility bind, boot,
 * watchdog alarm, opening the app) and makes sure the keep-alive service is up.
 * Also adds a "Toast & updates" bar on top of the 1.0 main screen, whose code
 * lives in the original dex and can't be edited.
 */
public class App extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        KeepAliveService.start(this);
        registerActivityLifecycleCallbacks(new Callbacks() {
            @Override
            public void onActivityPostCreated(Activity a, Bundle b) {
                if (a instanceof MainActivity) addExtrasBar(a);
            }
        });
    }

    /**
     * MainActivity sets a ScrollView as its content and re-renders only the
     * LinearLayout inside it, so wrapping the ScrollView is stable across renders.
     */
    private static void addExtrasBar(Activity a) {
        ViewGroup content = a.findViewById(android.R.id.content);
        if (content == null || content.getChildCount() != 1) return;
        View main = content.getChildAt(0);
        content.removeView(main);

        LinearLayout wrap = new LinearLayout(a);
        wrap.setOrientation(LinearLayout.VERTICAL);

        float d = a.getResources().getDisplayMetrics().density;
        LinearLayout bar = new LinearLayout(a);
        bar.setGravity(Gravity.END);
        bar.setPadding((int) (16 * d), (int) (8 * d), (int) (16 * d), 0);
        Button b = new Button(a);
        b.setText("Toast & updates");
        b.setAllCaps(false);
        b.setOnClickListener(v -> a.startActivity(new Intent(a, ExtrasActivity.class)));
        bar.addView(b);

        wrap.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        wrap.addView(main, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        content.addView(wrap, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    /** Empty defaults so the anonymous class above stays short. */
    private abstract static class Callbacks implements ActivityLifecycleCallbacks {
        @Override public void onActivityCreated(Activity a, Bundle b) { }
        @Override public void onActivityStarted(Activity a) { }
        @Override public void onActivityResumed(Activity a) { }
        @Override public void onActivityPaused(Activity a) { }
        @Override public void onActivityStopped(Activity a) { }
        @Override public void onActivitySaveInstanceState(Activity a, Bundle b) { }
        @Override public void onActivityDestroyed(Activity a) { }
    }
}
