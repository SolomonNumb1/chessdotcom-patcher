package local.botpatcher;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import java.security.MessageDigest;
import java.util.HexFormat;

public final class BetaDexRecipeProof {
    private static void negative(int length, String expected) throws Exception {
        Path path = Files.createTempFile("beta-slot-test-", ".zip");
        try {
            try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(path))) {
                if (length >= 0) {
                    zip.putNextEntry(new ZipEntry("classes3.dex"));
                    byte[] zeros = new byte[32768];
                    for (int n = length; n > 0; n -= zeros.length)
                        zip.write(zeros, 0, Math.min(zeros.length, n));
                    zip.closeEntry();
                }
            }
            try {
                BetaDexRecipe.rebuild(path.toFile());
                throw new AssertionError("Invalid input accepted: " + length);
            } catch (IOException error) {
                if (!expected.equals(error.getMessage())) throw error;
            }
        } finally {
            Files.deleteIfExists(path);
        }
    }

    public static void main(String[] args) throws Exception {
        negative(-1, "Invalid stock classes3.dex");
        negative(128, "Invalid stock classes3.dex");
        negative(12_967_592, "Unexpected 280179 classes3.dex hash");
        System.out.println("PASS: missing, wrong length and wrong SHA rejected");
        if (args.length == 0) return;
        byte[] result = BetaDexRecipe.rebuild(new File(args[0]));
        String digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(result));
        if (result.length != 12_956_544 ||
                !digest.equals("18a7590a77038a6e642e6627960a88136d4632fd7c21e8c483f799c0edf8b918"))
            throw new AssertionError(digest);
        System.out.println("PASS: " + result.length + " bytes; " + digest);
    }
}
