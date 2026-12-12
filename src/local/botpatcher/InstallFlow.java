package local.botpatcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.provider.Settings;
import java.io.*;
import java.util.Set;
import local.botpatcher.preview.R;

final class InstallFlow {
    static final int REMOVE = 52, SOURCE_SETTINGS = 53;
    private static final String ACTION = "local.botpatcher.preview.INSTALL_RESULT";

    interface Listener {
        void state(int res, boolean busy);
    }

    private final Activity host;
    private final Listener listener;
    private OnDeviceBuilder.Prepared saved;
    private int staged = -1;
    private boolean running;
    private boolean recoveryVisible;
    private static final java.util.concurrent.atomic.AtomicBoolean BUILD_LOCK =
            new java.util.concurrent.atomic.AtomicBoolean();

    InstallFlow(Activity host, Listener listener) {
        this.host = host;
        this.listener = listener;
        staged = prefs().getInt("awaitingRemoval", -1);
    }

    private SharedPreferences prefs() {
        return host.getSharedPreferences("install-state", Activity.MODE_PRIVATE);
    }

    private boolean live() {
        return !host.isFinishing() && !host.isDestroyed();
    }

    void prepare(Set<String> local, Set<String> translations) {
        if (running
                || staged >= 0
                || prefs().contains("awaitingRemoval")
                || prefs().contains("session")) return;
        if (!host.getPackageManager().canRequestPackageInstalls()) {
            new AlertDialog.Builder(host)
                    .setTitle(R.string.enable_installs)
                    .setMessage(R.string.enable_installs_detail)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(
                            android.R.string.ok,
                            (d, w) -> {
                                Intent setting =
                                        new Intent(
                                                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                                Uri.parse("package:" + host.getPackageName()));
                                try {
                                    host.startActivityForResult(setting, SOURCE_SETTINGS);
                                } catch (RuntimeException e) {
                                    listener.state(R.string.enable_installs, false);
                                }
                            })
                    .show();
            return;
        }
        if (!BUILD_LOCK.compareAndSet(false, true)) return;
        running = true;
        listener.state(R.string.build_preparing, true);
        new Thread(
                        () -> {
                            try {
                                if (saved != null) OnDeviceBuilder.eraseBuild(saved.dir);
                                saved =
                                        new OnDeviceBuilder(host)
                                                .build(
                                                        local,
                                                        translations,
                                                        n ->
                                                                host.runOnUiThread(
                                                                        () -> {
                                                                            if (live())
                                                                                listener.state(
                                                                                        n == 1
                                                                                                ? R
                                                                                                        .string
                                                                                                        .build_preparing
                                                                                                : R
                                                                                                        .string
                                                                                                        .build_signing,
                                                                                        true);
                                                                        }));
                                host.runOnUiThread(
                                        () -> {
                                            if (live()) confirm();
                                            else cancel();
                                        });
                            } catch (Exception | LinkageError ex) {
                                host.runOnUiThread(
                                        () -> {
                                            running = false;
                                            BUILD_LOCK.set(false);
                                            if (live()) {
                                                String why = ex.getMessage();
                                                int msg =
                                                        why != null && why.contains("adaptive speech low memory")
                                                                ? R.string.adaptive_memory
                                                                : why != null && why.contains("adaptive speech no stock selection")
                                                                ? R.string.adaptive_select
                                                                : why != null && why.contains("adaptive speech")
                                                                ? R.string.adaptive_unavailable
                                                                : why != null && why.contains("incompatible content fingerprint")
                                                                ? R.string.changed_components
                                                                : why != null && why.contains("free space")
                                                                ? R.string.no_space
                                                                : why != null
                                                                                && (why.contains(
                                                                                                "fingerprint")
                                                                                        || why
                                                                                                .contains(
                                                                                                        "clean 280171")
                                                                                        || why
                                                                                                .contains(
                                                                                                        "stock split")
                                                                                        || why
                                                                                                .contains(
                                                                                                        "unsupported build")
                                                                                        || why
                                                                                                .contains(
                                                                                                        "signature"))
                                                                        ? R.string
                                                                                .build_stock_required
                                                                        : R.string.build_failed;
                                                listener.state(msg, false);
                                            }
                                        });
                            }
                        },
                        "prepare-signed-apk")
                .start();
    }

    private void confirm() {
        try {
            PackageInfo app = OnDeviceBuilder.installed(host);
            if (app == null || app.getLongVersionCode() != saved.version
                    || app.lastUpdateTime != saved.installedStamp)
                throw new IOException();
            String current = OnDeviceBuilder.installedSigner(app);
            if (!saved.signer.equals(current)
                    && !OnDeviceBuilder.VENDOR.equals(current)) throw new IOException();
            boolean remove = current != null && !current.equals(saved.signer);
            String detail = host.getString(remove ? R.string.erase_detail : R.string.install_ready_detail);
            if (saved.speechOnly)
                detail = host.getString(R.string.adaptive_detail, saved.translated) + "\n\n" + detail;
            else if (saved.beta)
                detail = host.getString(R.string.beta_profile_detail) + "\n\n" + detail;
            new AlertDialog.Builder(host)
                    .setTitle(remove ? R.string.erase_title : R.string.install_ready)
                    .setMessage(detail)
                    .setNegativeButton(android.R.string.cancel, (d, w) -> cancel())
                    .setOnCancelListener(d -> cancel())
                    .setPositiveButton(
                            remove ? R.string.erase_and_install : R.string.install,
                            (d, w) -> stageAndContinue(remove, current))
                    .show();
        } catch (Exception ex) {
            cancel();
            listener.state(R.string.build_stock_required, false);
        }
    }

    private void stageAndContinue(boolean remove, String seen) {
        OnDeviceBuilder.Prepared candidate = saved;
        listener.state(R.string.build_install_staging, true);
        new Thread(
                        () -> {
                            int id = -1;
                            PackageInstaller pi = host.getPackageManager().getPackageInstaller();
                            try {
                                if (!host.getPackageManager().canRequestPackageInstalls())
                                    throw new IOException();
                                long bytes = 0;
                                for (int i = 0; i < candidate.files.length; i++) {
                                    File f = candidate.files[i];
                                    bytes += f.length();
                                    if (!candidate.hashes[i].equals(ApkRepacker.digest(f)))
                                        throw new IOException();
                                }
                                PackageInstaller.SessionParams params =
                                        new PackageInstaller.SessionParams(
                                                PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                                params.setAppPackageName(OnDeviceBuilder.TARGET);
                                params.setSize(bytes);
                                id = pi.createSession(params);
                                try (PackageInstaller.Session session = pi.openSession(id)) {
                                    byte[] buf = new byte[65536];
                                    for (int i = 0; i < candidate.files.length; i++) {
                                        File f = candidate.files[i];
                                        try (InputStream s = new FileInputStream(f);
                                                OutputStream d =
                                                        session.openWrite(
                                                                OnDeviceBuilder.SPLITS[i],
                                                                0,
                                                                f.length())) {
                                            for (int n; (n = s.read(buf)) != -1; )
                                                if (n > 0) d.write(buf, 0, n);
                                            session.fsync(d);
                                        }
                                    }
                                }
                                final int sessionId = id;
                                host.runOnUiThread(() -> afterStage(sessionId, remove, seen));
                            } catch (Exception | LinkageError e) {
                                if (id >= 0)
                                    try {
                                        pi.abandonSession(id);
                                    } catch (RuntimeException ignored) {
                                    }
                                host.runOnUiThread(
                                        () -> {
                                            cancel();
                                            if (live())
                                                listener.state(R.string.install_failed, false);
                                        });
                            }
                        },
                        "stage-patch-install")
                .start();
    }

    private void afterStage(int session, boolean remove, String seen) {
        staged = session;
        if (!live()) {
            cancel();
            return;
        }
        try {
            PackageInfo x = OnDeviceBuilder.installed(host);
            String current = x == null ? null : OnDeviceBuilder.installedSigner(x);
            if (!java.util.Objects.equals(seen, current)
                    || x == null || x.getLongVersionCode() != saved.version
                    || x.lastUpdateTime != saved.installedStamp
                    || !host.getPackageManager().canRequestPackageInstalls())
                throw new IOException();
            if (remove) {
                if (!prefs().edit().putInt("awaitingRemoval", staged).putLong("targetVersion", saved.version).commit())
                    throw new IOException();
                Intent system =
                        new Intent(
                                Intent.ACTION_UNINSTALL_PACKAGE,
                                Uri.parse("package:" + OnDeviceBuilder.TARGET));
                system.putExtra(Intent.EXTRA_RETURN_RESULT, true);
                host.startActivityForResult(system, REMOVE);
            } else commit();
        } catch (Exception e) {
            cancel();
            if (live()) listener.state(R.string.install_failed, false);
        }
    }

    boolean result(int request, int result) {
        if (request == SOURCE_SETTINGS) {
            listener.state(R.string.enable_installs_return, false);
            return true;
        }
        if (request != REMOVE) return false;
        if (!prefs().contains("awaitingRemoval")) return true;
        try {
            if (staged < 0) staged = prefs().getInt("awaitingRemoval", -1);
            if (result != Activity.RESULT_OK
                    || OnDeviceBuilder.installed(host) != null
                    || staged < 0) {
                cancel();
                listener.state(R.string.install_cancelled, false);
                return true;
            }
            commit();
        } catch (Exception ignored) {
            cancel();
            listener.state(R.string.install_failed, false);
        }
        return true;
    }

    private void commit() throws Exception {
        if (staged < 0) throw new IOException();
        PackageInstaller pi = host.getPackageManager().getPackageInstaller();
        Intent ret = new Intent(host, InstallStatusReceiver.class).setAction(ACTION);
        PendingIntent sender =
                PendingIntent.getBroadcast(
                        host,
                        staged,
                        ret,
                        PendingIntent.FLAG_UPDATE_CURRENT
                                | (android.os.Build.VERSION.SDK_INT >= 31
                                        ? PendingIntent.FLAG_MUTABLE
                                        : 0));
        if (!prefs().edit()
                .putInt("session", staged)
                .putLong("targetVersion", saved == null ? prefs().getLong("targetVersion", Compatibility.VERSION) : saved.version)
                .remove("awaitingRemoval")
                .remove("status")
                .commit()) throw new IOException();
        try (PackageInstaller.Session session = pi.openSession(staged)) {
            session.commit(sender.getIntentSender());
        }
        staged = -1;
        BUILD_LOCK.set(false);
        running = true;
        listener.state(R.string.install_requested, true);
    }

    void showResult() {
        int status = prefs().getInt("status", Integer.MIN_VALUE);
        if (status == Integer.MIN_VALUE) return;
        prefs().edit().remove("status").remove("session").apply();
        staged = -1;
        running = false;
        if (saved != null) {
            OnDeviceBuilder.eraseBuild(saved.dir);
            saved = null;
        }
        listener.state(
                status == PackageInstaller.STATUS_SUCCESS
                        ? R.string.install_done
                        : R.string.install_failed,
                false);
    }

    void reconcile() {
        showResult();
        if (!live() || recoveryVisible) return;
        int awaiting = prefs().getInt("awaitingRemoval", -1),
                committed = prefs().getInt("session", -1);
        if (awaiting < 0 && committed < 0) return;
        try {
            PackageInstaller pi = host.getPackageManager().getPackageInstaller();
            PackageInfo app = OnDeviceBuilder.installed(host);
            int id = committed >= 0 ? committed : awaiting;
            PackageInstaller.SessionInfo info = pi.getSessionInfo(id);
            if (info == null || !OnDeviceBuilder.TARGET.equals(info.getAppPackageName())) {
                staged = -1;
                running = false;
                BUILD_LOCK.set(false);
                prefs().edit().remove("awaitingRemoval").remove("session").remove("targetVersion").apply();
                if (saved != null) {
                    OnDeviceBuilder.eraseBuild(saved.dir);
                    saved = null;
                }
                listener.state(
                        committed >= 0 ? R.string.install_unverified : R.string.install_cancelled,
                        false);
                return;
            }
            if (committed >= 0) {
                listener.state(R.string.install_requested, true);
                return;
            }
            if (running) return;
            staged = awaiting;
            listener.state(R.string.build_install_staging, true);
            recoveryVisible = true;
            AlertDialog.Builder recovery =
                    new AlertDialog.Builder(host)
                            .setTitle(R.string.install_recover_title)
                            .setMessage(
                                    app == null
                                            ? R.string.install_recover_missing
                                            : R.string.install_recover_present)
                            .setNegativeButton(android.R.string.cancel, (d, w) -> cancel())
                            .setOnCancelListener(d -> cancel())
                            .setOnDismissListener(d -> recoveryVisible = false);
            if (app == null)
                recovery.setPositiveButton(
                        R.string.install,
                        (d, w) -> {
                            try {
                                if (OnDeviceBuilder.installed(host) != null
                                        || !host.getPackageManager().canRequestPackageInstalls())
                                    throw new IOException();
                                commit();
                            } catch (Exception e) {
                                cancel();
                                listener.state(R.string.install_failed, false);
                            }
                        });
            recovery.show();
        } catch (Exception e) {
            listener.state(R.string.install_failed, true);
        }
    }

    private void cancel() {
        if (staged >= 0)
            try {
                host.getPackageManager().getPackageInstaller().abandonSession(staged);
            } catch (RuntimeException ignored) {
            }
        if (staged >= 0 && prefs().getInt("session", -1) == staged)
            prefs().edit().remove("session").remove("status").apply();
        prefs().edit().remove("awaitingRemoval").apply();
        staged = -1;
        running = false;
        BUILD_LOCK.set(false);
        if (saved != null) {
            OnDeviceBuilder.eraseBuild(saved.dir);
            saved = null;
        }
        if (live()) listener.state(R.string.install_cancelled, false);
    }
}
