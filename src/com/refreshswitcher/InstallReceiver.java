package com.refreshswitcher;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.widget.Toast;

/** Result of an update install session. On success the app is restarted by the system. */
public class InstallReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        int status = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            // Android wants a confirmation (or "install unknown apps" permission): show its screen.
            Intent confirm = i.getParcelableExtra(Intent.EXTRA_INTENT, Intent.class);
            if (confirm != null) {
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                c.startActivity(confirm);
            }
        } else if (status == PackageInstaller.STATUS_SUCCESS) {
            com.refreshswitcher.kit.DebugLog.add(c, "update installed");
        } else {
            String msg = i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
            com.refreshswitcher.kit.DebugLog.add(c, "update install failed: " + msg + " (status " + status + ")");
            Toast.makeText(c, "Update failed: " + (msg != null ? msg : "status " + status),
                    Toast.LENGTH_LONG).show();
        }
    }
}
