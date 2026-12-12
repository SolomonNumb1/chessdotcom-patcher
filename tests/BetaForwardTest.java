package local.botpatcher;

import java.io.File;
import java.io.IOException;

public final class BetaForwardTest {
    private static void run(File file, long version, int split, boolean expected) throws Exception {
        try {
            ForwardProfile.sameBetaContents(file, version, split);
            if (!expected) throw new AssertionError("accepted: " + file);
        } catch (IOException e) {
            if (expected) throw e;
        }
    }

    public static void main(String[] args) throws Exception {
        File baseline = new File(args[0]), fixtures = new File(args[1]);
        String[] names = {"com.chess", "config.arm64_v8a", "config.xxhdpi"};
        for (int i = 0; i < 3; i++) {
            run(new File(baseline, names[i] + "-280179.apk"), 280179, i, true);
            run(new File(fixtures, "match" + i + ".apk"), 280180, i, true);
            run(new File(fixtures, "match" + i + ".apk"), 280181, i, false);
        }
        run(new File(fixtures, "dex.apk"), 280180, 0, false);
        run(new File(fixtures, "manifest.apk"), 280180, 2, false);
        System.out.println("Exact beta and a simulated version-only repack accepted; changed DEX/manifest rejected.");
    }
}
