package local.botpatcher;
import android.app.PendingIntent;
import android.content.*;
import android.content.pm.*;
import android.os.Build;
import java.io.*;

final class LocalInstallSession {
    static final String STATE="local-install-v1", ACTION="local.botpatcher.LOCAL_INSTALL_RESULT";
    static boolean isPending(Context context,int id) {
        try {
            PackageInstaller.SessionInfo info=context.getPackageManager()
                    .getPackageInstaller().getSessionInfo(id);
            return info!=null && info.getSessionId()==id && info.isSealed()
                    && context.getPackageName().equals(info.getInstallerPackageName())
                    && OnDeviceBuilder.TARGET.equals(info.getAppPackageName());
        } catch(RuntimeException unavailable) {
            // Do not permanently lock the UI when an old session cannot be queried.
            return false;
        }
    }
    static void checkUpdate(String installed, long installedVersion, String signer, long version) throws IOException {
        if(!signer.equals(installed)) throw new IOException("installed signature conflict");
        if(installedVersion>version) throw new IOException("installed newer version");
    }
    static void start(Context context,OnDeviceBuilder.Prepared result) throws Exception {
        PackageManager manager=context.getPackageManager();
        if(!manager.canRequestPackageInstalls()) throw new IOException("installation permission");
        try {
            PackageInfo present=manager.getPackageInfo(OnDeviceBuilder.TARGET,
                    PackageManager.GET_SIGNING_CERTIFICATES);
            checkUpdate(OnDeviceBuilder.installedSigner(present), present.getLongVersionCode(),
                    result.signer, result.version);
        } catch(PackageManager.NameNotFoundException notInstalled) {}
        long size=0;
        for(int i=0;i<result.files.length;i++) {
            if(!result.hashes[i].equals(ApkRepacker.digest(result.files[i]))) throw new IOException("invalid output hash");
            size+=result.files[i].length();
        }
        SharedPreferences state=context.getSharedPreferences(STATE,Context.MODE_PRIVATE);
        PackageInstaller installer=manager.getPackageInstaller();
        PackageInstaller.SessionParams params=
                new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setAppPackageName(OnDeviceBuilder.TARGET);
        params.setSize(size);
        if(Build.VERSION.SDK_INT>=31) params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED);
        if(Build.VERSION.SDK_INT>=33) params.setPackageSource(PackageInstaller.PACKAGE_SOURCE_LOCAL_FILE);
        int id=installer.createSession(params);
        boolean committed=false;
        try(PackageInstaller.Session session=installer.openSession(id)) {
            byte[] buf=new byte[65536];
            for(int i=0;i<result.files.length;i++) {
                File f=result.files[i];
                try(InputStream input=new FileInputStream(f);
                    OutputStream out=session.openWrite(OnDeviceBuilder.SPLITS[i],0,f.length())) {
                    for(int n;(n=input.read(buf))!=-1;) out.write(buf,0,n);
                    session.fsync(out);
                }
            }
            Intent callback=new Intent(context,LocalInstallReceiver.class).setAction(ACTION);
            PendingIntent sink=PendingIntent.getBroadcast(context,id,callback,
                    PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT>=31?PendingIntent.FLAG_MUTABLE:0));
            if(!state.edit().putInt("session",id).putBoolean("partial",!result.omitted.isEmpty()).commit())
                throw new IOException("installation state");
            ExportFlow.awaitInstall(id);
            session.commit(sink.getIntentSender());
            committed=true;
        } finally {
            if(!committed) {
                try { installer.abandonSession(id); } catch(RuntimeException ignored) {}
                if(state.getInt("session",-1)==id) state.edit().remove("session").remove("partial").apply();
            }
        }
    }
}
