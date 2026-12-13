package local.botpatcher;
import java.io.IOException;
import local.botpatcher.preview.R;

public final class InstallOutcomeTest {
    private static void reject(String signer,long version,String expected) throws Exception {
        try {
            LocalInstallSession.checkUpdate(signer,version,"local",280179);
            throw new AssertionError("accepted incompatible update");
        } catch(IOException e) {
            if(!expected.equals(e.getMessage())) throw e;
        }
    }
    public static void main(String[] args) throws Exception {
        LocalInstallSession.checkUpdate("local",280171,"local",280179);
        LocalInstallSession.checkUpdate("local",280179,"local",280179);
        reject("other",280179,"installed signature conflict");
        reject("local",280180,"installed newer version");
        if(ExportFlow.Outcome.read("FAILED")!=R.string.install_failed ||
                ExportFlow.Outcome.read("DONE")!=R.string.install_done ||
                ExportFlow.Outcome.read("PARTIAL")!=R.string.patch_installed_partial ||
                ExportFlow.Outcome.read("CANCELLED")!=R.string.install_cancelled ||
                ExportFlow.Outcome.read("0x7f0200c7")!=0)
            throw new AssertionError("unstable persisted outcome");
        System.out.println("Update compatibility and stable outcome codes passed.");
    }
}
