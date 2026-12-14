package local.botpatcher;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.util.regex.Pattern;

/** Process-lifetime barrier shared by the picker and build worker in this single-process app. */
final class BuildStaging {
    private static final Pattern DIR = Pattern.compile("own-build-[0-9]{1,20}");
    private static final Pattern FILE = Pattern.compile(
            "source[.]xapk|(?:com[.]chess|config[.]arm64_v8a|config[.]xxhdpi|unsigned-[0-2])[.]apk"
            + "|speech-only-[0-9]{1,20}[.]dex");
    private volatile boolean started;

    boolean started() { return started; }

    // Only the first call scans. A concurrent build waits for the entire scan before it can
    // allocate files. Later observes (including rotations during a picker) never rescan.
    synchronized void recover(File filesDir) {
        if (started) return;
        started = true;
        try {
            File[] candidates = filesDir.listFiles();
            if (candidates == null) return;
            for (File dir : candidates) {
                if (!DIR.matcher(dir.getName()).matches()) continue;
                try {
                    removeRecognized(dir);
                } catch (IOException | SecurityException ignored) {
                    // A partially reclaimed directory can be retried on the next cold start.
                }
            }
        } catch (SecurityException ignored) {
            // A cleanup error must not prevent a new build.
        }
    }

    private static void removeRecognized(File dir) throws IOException {
        if (!Files.isDirectory(dir.toPath(), LinkOption.NOFOLLOW_LINKS)) return;
        File[] entries = dir.listFiles();
        if (entries == null) return;
        // Never follow links, recurse, touch a document URI, or delete an unknown file.
        for (File entry : entries) {
            if (!FILE.matcher(entry.getName()).matches()
                    || !Files.isRegularFile(entry.toPath(), LinkOption.NOFOLLOW_LINKS)) return;
        }
        for (File entry : entries) Files.deleteIfExists(entry.toPath());
        Files.deleteIfExists(dir.toPath());
    }
}
