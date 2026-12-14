package local.botpatcher;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import local.botpatcher.preview.R;
import java.io.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

final class ExportFlow {
    interface Listener {
        void state(int resource, boolean running);
    }
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private static final AtomicBoolean RUNNING=new AtomicBoolean();
    private static final BuildStaging STAGING=new BuildStaging();
    // A cold-start broadcast can arrive before any Activity. Once a new job starts,
    // a previous installer callback must never release that job's RUNNING flag.
    static final class InstallOwner {
        private volatile int waiting = -1;
        void bind(int id) { waiting=id; }
        void reset() { waiting=-1; }
        boolean accepts(int id,int persisted,boolean running) {
            return id>=0 && id==persisted && (!running || id==waiting);
        }
    }
    private static final InstallOwner INSTALL = new InstallOwner();
    static void awaitInstall(int id) { INSTALL.bind(id); }
    static boolean acceptsInstall(int id,int persisted) {
        return INSTALL.accepts(id,persisted,RUNNING.get());
    }
    private static Listener listener;
    private static int status;
    private ExportFlow() {}
    static void observe(Context context,Listener now) {
        Context app=context.getApplicationContext();
        if(!STAGING.started()) {
            new Thread(() -> STAGING.recover(app.getFilesDir()), "recover-chess-staging").start();
        }
        listener=now;
        if(status==0 && !RUNNING.get()) {
            android.content.SharedPreferences prefs=app.getSharedPreferences(
                    LocalInstallSession.STATE,Context.MODE_PRIVATE);
            int saved=prefs.getInt("session",-1);
            if(saved>=0 && LocalInstallSession.isPending(app,saved)) {
                INSTALL.bind(saved);
                RUNNING.set(true);
                status=R.string.install_requested;
            } else {
                status=Outcome.read(prefs.getString("outcome",""));
            }
        }
        if(status!=0) listener.state(status,RUNNING.get());
    }
    static void forget(Listener old) {
        if(listener==old) listener=null;
    }
    private static void publish(int state, boolean running) {
        status=state;
        if(listener!=null) listener.state(state,running);
    }
    static void finishInstall(int message) { INSTALL.reset(); RUNNING.set(false); publish(message,false); }
    enum Outcome {
        FAILED(R.string.install_failed), DONE(R.string.install_done),
        CANCELLED(R.string.install_cancelled), PARTIAL(R.string.patch_installed_partial);
        final int id;
        Outcome(int id) { this.id=id; }
        static int read(String code) {
            for(Outcome o:values()) if(o.name().equals(code)) return o.id;
            return 0;
        }
    }

    // Staged files stay private until the user accepts any omissions and chooses a destination.
    // These fields are accessed only from the main thread.
    private static OnDeviceBuilder.Prepared pending;
    private static boolean exporting, approved, choosing;
    private static Uri original;
    static boolean ready() { return pending!=null && !choosing; }
    static boolean forExport() { return exporting; }
    static String warning(Context c) {
        if(pending==null || approved || pending.omitted.isEmpty()) return null;
        StringBuilder text=new StringBuilder(c.getString(R.string.patch_partial_details,pending.version));
        for(OnDeviceBuilder.Omitted reason:pending.omitted) {
            int id;
            switch(reason) {
                case LOCAL: id=R.string.patch_missing_local; break;
                case CUSTOM: id=R.string.patch_missing_custom; break;
                case SPEECH: id=R.string.patch_missing_speech; break;
                case SETUP: id=R.string.patch_missing_setup; break;
                case GALLERY: id=R.string.patch_missing_gallery; break;
                default: id=R.string.patch_missing_coaches;
            }
            text.append("\n• ").append(c.getString(id));
        }
        return text.toString();
    }
    static void approve(Context c) {
        if(!ready()) return;
        approved=true;
        if(exporting) choosing=true;
        else deliver(c,null);
    }
    static void cancel(boolean error) {
        if(pending==null) return;
        File dir=pending.dir;
        pending=null;
        original=null;
        choosing=false;
        OnDeviceBuilder.eraseBuild(dir);
        finishInstall(error?R.string.export_xapk_failed:
                exporting?R.string.patch_export_cancelled:R.string.install_cancelled);
    }
    private static int failure(Throwable ex,boolean export) {
        android.util.Log.w("XapkExport","Could not complete selected XAPK",ex);
        String why=String.valueOf(ex.getMessage());
        if("installed signature conflict".equals(why)) return R.string.patch_bad_signer;
        if("installed newer version".equals(why)) return R.string.patch_newer;
        if(ex instanceof java.util.zip.ZipException || why.contains("xapk")) return R.string.xapk_invalid;
        if(why.contains("free space")) return R.string.no_space;
        if(why.contains("fingerprint")||why.contains("signature")||why.contains("stock split")
                ||why.contains("unsupported build")) return R.string.build_stock_required;
        if(why.contains("coach audio incompatible")) return R.string.coach_editor_voice_incompatible;
        if(why.contains("no compatible coach or bot patch")) return R.string.coach_no_compatible_patch;
        if(why.contains("adaptive speech")) return R.string.adaptive_unavailable;
        return export?R.string.export_xapk_failed:R.string.install_failed;
    }
    static void start(Context context, Uri input, boolean export,
                      Set<String> bots, Set<String> translations) {
        if(!RUNNING.compareAndSet(false,true)) return;
        Context app=context.getApplicationContext();
        INSTALL.reset();
        // This runs on the same main thread as the receiver. Invalidate any obsolete
        // persisted ID before a fresh preparation or export can accept a callback.
        app.getSharedPreferences(LocalInstallSession.STATE,Context.MODE_PRIVATE).edit()
                .remove("session").remove("partial").remove("coaches")
                .remove("result").remove("outcome").apply();
        publish(R.string.build_preparing,true);
        new Thread(() -> {
            try {
                // Also join recovery if the user picks a source immediately on startup.
                STAGING.recover(app.getFilesDir());
                OnDeviceBuilder.Prepared built=new OnDeviceBuilder(app).build(input,bots,translations,
                        step -> MAIN.post(() -> publish(step==1?R.string.build_preparing:R.string.build_signing,true)));
                MAIN.post(() -> {
                    exporting=export; approved=false; choosing=false; pending=built; original=input;
                    if(!export && built.omitted.isEmpty()) approve(app);
                    else publish(R.string.patch_ready,true);
                });
            } catch(Exception | LinkageError | OutOfMemoryError ex) {
                int message=failure(ex,export);
                MAIN.post(() -> finishInstall(message));
            }
        },"prepare-chess-xapk").start();
    }
    static void save(Context c,Uri output) {
        if(pending==null || !choosing) {
            if(output!=null && !RUNNING.get()) finishInstall(R.string.patch_export_incomplete);
            return;
        }
        if(output==null || output.equals(original)) { cancel(output!=null); return; }
        deliver(c,output);
    }
    private static void deliver(Context c,Uri output) {
        OnDeviceBuilder.Prepared result=pending;
        Context app=c.getApplicationContext();
        pending=null; choosing=false; original=null;
        publish(output==null?R.string.install_requested:R.string.export_xapk_writing,true);
        new Thread(() -> {
            int message=R.string.install_failed;
            boolean awaitingSystem=false;
            try {
                if(output==null) {
                    LocalInstallSession.start(app,result);
                    awaitingSystem=true;
                } else {
                    try(OutputStream sink=app.getContentResolver().openOutputStream(output,"wt")) {
                        XapkWriter.write(sink,result.files,result.hashes,result.version,result.versionName);
                    }
                    message=result.omitted.isEmpty()?R.string.export_xapk_done:R.string.patch_export_partial;
                }
            } catch(Exception | LinkageError | OutOfMemoryError ex) {
                message=failure(ex,output!=null);
                if(output!=null) {
                    // Only ACTION_CREATE_DOCUMENT results are passed here, never a picked source.
                    boolean removed=false;
                    try { removed=android.provider.DocumentsContract.deleteDocument(app.getContentResolver(),output); }
                    catch(Exception ignored) {}
                    message=removed?R.string.export_xapk_failed:R.string.patch_export_incomplete;
                }
            } finally {
                OnDeviceBuilder.eraseBuild(result.dir);
                int terminal=message;
                if(!awaitingSystem) MAIN.post(() -> finishInstall(terminal));
            }
        },"deliver-chess-xapk").start();
    }
}
