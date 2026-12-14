package local.botpatcher;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** An ordinary changed layout is recoverable; missing/unreadable data is not. */
public final class ForwardProfileIoTest {
    private static void fatal(File[] files, boolean beta) throws Exception {
        try {
            ForwardProfile.matches(files, 280180, beta);
            throw new AssertionError("I/O failure was treated as a different profile");
        } catch (IOException expected) {
            // Expected: no adaptive retry.
        }
    }

    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("profile-io-");
        Path valid = dir.resolve("different.apk");
        Path corrupt = dir.resolve("unfinished.apk");
        try {
            try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(valid))) {
                zip.putNextEntry(new ZipEntry("AndroidManifest.xml"));
                zip.write(new byte[]{1, 2, 3});
                zip.closeEntry();
            }
            Files.write(corrupt, new byte[]{1, 2, 3});
            File other = valid.toFile();
            for (boolean beta : new boolean[]{true, false}) {
                if (ForwardProfile.matches(new File[]{other, other, other}, 280180, beta))
                    throw new AssertionError("unknown layout accepted as a pinned match");
                fatal(new File[]{dir.resolve("missing.apk").toFile(), other, other}, beta);
                fatal(new File[]{corrupt.toFile(), other, other}, beta);
                fatal(new File[]{other, other}, beta);
            }
            if (args.length == 2) {
                for (int i = 0; i < 2; i++) {
                    File[] actual = {new File(args[i], "com.chess.apk"),
                            new File(args[i], "config.arm64_v8a.apk"),
                            new File(args[i], "config.xxhdpi.apk")};
                    if (!ForwardProfile.matches(actual, i == 0 ? 280171 : 280179, i == 1))
                        throw new AssertionError("exact stock fingerprint was rejected");
                }
            }
            System.out.println("ForwardProfileIoTest OK");
        } finally {
            Files.deleteIfExists(corrupt);
            Files.deleteIfExists(valid);
            Files.deleteIfExists(dir);
        }
    }
}
