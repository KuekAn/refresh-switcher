package com.refreshswitcher;

import android.app.Activity;
import android.content.Intent;
import android.view.ActionMode;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.SearchEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

import com.refreshswitcher.kit.KitUi;

/**
 * Adds an overflow menu ("Toast & updates", "Show log") to the 1.0 main screen,
 * whose code is in the original dex and can't be edited. The action bar builds
 * its menu through the window callback, so wrapping that callback is enough.
 */
final class MenuHook implements Window.Callback {
    private static final int EXTRAS = 0x5e1;

    static void install(Activity a) {
        Window w = a.getWindow();
        if (w.getCallback() instanceof MenuHook) return;
        w.setCallback(new MenuHook(a, w.getCallback()));
        a.invalidateOptionsMenu();
    }

    private final Activity a;
    private final Window.Callback d;

    private MenuHook(Activity a, Window.Callback d) {
        this.a = a;
        this.d = d;
    }

    @Override
    public boolean onCreatePanelMenu(int featureId, Menu menu) {
        boolean r = d.onCreatePanelMenu(featureId, menu);
        if (featureId != Window.FEATURE_OPTIONS_PANEL) return r;
        menu.add(Menu.NONE, EXTRAS, 50, "Toast & updates").setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
        KitUi.addMenu(menu);
        return true;
    }

    @Override
    public boolean onMenuItemSelected(int featureId, MenuItem item) {
        if (item.getItemId() == EXTRAS) {
            a.startActivity(new Intent(a, ExtrasActivity.class));
            return true;
        }
        if (KitUi.onMenu(a, item)) return true;
        return d.onMenuItemSelected(featureId, item);
    }

    // --- everything else is passed through unchanged ---
    @Override public boolean dispatchKeyEvent(KeyEvent e) { return d.dispatchKeyEvent(e); }
    @Override public boolean dispatchKeyShortcutEvent(KeyEvent e) { return d.dispatchKeyShortcutEvent(e); }
    @Override public boolean dispatchTouchEvent(MotionEvent e) { return d.dispatchTouchEvent(e); }
    @Override public boolean dispatchTrackballEvent(MotionEvent e) { return d.dispatchTrackballEvent(e); }
    @Override public boolean dispatchGenericMotionEvent(MotionEvent e) { return d.dispatchGenericMotionEvent(e); }
    @Override public boolean dispatchPopulateAccessibilityEvent(AccessibilityEvent e) { return d.dispatchPopulateAccessibilityEvent(e); }
    @Override public View onCreatePanelView(int f) { return d.onCreatePanelView(f); }
    @Override public boolean onPreparePanel(int f, View v, Menu m) { return d.onPreparePanel(f, v, m); }
    @Override public boolean onMenuOpened(int f, Menu m) { return d.onMenuOpened(f, m); }
    @Override public void onWindowAttributesChanged(WindowManager.LayoutParams p) { d.onWindowAttributesChanged(p); }
    @Override public void onContentChanged() { d.onContentChanged(); }
    @Override public void onWindowFocusChanged(boolean h) { d.onWindowFocusChanged(h); }
    @Override public void onAttachedToWindow() { d.onAttachedToWindow(); }
    @Override public void onDetachedFromWindow() { d.onDetachedFromWindow(); }
    @Override public void onPanelClosed(int f, Menu m) { d.onPanelClosed(f, m); }
    @Override public boolean onSearchRequested() { return d.onSearchRequested(); }
    @Override public boolean onSearchRequested(SearchEvent e) { return d.onSearchRequested(e); }
    @Override public ActionMode onWindowStartingActionMode(ActionMode.Callback c) { return d.onWindowStartingActionMode(c); }
    @Override public ActionMode onWindowStartingActionMode(ActionMode.Callback c, int t) { return d.onWindowStartingActionMode(c, t); }
    @Override public void onActionModeStarted(ActionMode m) { d.onActionModeStarted(m); }
    @Override public void onActionModeFinished(ActionMode m) { d.onActionModeFinished(m); }
    @Override public void onPointerCaptureChanged(boolean c) { d.onPointerCaptureChanged(c); }
    @Override public void onProvideKeyboardShortcuts(java.util.List<android.view.KeyboardShortcutGroup> l, Menu m, int id) { d.onProvideKeyboardShortcuts(l, m, id); }
}
