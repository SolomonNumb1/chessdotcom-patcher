package local.botpatcher;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/** Resolve bot and coach results before signing. Only a known speech mismatch is recoverable. */
final class AdaptiveFeatures {
    static final class UnsupportedSpeech extends IOException {
        UnsupportedSpeech(String reason) { super("adaptive speech incompatible: " + reason); }
    }

    interface Bots {
        Map<String, byte[]> prepare() throws Exception;
    }

    interface Coaches {
        boolean apply(Map<String, byte[]> entries) throws Exception;
    }

    final Map<String, byte[]> entries;
    final boolean speechOmitted;
    final boolean coachesApplied;

    private AdaptiveFeatures(Map<String, byte[]> entries, boolean speechOmitted, boolean coachesApplied) {
        this.entries = entries;
        this.speechOmitted = speechOmitted;
        this.coachesApplied = coachesApplied;
    }

    static AdaptiveFeatures prepare(Bots bots, boolean tryCoaches, Coaches coaches) throws Exception {
        Map<String, byte[]> entries;
        boolean speechOmitted = false;
        try {
            entries = bots.prepare();
        } catch (UnsupportedSpeech unavailable) {
            // A suppressed close failure is an I/O failure, not a feature mismatch.
            if (!tryCoaches || unavailable.getSuppressed().length != 0) throw unavailable;
            entries = new LinkedHashMap<>();
            speechOmitted = true;
        }

        boolean applied = false;
        if (tryCoaches) {
            // Transforms replace complete files; never publish writes from a declined coach step.
            Map<String, byte[]> staged = new LinkedHashMap<>(entries);
            applied = coaches.apply(staged);
            if (applied) entries = staged;
        }
        if (entries.isEmpty()) throw new IOException("no compatible coach or bot patch");
        return new AdaptiveFeatures(entries, speechOmitted, applied);
    }
}
