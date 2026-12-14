package local.botpatcher;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/** Tests all three recipes from the built patcher against the verified original base. */
public final class BetaSlot9BundleProof {
    private static byte[] read(ZipFile apk, String name, int maximum) throws Exception {
        ZipEntry entry = apk.getEntry("assets/" + name);
        if (entry == null || entry.getSize() < 1 || entry.getSize() > maximum)
            throw new AssertionError("Invalid asset " + name);
        try (InputStream input = apk.getInputStream(entry)) {
            return input.readAllBytes();
        }
    }

    private static void must(boolean condition, String reason) {
        if (!condition) throw new AssertionError(reason);
    }

    public static void main(String[] args) throws Exception {
        File base = new File(args[0]);
        must(ApkRepacker.digest(base).equals(
                "7748bea89f6fa9facfd7eef144d5d3636305ecebaa6da7eee0d4ca76cf153224"),
                "Expected original 280179 base APK");
        try (ZipFile apk = new ZipFile(args[1])) {
            byte[] profile = read(apk, BetaProfile.ASSET, 100_000);
            byte[] helper = read(apk, "beta9-helpers.dex", 2_000_000);
            String receipt = new String(read(apk, "registry-280179.sha256", 64),
                    StandardCharsets.US_ASCII);
            try {
                BetaProfile.replacements(new ByteArrayInputStream(profile), base);
                throw new AssertionError("Accepted recipe profile without its slot9 provider");
            } catch (IOException expected) {
                must("invalid exact beta profile".equals(expected.getMessage()),
                        "Unexpected rejection: " + expected);
            }
            // Unexpected embedded code must be rejected before invoking any slot9 builder.
            ByteArrayOutputStream corrupt = new ByteArrayOutputStream();
            try (ZipInputStream old = new ZipInputStream(new ByteArrayInputStream(profile));
                 ZipOutputStream next = new ZipOutputStream(corrupt)) {
                must(old.getNextEntry().getName().equals("profile.tsv"), "Missing manifest");
                next.putNextEntry(new ZipEntry("profile.tsv"));
                old.transferTo(next);
                next.closeEntry();
                next.putNextEntry(new ZipEntry("classes9.dex"));
                next.write(0);
                next.closeEntry();
            }
            try {
                BetaProfile.replacements(new ByteArrayInputStream(corrupt.toByteArray()), base,
                        (stock, size, hash) -> { throw new AssertionError("Unexpected provider call"); });
                throw new AssertionError("Accepted an embedded DEX in a recipe-only profile");
            } catch (IOException expected) {
                must("invalid exact beta profile".equals(expected.getMessage()),
                        "Unexpected rejection: " + expected);
            }
            int[] calls = {0};
            Map<String, byte[]> built = BetaProfile.replacements(new ByteArrayInputStream(profile), base,
                    (stock, size, hash) -> {
                        calls[0]++;
                        must(stock.equals(base) && hash.equals(receipt), "Wrong recipe contract");
                        return BetaSlot9Recipe.rebuild(stock, helper, size, hash);
                    });
            must(calls[0] == 1, "Wrong provider call count");
            must(Arrays.equals(built.keySet().toArray(), new String[] {
                    BetaDexRecipe.NAME, BetaSlot4Recipe.NAME, "classes9.dex"}), "Wrong output inventory");
            must(BetaDexRecipe.SHA.equals(ApkRepacker.digest(built.get(BetaDexRecipe.NAME))),
                    "Wrong classes3");
            must(BetaSlot4Recipe.SHA.equals(ApkRepacker.digest(built.get(BetaSlot4Recipe.NAME))),
                    "Wrong classes4");
            must(receipt.equals(ApkRepacker.digest(built.get("classes9.dex"))), "Wrong classes9");
            System.out.println("Exact 280179 compact profile: " + built.keySet() + "; classes9 " + receipt);
        }
    }
}
