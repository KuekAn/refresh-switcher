package com.refreshswitcher;

import android.app.Activity;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import java.util.Locale;

import com.refreshswitcher.kit.DebugLog;
import com.refreshswitcher.kit.KitUi;

/** "Toast & updates" screen, opened from the bar added on top of the main screen. */
public class ExtrasActivity extends Activity {
    private LinearLayout root;
    private TextView updateStatus;
    private Button updateButton;
    private Updater.Release pending;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setTitle("Toast & updates");
        ScrollView sv = new ScrollView(this);
        sv.setFitsSystemWindows(true);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        root.setPadding(pad, pad, pad, pad);
        sv.addView(root);
        setContentView(sv);

        // --- Toast ---
        heading("Switch toast");
        Switch on = new Switch(this);
        on.setText("Show a toast when the refresh rate switches");
        on.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        on.setChecked(Extras.toastOn(this));
        root.addView(on);

        TextView timeLabel = text("");
        SeekBar time = new SeekBar(this);
        time.setMax((Extras.TOAST_MAX_MS - Extras.TOAST_MIN_MS) / Extras.TOAST_STEP_MS);
        time.setProgress((Extras.toastMs(this) - Extras.TOAST_MIN_MS) / Extras.TOAST_STEP_MS);
        root.addView(time);
        Button preview = button("Preview");

        Runnable refreshLabel = () -> timeLabel.setText(String.format(Locale.US,
                "Toast stays on screen for %.1f s", Extras.toastMs(this) / 1000f));
        refreshLabel.run();
        Runnable enable = () -> {
            boolean e = Extras.toastOn(this);
            time.setEnabled(e);
            preview.setEnabled(e);
            timeLabel.setAlpha(e ? 1f : 0.4f);
        };
        enable.run();

        on.setOnCheckedChangeListener((v, checked) -> {
            Extras.setToastOn(this, checked);
            enable.run();
        });
        time.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean user) {
                Extras.setToastMs(ExtrasActivity.this, Extras.TOAST_MIN_MS + p * Extras.TOAST_STEP_MS);
                refreshLabel.run();
            }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) {
                Glance.show(ExtrasActivity.this, "High refresh");
            }
        });
        preview.setOnClickListener(v -> Glance.show(this, "High refresh"));

        // --- Updates ---
        heading("Updates");
        text("Installed: " + Updater.installedName(this)
                + " (build " + Updater.installedCode(this) + ")");
        updateStatus = text("Updates come from github.com/KuekAn/refresh-switcher.");
        updateButton = button("Check for update");
        updateButton.setOnClickListener(v -> {
            if (pending != null) install(); else check();
        });
    }

    @Override
    public boolean onCreateOptionsMenu(android.view.Menu m) {
        KitUi.addMenu(m);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(android.view.MenuItem item) {
        return KitUi.onMenu(this, item) || super.onOptionsItemSelected(item);
    }

    private void check() {
        updateButton.setEnabled(false);
        updateStatus.setText("Checking...");
        new Thread(() -> {
            try {
                Updater.Release r = Updater.fetchLatest();
                runOnUiThread(() -> {
                    updateButton.setEnabled(true);
                    DebugLog.add(this, "update check: latest is " + r.versionName + " (build " + r.versionCode + ")");
                    if (r.versionCode > Updater.installedCode(this)) {
                        pending = r;
                        updateStatus.setText("Version " + r.versionName + " is available."
                                + (r.notes.isEmpty() ? "" : "\n" + r.notes));
                        updateButton.setText("Download and install " + r.versionName);
                    } else {
                        updateStatus.setText("You have the latest version.");
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    updateButton.setEnabled(true);
                    updateStatus.setText("Couldn't check: " + e.getMessage());
                    DebugLog.add(this, "update check failed: " + e);
                });
            }
        }, "update-check").start();
    }

    private void install() {
        Updater.Release r = pending;
        updateButton.setEnabled(false);
        updateStatus.setText("Downloading " + r.versionName + "...");
        new Thread(() -> {
            try {
                Updater.downloadAndInstall(getApplicationContext(), r);
                runOnUiThread(() -> updateStatus.setText(
                        "Installing... the app will close and restart by itself."));
            } catch (Exception e) {
                runOnUiThread(() -> {
                    updateButton.setEnabled(true);
                    updateStatus.setText("Update failed: " + e.getMessage());
                    DebugLog.add(this, "update failed: " + e);
                });
            }
        }, "update-install").start();
    }

    // --- tiny view helpers ---
    private void heading(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        t.setPadding(0, root.getChildCount() == 0 ? 0 : dp(28), 0, dp(8));
        root.addView(t);
    }

    private TextView text(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        t.setPadding(0, dp(10), 0, dp(4));
        root.addView(t);
        return t;
    }

    private Button button(String s) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        root.addView(b, lp);
        return b;
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }
}
