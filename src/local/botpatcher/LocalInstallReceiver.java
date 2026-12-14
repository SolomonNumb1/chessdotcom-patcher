package local.botpatcher;
import android.content.*;
import android.content.pm.PackageInstaller;
import android.os.Build;


public final class LocalInstallReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context app,Intent intent) {
        if(!LocalInstallSession.ACTION.equals(intent.getAction())) return;
        SharedPreferences prefs=app.getSharedPreferences(LocalInstallSession.STATE,Context.MODE_PRIVATE);
        int session=intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID,-1);
        if(!ExportFlow.acceptsInstall(session,prefs.getInt("session",-1))) return;
        int code=intent.getIntExtra(PackageInstaller.EXTRA_STATUS,PackageInstaller.STATUS_FAILURE);
        ExportFlow.Outcome message;
        if(code==PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirmation=Build.VERSION.SDK_INT>=33?intent.getParcelableExtra(Intent.EXTRA_INTENT,Intent.class)
                    :intent.getParcelableExtra(Intent.EXTRA_INTENT);
            if(confirmation!=null) {
                try { app.startActivity(confirmation.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return; }
                catch(RuntimeException ignored) {}
            }
            message=ExportFlow.Outcome.FAILED;
        } else if(code==PackageInstaller.STATUS_SUCCESS) {
            message=prefs.getBoolean("partial",!prefs.getBoolean("coaches",true))
                    ?ExportFlow.Outcome.PARTIAL:ExportFlow.Outcome.DONE;
        } else {
            message=code==PackageInstaller.STATUS_FAILURE_ABORTED?ExportFlow.Outcome.CANCELLED:ExportFlow.Outcome.FAILED;
        }
        prefs.edit().remove("session").remove("coaches").remove("partial").remove("result").putString("outcome",message.name()).apply();
        ExportFlow.finishInstall(message.id);
    }
}
