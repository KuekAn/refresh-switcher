package com.refreshswitcher;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.database.ContentObserver;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;

import com.refreshswitcher.kit.DebugLog;

/**
 * Foreground service that
 *  1. keeps the process at foreground priority so the system / Honor power
 *     manager is far less likely to kill it (and the accessibility service
 *     living in the same process),
 *  2. checks every minute that the accessibility service is still running and
 *     asks the existing repair code to re-enable it if not (independent of the
 *     inexact watchdog alarm, which Doze can delay),
 *  3. watches hw_screen_freq and shows a short toast whenever the refresh rate
 *     actually changes.
 */
public class KeepAliveService extends Service {
    private static final String TAG = "RefreshSwitcher";
    private static final String CHANNEL = "keepalive";
    private static final String KEY = "hw_screen_freq";
    private static final int NOTIF_ID = 42;
    private static final long CHECK_MS = 60_000L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private ContentObserver observer;
    private int lastMode = -1;

    static void start(Context ctx) {
        try {
            ctx.startForegroundService(new Intent(ctx, KeepAliveService.class));
        } catch (Exception e) {
            // Background-start restrictions; the watchdog alarm or next process start retries.
            DebugLog.add(ctx, "keep-alive start refused: " + e);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        goForeground();
        DebugLog.add(this, "keep-alive started");
        lastMode = readMode();
        observer = new ContentObserver(handler) {
            @Override
            public void onChange(boolean selfChange) {
                onModeMaybeChanged();
            }
        };
        getContentResolver().registerContentObserver(
                Settings.Secure.getUriFor(KEY), false, observer);
        handler.postDelayed(check, CHECK_MS);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        goForeground();
        return START_STICKY;
    }

    private void goForeground() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm.getNotificationChannel(CHANNEL) == null) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL, "Keep running", NotificationManager.IMPORTANCE_MIN);
            ch.setDescription("Keeps Refresh Switcher alive in the background. You can hide this channel.");
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }
        Intent open = new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_menu_rotate)
                .setContentTitle("Refresh Switcher is running")
                .setContentIntent(pi)
                .setOngoing(true)
                .setShowWhen(false)
                .build();
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(NOTIF_ID, n);
            }
        } catch (Exception e) {
            DebugLog.add(this, "startForeground failed: " + e);
        }
    }

    private int readMode() {
        return Settings.Secure.getInt(getContentResolver(), KEY, -1);
    }

    /** Debounced: launch animations can flip High/Dynamic/High within ~200 ms; only toast the settled rate. */
    private void onModeMaybeChanged() {
        handler.removeCallbacks(showToast);
        handler.postDelayed(showToast, 400L);
    }

    private final Runnable showToast = this::toastIfChanged;

    private void toastIfChanged() {
        int mode = readMode();
        if (mode == lastMode || mode < 0) return;
        lastMode = mode;
        String name;
        try {
            name = Refresh.modeName(mode);
        } catch (Throwable t) {
            name = String.valueOf(mode);
        }
        DebugLog.add(this, "refresh rate now " + name + (Extras.toastOn(this) ? " (toast shown)" : ""));
        if (Extras.toastOn(this)) Glance.show(this, name + " refresh");
    }

    private final Runnable check = new Runnable() {
        @Override
        public void run() {
            try {
                Refresh.scheduleWatchdog(KeepAliveService.this);
                if (!Refresh.serviceRunning(KeepAliveService.this)) {
                    DebugLog.add(KeepAliveService.this, "switcher service not running; asking 1.0 auto-repair");
                    Refresh.repairServiceAsync(KeepAliveService.this, "keep-alive check", () -> { });
                }
            } catch (Throwable t) {
                DebugLog.add(KeepAliveService.this, "keep-alive check failed: " + t);
            }
            handler.postDelayed(this, CHECK_MS);
        }
    };

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        scheduleRestart();
        super.onTaskRemoved(rootIntent);
    }

    @Override
    public void onDestroy() {
        DebugLog.add(this, "keep-alive stopped; restarting in 3 s");
        handler.removeCallbacks(check);
        handler.removeCallbacks(showToast);
        if (observer != null) getContentResolver().unregisterContentObserver(observer);
        scheduleRestart();
        super.onDestroy();
    }

    /** If we get stopped or the task is swiped away, come back shortly after. */
    private void scheduleRestart() {
        try {
            Intent i = new Intent(this, KeepAliveService.class);
            PendingIntent pi = PendingIntent.getForegroundService(this, 1, i,
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            AlarmManager am = getSystemService(AlarmManager.class);
            am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    SystemClock.elapsedRealtime() + 3_000L, pi);
        } catch (Exception e) {
            DebugLog.add(this, "restart schedule failed: " + e);
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
