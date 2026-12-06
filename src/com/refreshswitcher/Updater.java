package com.refreshswitcher;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;

/**
 * Manual updater. Reads release/latest.json from the public GitHub repo:
 * {"versionCode":4,"versionName":"1.3","apk":"RefreshSwitcher-1.3.apk","sha256":"...","notes":"..."}
 * Network calls block: run them off the main thread.
 */
final class Updater {
    static final class Release {
        int versionCode;
        String versionName, apk, sha256, notes;
    }

    private Updater() { }

    static long installedCode(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).getLongVersionCode();
        } catch (PackageManager.NameNotFoundException e) {
            return 0;
        }
    }

    static String installedName(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "?";
        }
    }

    static Release fetchLatest() throws Exception {
        // The query string sidesteps raw.githubusercontent's ~5 min cache.
        String body = new String(get(Extras.UPDATE_URL + "?t=" + System.currentTimeMillis()), "UTF-8");
        JSONObject j = new JSONObject(body);
        Release r = new Release();
        r.versionCode = j.getInt("versionCode");
        r.versionName = j.getString("versionName");
        r.apk = j.getString("apk");
        r.sha256 = j.getString("sha256").toLowerCase();
        r.notes = j.optString("notes", "");
        return r;
    }

    /** Downloads, checks the SHA-256, and hands the APK to PackageInstaller. */
    static void downloadAndInstall(Context c, Release r) throws Exception {
        File f = new File(c.getCacheDir(), "update.apk");
        byte[] data = get(Extras.RELEASE_BASE + r.apk + "?t=" + System.currentTimeMillis());
        String got = sha256(data);
        if (!got.equals(r.sha256)) {
            throw new Exception("Download is corrupt (checksum mismatch). Try again later.");
        }
        try (OutputStream o = new FileOutputStream(f)) { o.write(data); }

        PackageInstaller pi = c.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams sp =
                new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        sp.setAppPackageName(c.getPackageName());
        // Android 12+: an app updating itself may skip the confirm dialog.
        sp.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
        int id = pi.createSession(sp);
        try (PackageInstaller.Session s = pi.openSession(id)) {
            try (InputStream in = new FileInputStream(f);
                 OutputStream out = s.openWrite("base.apk", 0, f.length())) {
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                s.fsync(out);
            }
            Intent i = new Intent(c, InstallReceiver.class);
            PendingIntent p = PendingIntent.getBroadcast(c, id, i,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
            s.commit(p.getIntentSender());
        }
    }

    private static byte[] get(String url) throws Exception {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(15000);
        h.setReadTimeout(30000);
        h.setUseCaches(false);
        try {
            int code = h.getResponseCode();
            if (code != 200) throw new Exception("GitHub answered HTTP " + code);
            try (InputStream in = h.getInputStream()) {
                ByteArrayOutputStream b = new ByteArrayOutputStream();
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
                return b.toByteArray();
            }
        } finally {
            h.disconnect();
        }
    }

    private static String sha256(byte[] data) throws Exception {
        byte[] d = MessageDigest.getInstance("SHA-256").digest(data);
        StringBuilder sb = new StringBuilder();
        for (byte x : d) sb.append(String.format("%02x", x));
        return sb.toString();
    }
}
