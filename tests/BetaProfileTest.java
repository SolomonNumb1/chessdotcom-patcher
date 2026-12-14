package local.botpatcher;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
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

    private static void rejectRecipe(File stock, String base, int failure) throws Exception {
        byte[] fixture = new byte[112];
        System.arraycopy("dex\n039\0".getBytes(StandardCharsets.US_ASCII), 0, fixture, 0, 8);
        String h = ApkRepacker.digest(fixture);
        String recipe = "classes3.dex\t" + BetaDexRecipe.SIZE + "\t" + BetaDexRecipe.SHA + "\n";
        String four = "classes4.dex\t112\t" + h + "\n";
        String nine = "classes9.dex\t112\t" + h + "\n";
        String rows;
        switch (failure) {
            case 0: rows = four + nine; break;
            case 1: rows = four + recipe + nine; break;
            case 2: rows = recipe.replace(BetaDexRecipe.SHA, h) + four + nine; break;
            case 3: rows = recipe.replace(String.valueOf(BetaDexRecipe.SIZE), "112") + four + nine; break;
            case 4: rows = recipe + four + nine + nine; break;
            default: rows = recipe + four + nine;
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            put(zip, "profile.tsv", ("BETADEX2\t280179\t" + base + "\n" + rows)
                    .getBytes(StandardCharsets.US_ASCII));
            if (failure == 6) put(zip, "classes3.dex", fixture);
            if (failure != 7) put(zip, "classes4.dex", fixture);
            put(zip, "classes9.dex", fixture);
            if (failure == 8) put(zip, "classes3.dex", fixture);
        }
        try {
            ByteArrayInputStream in = new ByteArrayInputStream(out.toByteArray());
            if (failure == 5) BetaProfile.replacements(in);
            else BetaProfile.replacements(in, stock);
            throw new AssertionError("invalid recipe accepted " + failure);
        } catch (IOException expected) {
            must("invalid exact beta profile".equals(expected.getMessage()));
        }
    }

    private static void rejectSecondRecipe(File stock, String base, int failure) throws Exception {
        String three = BetaDexRecipe.NAME + "\t" + BetaDexRecipe.SIZE + "\t" + BetaDexRecipe.SHA + "\n";
        String four = BetaSlot4Recipe.NAME + "\t" + BetaSlot4Recipe.SIZE + "\t" + BetaSlot4Recipe.SHA + "\n";
        if (failure == 1) four = four.replace(BetaSlot4Recipe.SHA, "f".repeat(64));
        if (failure == 2) four = four.replace(String.valueOf(BetaSlot4Recipe.SIZE), "112");
        String nine = "classes9.dex\t112\t" + "0".repeat(64) + "\n";
        String rows = failure == 3 ? four + three + nine : three + four + nine;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            put(zip, "profile.tsv", ("BETADEX3\t280179\t" + base + "\n" + rows)
                    .getBytes(StandardCharsets.US_ASCII));
        }
        try {
            BetaProfile.replacements(new ByteArrayInputStream(out.toByteArray()), failure == 0 ? null : stock);
            throw new AssertionError("invalid second recipe accepted " + failure);
        } catch (IOException expected) {
            must("invalid exact beta profile".equals(expected.getMessage()));
        }
    }

    public static void main(String[] args) throws Exception {
        File[] beta = files(args[0], "-280179");
        if (!beta[0].isFile()) beta = files(args[0], "");
        must(BetaProfile.matches(280179, beta));
        must(!BetaProfile.matches(280171, beta));
        File[] mix = Arrays.copyOf(beta, beta.length);
        mix[1] = mix[2];
        must(!BetaProfile.matches(280179, mix));
        String digest = ApkRepacker.digest(beta[0]);
        for (int i = 0; i < 3; i++) rejects(i, digest);
        for (int i = 0; i <= 8; i++) rejectRecipe(beta[0], digest, i);
        for (int i = 0; i <= 3; i++) rejectSecondRecipe(beta[0], digest, i);
        for (int i = 1; i < args.length; i++) {
            var entries = BetaFixture.load(args[i], beta[0]);
            must(entries.containsKey("classes9.dex") && entries.containsKey("classes4.dex"));
            if (entries.containsKey(BetaDexRecipe.NAME)) {
                byte[] result = entries.get(BetaDexRecipe.NAME);
                must(result.length == BetaDexRecipe.SIZE && BetaDexRecipe.SHA.equals(ApkRepacker.digest(result)));
            }
            byte[] fourth = entries.get(BetaSlot4Recipe.NAME);
            must(fourth.length == BetaSlot4Recipe.SIZE && BetaSlot4Recipe.SHA.equals(ApkRepacker.digest(fourth)));
            System.out.println("Verified: " + args[i] + " " + entries.keySet());
        }
        System.out.println("Exact 280179 accepted; mixed splits, bad recipes and unexpected payloads rejected.");
    }
}
