package local.botpatcher;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class BetaProfileTest {
    private static File[] files(String dir, String suffix) {
        File root = new File(dir);
        return new File[] {new File(root, "com.chess" + suffix + ".apk"),
            new File(root, "config.arm64_v8a" + suffix + ".apk"),
            new File(root, "config.xxhdpi" + suffix + ".apk")};
    }

    private static void must(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    private static void put(ZipOutputStream zip, String name, byte[] bytes) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(bytes);
        zip.closeEntry();
    }

    private static void rejects(int failure, String base) throws Exception {
        byte[] fixture = new byte[112];
        System.arraycopy("dex\n039\0".getBytes(StandardCharsets.US_ASCII), 0, fixture, 0, 8);
        String h = ApkRepacker.digest(fixture);
        String head = "BETADEX1\t280179\t" + (failure == 2 ? "0".repeat(64) : base) + "\n";
        String manifest = head + "classes4.dex\t112\t" + h + "\nclasses9.dex\t112\t" + h + "\n";
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            put(zip, "profile.tsv", manifest.getBytes(StandardCharsets.US_ASCII));
            put(zip, "classes4.dex", fixture);
            if (failure == 0) fixture[111] = 1;
            put(zip, "classes9.dex", fixture);
            if (failure == 1) put(zip, "assets/spurious", new byte[1]);
        }
        try {
            BetaProfile.replacements(new ByteArrayInputStream(out.toByteArray()));
            throw new AssertionError("invalid candidate passed " + failure);
        } catch (IOException expected) {
            must(expected.getMessage().equals("invalid exact beta profile"));
        }
    }

    public static void main(String[] args) throws Exception {
        File[] beta = files(args[0], "-280179");
        must(BetaProfile.matches(280179, beta));
        must(!BetaProfile.matches(280171, beta));
        File[] mix = Arrays.copyOf(beta, beta.length);
        mix[1] = mix[2];
        must(!BetaProfile.matches(280179, mix));
        String digest = ApkRepacker.digest(beta[0]);
        for (int i = 0; i < 3; i++) rejects(i, digest);
        if (args.length > 1)
            must(BetaProfile.replacements(new FileInputStream(args[1])).keySet().contains("classes9.dex"));
        System.out.println("Exact 280179 stock accepted; wrong version, mixed splits and malformed payloads rejected.");
    }
}
