package local.botpatcher;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Arrays;
import java.util.Base64;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.ZipFile;

public final class BetaSlot4RecipeProof {
    private static void negative(int length, String expected) throws Exception {
        Path path = Files.createTempFile("beta-slot-test-", ".zip");
        try {
            try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(path))) {
                if (length >= 0) {
                    zip.putNextEntry(new ZipEntry("classes4.dex"));
                    byte[] zeros = new byte[32768];
                    for (int n = length; n > 0; n -= zeros.length)
                        zip.write(zeros, 0, Math.min(zeros.length, n));
                    zip.closeEntry();
                }
            }
            try {
                BetaSlot4Recipe.rebuild(path.toFile());
                throw new AssertionError("Invalid input accepted: " + length);
            } catch (IOException error) {
                if (!expected.equals(error.getMessage())) throw error;
            }
        } finally {
            Files.deleteIfExists(path);
        }
    }

    // Optional second argument is the audited original BETADEX1 archive, not needed at runtime.
    private static void derive(File base, String profile, byte[] result) throws Exception {
        byte[] expected;
        try (ZipFile zip = new ZipFile(profile)) {
            expected = zip.getInputStream(zip.getEntry(BetaSlot4Recipe.NAME)).readAllBytes();
        }
        if (!Arrays.equals(expected, result)) throw new AssertionError("not byte-identical");
        ByteBuffer old = ByteBuffer.wrap(BetaSlot4Recipe.write(base)).order(ByteOrder.LITTLE_ENDIAN);
        ByteBuffer target = ByteBuffer.wrap(expected).order(ByteOrder.LITTLE_ENDIAN);
        int[] refs = BetaSlot4Recipe.references(old);
        int[] from = BetaSlot4Recipe.offsets(old, refs);
        int[] to = BetaSlot4Recipe.offsets(target, refs);
        byte[] delta = new byte[from.length];
        for (int ref : refs) {
            int before = Arrays.binarySearch(from, old.getInt(ref));
            int after = Arrays.binarySearch(to, target.getInt(ref));
            if (Math.abs(before - after) > 3) throw new AssertionError("unexpected displacement");
            delta[after] = (byte)(before - after);
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DeflaterOutputStream zip = new DeflaterOutputStream(bytes)) { zip.write(delta); }
        System.out.println("ORDER = " + Base64.getEncoder().encodeToString(bytes.toByteArray()));
    }

    public static void main(String[] args) throws Exception {
        negative(-1, "Invalid stock classes4.dex");
        negative(128, "Invalid stock classes4.dex");
        negative(12_253_024, "Unexpected 280179 classes4.dex hash");
        System.out.println("PASS: missing, wrong length and wrong SHA rejected");
        if (args.length == 0) return;
        byte[] result = BetaSlot4Recipe.rebuild(new File(args[0]));
        String digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(result));
        if (result.length != 12_217_292 ||
                !digest.equals("4beca72d2c6fa212e1dea77bae2b7541b2236f23af16c9276d73071013c6dcb4"))
            throw new AssertionError(digest);
        if (args.length > 1) derive(new File(args[0]), args[1], result);
        System.out.println("PASS: " + result.length + " bytes; " + digest);
    }
}
