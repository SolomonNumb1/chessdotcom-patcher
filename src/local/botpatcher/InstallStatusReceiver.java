package local.botpatcher;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.os.Build;

public final class InstallStatusReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context ctx, Intent source) {
        if (!"local.botpatcher.preview.INSTALL_RESULT".equals(source.getAction())) return;
        int session = source.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1);
        int expected =
                ctx.getSharedPreferences("install-state", Context.MODE_PRIVATE)
                        .getInt("session", -2);
        if (session < 0 || session != expected) return;
        int status =
                source.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent ui =
                    Build.VERSION.SDK_INT >= 33
                            ? source.getParcelableExtra(Intent.EXTRA_INTENT, Intent.class)
                            : source.getParcelableExtra(Intent.EXTRA_INTENT);
            if (ui != null) {
                try {
                    ctx.startActivity(ui.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                } catch (RuntimeException ignored) {
                    ctx.getSharedPreferences("install-state", Context.MODE_PRIVATE)
                            .edit()
                            .putInt("status", PackageInstaller.STATUS_FAILURE)
                            .apply();
                }
            } else {
                ctx.getSharedPreferences("install-state", Context.MODE_PRIVATE)
                        .edit()
                        .putInt("status", PackageInstaller.STATUS_FAILURE)
                        .apply();
            }
        } else
            ctx.getSharedPreferences("install-state", Context.MODE_PRIVATE)
                    .edit()
                    .putInt("status", status)
                    .apply();
    }
}
