package local.botpatcher;

import java.io.File;
import java.io.IOException;

public final class ForwardProfileTest {
    private static void run(File file, long version, int split, boolean expected) throws Exception {
        try {
            ForwardProfile.sameContents(file, version, split);
            if (!expected) throw new AssertionError("accepted: " + file);
        } catch (IOException e) {
            if (expected) throw e;
        }
    }

    public static void main(String[] args) throws Exception {
        File baseline = new File(args[0]), fixtures = new File(args[1]);
        String[] names = {"com.chess", "config.arm64_v8a", "config.xxhdpi"};
        for (int i=0; i<3; i++) {
            run(new File(baseline,names[i]+".apk"),280171,i,true);
            run(new File(fixtures,"match"+i+".apk"),280172,i,true);
            run(new File(fixtures,"match"+i+".apk"),280173,i,false);
        }
        run(new File(fixtures,"dex.apk"),280172,0,false);
        for (String change : new String[]{"manifest", "storage", "omitted", "extra"})
            run(new File(fixtures,change+".apk"),280172,2,false);
        if (ForwardProfile.proposed(280171) || ForwardProfile.proposed(-1) || ForwardProfile.proposed(1L<<35)
                || !ForwardProfile.proposed(280172)) throw new AssertionError();
        System.out.println("Forward content gate: 3 official baseline splits, 3 simulated version increments, "
                + "3 version mismatches, and 5 changed archives passed.");
    }
}
