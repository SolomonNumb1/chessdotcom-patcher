package local.botpatcher;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

public final class AdaptiveFeaturesTest {
    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }

    private static Map<String, byte[]> unsupported() throws IOException {
        throw new AdaptiveFeatures.UnsupportedSpeech("missing speech/store");
    }

    private static boolean unexpected(Map<String, byte[]> ignored) {
        throw new AssertionError("unexpected coach step");
    }

    private static void fatal(Throwable failure) throws Exception {
        try {
            AdaptiveFeatures.prepare(() -> {
                if (failure instanceof Error) throw (Error) failure;
                throw (Exception) failure;
            }, true, AdaptiveFeaturesTest::unexpected);
            throw new AssertionError("non-structural failure accepted");
        } catch (Exception | Error actual) {
            if (actual != failure) throw new AssertionError("failure changed", actual);
        }
    }

    public static void main(String[] args) throws Exception {
        AdaptiveFeatures ok = AdaptiveFeatures.prepare(AdaptiveFeaturesTest::unsupported, true, entries -> {
            check(entries.isEmpty(), "speech assets leaked into coach-only output");
            entries.put("assets/local-coach/v1/profiles.json", new byte[]{1});
            return true;
        });
        check(ok.speechOmitted && ok.coachesApplied && ok.entries.size() == 1, "missing partial result");

        try {
            AdaptiveFeatures.prepare(AdaptiveFeaturesTest::unsupported, false, AdaptiveFeaturesTest::unexpected);
            throw new AssertionError("unrequested coach enabled");
        } catch (AdaptiveFeatures.UnsupportedSpeech expected) {
            check(expected.getMessage().contains("adaptive speech"), "speech-only error");
        }
        try {
            AdaptiveFeatures.prepare(AdaptiveFeaturesTest::unsupported, true, entries -> {
                entries.put("classes12.dex", new byte[]{2});
                return false;
            });
            throw new AssertionError("partial writes counted as success");
        } catch (IOException expected) {
            check("no compatible coach or bot patch".equals(expected.getMessage()), "no compatible features");
        }
        try {
            AdaptiveFeatures.prepare(LinkedHashMap::new, true, entries -> true);
            throw new AssertionError("empty output allowed");
        } catch (IOException expected) {
            check("no compatible coach or bot patch".equals(expected.getMessage()), "empty result");
        }

        Map<String, byte[]> bots = new LinkedHashMap<>();
        byte[] current = {7};
        bots.put("classes12.dex", current);
        AdaptiveFeatures declined = AdaptiveFeatures.prepare(() -> bots, true, entries -> {
            entries.put("classes12.dex", new byte[]{3});
            return false;
        });
        check(!declined.speechOmitted && !declined.coachesApplied
                && declined.entries.get("classes12.dex") == current, "lost original on coach failure");
        AdaptiveFeatures combined = AdaptiveFeatures.prepare(() -> bots, true, entries -> {
            check(entries.get("classes12.dex") == current, "coach did not see the prior bot result");
            entries.put("classes13.dex", new byte[]{4});
            return true;
        });
        check(!combined.speechOmitted && combined.coachesApplied && combined.entries.size() == 2
                && bots.size() == 1, "combined output");
        AdaptiveFeatures alone = AdaptiveFeatures.prepare(() -> bots, false, AdaptiveFeaturesTest::unexpected);
        check(!alone.coachesApplied && !alone.speechOmitted && alone.entries.size() == 1, "bots only");

        // The two pinned bot-only paths must preserve their actual output map without
        // asking for a coach transform, even with multiple nonempty DEX slots.
        for (String[] slots : new String[][]{
                {"classes2.dex", "classes4.dex", "classes5.dex", "classes10.dex", "classes11.dex"},
                {"classes3.dex", "classes4.dex", "classes9.dex"}}) {
            Map<String,byte[]> pinned = new LinkedHashMap<>();
            for (String slot : slots) pinned.put(slot, new byte[]{7});
            pinned.put("assets/patcher-selection/v1/custom-slots.tsv", new byte[]{1});
            AdaptiveFeatures result = AdaptiveFeatures.prepare(() -> pinned, false, AdaptiveFeaturesTest::unexpected);
            check(!result.coachesApplied && !result.speechOmitted && result.entries == pinned, "bot-only profile");
        }

        fatal(new IOException("adaptive speech incompatible: missing speech/store"));
        fatal(new IOException("unrecognized overlay"));
        fatal(new OutOfMemoryError("probe"));
        fatal(new LinkageError("probe"));
        fatal(new IllegalArgumentException("probe"));
        AdaptiveFeatures.UnsupportedSpeech badClose = new AdaptiveFeatures.UnsupportedSpeech("missing method");
        badClose.addSuppressed(new IOException("close"));
        fatal(badClose);
        IOException media = new IOException("coach audio incompatible");
        try {
            AdaptiveFeatures.prepare(AdaptiveFeaturesTest::unsupported, true, entries -> { throw media; });
            throw new AssertionError("coach failure lost");
        } catch (IOException expected) {
            check(expected == media, "coach error changed");
        }
        System.out.println("AdaptiveFeaturesTest OK");
    }
}
