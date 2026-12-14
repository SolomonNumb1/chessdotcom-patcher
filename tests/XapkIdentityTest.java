package local.botpatcher;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.zip.ZipOutputStream;

/** Android build tools only; optionally pass directories of private, extracted originals. */
public final class XapkIdentityTest {
    private static final String TARGET = "com.chess";
    private static final String ARM = "config.arm64_v8a";
    private static final String DPI = "config.xxhdpi";
    private static final int VERSION = 280180; // Not an exact-profile build.

    private static File apk(Path dir, String pkg, int version, String split, int major) throws Exception {
        String sdk = System.getenv("ANDROID_SDK_ROOT");
        if (sdk == null || sdk.isEmpty()) sdk = System.getenv("ANDROID_HOME");
        if (sdk == null || sdk.isEmpty()) throw new IllegalStateException("Set ANDROID_SDK_ROOT");
        String binary = File.separatorChar == '\\' ? "aapt2.exe" : "aapt2";
        Path aapt = Paths.get(sdk, "build-tools", "36.0.0", binary);
        Path android = Paths.get(sdk, "platforms", "android-36", "android.jar");
        String xml = "<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\""
                + " package=\"" + pkg + "\" android:versionCode=\"" + version + "\""
                + (major == 0 ? "" : " android:versionCodeMajor=\"" + major + "\"")
                + (split == null ? "" : " split=\"" + split + "\"") + "><application/></manifest>";
        Path manifest = dir.resolve("AndroidManifest.xml");
        Files.write(manifest, xml.getBytes(StandardCharsets.UTF_8));
        File out = Files.createTempFile(dir, "part-", ".apk").toFile();
        int status = new ProcessBuilder(aapt.toString(), "link", "-I", android.toString(),
                "--manifest", manifest.toString(), "-o", out.getPath()).inheritIO().start().waitFor();
        if (status != 0) throw new AssertionError("aapt2 failed");
        return out;
    }

    private static void reject(File[] files, int slot, File replacement) throws Exception {
        File[] invalid = files.clone();
        invalid[slot] = replacement;
        try {
            XapkIdentity.verify(invalid, TARGET, VERSION);
            throw new AssertionError("unexpected identity accepted at slot " + slot);
        } catch (IOException expected) {
            if (!"xapk split identity mismatch".equals(expected.getMessage())) throw expected;
        }
    }

    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("xapk-identities-");
        try {
            File[] files = {apk(dir, TARGET, VERSION, null, 0), apk(dir, TARGET, VERSION, ARM, 0),
                    apk(dir, TARGET, VERSION, DPI, 0)};
            XapkIdentity.verify(files, TARGET, VERSION);
            reject(files, 0, files[1]);
            reject(files, 1, files[0]);
            reject(files, 2, files[1]);
            reject(files, 1, files[2]);
            reject(files, 0, apk(dir, "org.example", VERSION, null, 0));
            reject(files, 1, apk(dir, "org.example", VERSION, ARM, 0));
            reject(files, 2, apk(dir, TARGET, VERSION - 1, DPI, 0));
            reject(files, 1, apk(dir, TARGET, VERSION, ARM, 1));
            File empty = dir.resolve("empty.apk").toFile();
            try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(empty.toPath()))) { }
            reject(files, 2, empty);
            System.out.println("XapkIdentityTest: generated set accepted, 9 bad identities rejected");
        } finally {
            try (java.nio.file.DirectoryStream<Path> entries = Files.newDirectoryStream(dir)) {
                for (Path child : entries) Files.delete(child);
            }
            Files.delete(dir);
        }
        if (args.length == 0) return;
        if (args.length != 2) throw new IllegalArgumentException("Expected 280171 and 280179 directories");
        File[][] originals = new File[2][];
        for (int i = 0; i < 2; i++) {
            originals[i] = new File[]{new File(args[i], "com.chess.apk"),
                    new File(args[i], ARM + ".apk"), new File(args[i], DPI + ".apk")};
            XapkIdentity.verify(originals[i], TARGET, i == 0 ? 280171 : 280179);
        }
        for (int slot = 1; slot < 3; slot++) {
            File[] mixed = originals[1].clone();
            mixed[slot] = originals[0][slot];
            try {
                XapkIdentity.verify(mixed, TARGET, 280179);
                throw new AssertionError("mixed versions accepted at slot " + slot);
            } catch (IOException expected) {
                if (!"xapk split identity mismatch".equals(expected.getMessage())) throw expected;
            }
        }
        System.out.println("280171 + 280179 accepted; mixed original ARM and density splits rejected");
    }
}
