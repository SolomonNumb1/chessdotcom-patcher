package local.botpatcher;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;

/** Exercise the Android implementation on the JVM against a verified private base. */
public final class RuntimeSlot9Test {
    private static final String SHA = "eaf939eab7fddd59e410ac5e3ccbb7ceef235a49d3aa91804bf318cc74abb34b";
    private static final int SIZE = 654168;

    private static void reject(File apk, byte[] helpers, int size, String sha, String reason) throws Exception {
        try {
            BetaSlot9Recipe.rebuild(apk, helpers, size, sha);
            throw new AssertionError("Invalid input accepted: " + reason);
        } catch (IOException expected) {
            if (!expected.getMessage().contains(reason)) throw expected;
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 2) throw new IllegalArgumentException("base.apk beta9-helpers.dex");
        File apk = new File(args[0]);
        byte[] helpers = Files.readAllBytes(Path.of(args[1]));
        byte[] output = BetaSlot9Recipe.rebuild(apk, helpers, SIZE, SHA);
        String actual = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(output));
        if (output.length != SIZE || !SHA.equals(actual)) throw new AssertionError(actual);
        reject(apk, output, SIZE, SHA, "Invalid 280179 helper");
        reject(apk, helpers, SIZE - 1, SHA, "size");
        reject(apk, helpers, SIZE, "0".repeat(64), "hash");
        reject(apk, new byte[2_000_001], SIZE, SHA, "manifest");
        reject(apk, helpers, 3_000_001, SHA, "manifest");
        System.out.println("PASS: exact 280179 slot 9, rejected mixed helpers, size, hash and both bounds");
    }
}
