package local.botpatcher;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import java.security.MessageDigest;
import java.util.HexFormat;

public final class MainDexRecipeProof {
    private static void negative(int length, String expected) throws Exception {
        Path path = Files.createTempFile("beta-slot-test-", ".zip");
        try {
            try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(path))) {
                if (length >= 0) {
                    zip.putNextEntry(new ZipEntry("classes2.dex"));
                    byte[] zeros = new byte[32768];
                    for (int n = length; n > 0; n -= zeros.length)
                        zip.write(zeros, 0, Math.min(zeros.length, n));
                    zip.closeEntry();
                }
            }
            try {
                MainDexRecipe.rebuild(path.toFile());
                throw new AssertionError("Invalid input accepted: " + length);
            } catch (IOException error) {
                if (!expected.equals(error.getMessage())) throw error;
            }
        } finally {
            Files.deleteIfExists(path);
        }
    }

    public static void main(String[] args) throws Exception {
        negative(-1, "Invalid stock classes2.dex");
        negative(128, "Invalid stock classes2.dex");
        negative(10_214_984, "Unexpected 280171 classes2.dex hash");
        System.out.println("PASS: missing, wrong length and wrong SHA rejected");
        if (args.length == 0) return;
        byte[] result = MainDexRecipe.rebuild(new File(args[0]));
        String digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(result));
        if (result.length != 10_212_664 ||
                !digest.equals("b630cb4d45df77a054835fef4630b9a7412aca9d2a2b4a31d613e53c4faa3add"))
            throw new AssertionError(digest);
        System.out.println("PASS: " + result.length + " bytes; " + digest);
    }
}
