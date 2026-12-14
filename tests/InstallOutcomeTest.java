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
        ExportFlow.InstallOwner owner=new ExportFlow.InstallOwner();
        if(!owner.accepts(11,11,false) || owner.accepts(-1,-1,false)
                || owner.accepts(11,11,true) || owner.accepts(11,12,false))
            throw new AssertionError("cold start / stale callback");
        owner.bind(12);
        if(!owner.accepts(12,12,true) || owner.accepts(11,11,true)
                || owner.accepts(12,13,true)) throw new AssertionError("different install operation");
        owner.reset();
        if(owner.accepts(12,12,true)) throw new AssertionError("stale callback during export");
        for(SelectorActivity.SourceStep step:SelectorActivity.SourceStep.values()) {
            if(SelectorActivity.SourceStep.restore(true,step.name())!=step
                    || SelectorActivity.SourceStep.restore(false,step.name())!=SelectorActivity.SourceStep.NONE)
                throw new AssertionError("source prompt state lost");
        }
        if(SelectorActivity.SourceStep.restore(true,null)!=SelectorActivity.SourceStep.CHOOSE
                || SelectorActivity.SourceStep.restore(true,"obsolete")!=SelectorActivity.SourceStep.CHOOSE)
            throw new AssertionError("must not assume permission or install on restore");
        System.out.println("Update compatibility, session ownership, source prompt and stable outcome codes passed.");
    }
}
