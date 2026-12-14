package local.botpatcher;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Tests all 280171 outputs together using the helpers from a built patcher. */
public final class MainCompactProof {
    private static byte[] read(ZipFile apk, String name) throws Exception {
        ZipEntry entry = apk.getEntry("assets/" + name);
        if (entry == null || entry.getSize() < 1 || entry.getSize() > 2_000_000)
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
                "0f025c7864713781025493355e8e8ea492eed44fa5f4aea57cd07dd47559aecb"),
                "Expected original 280171 base APK");
        try (ZipFile apk = new ZipFile(args[1])) {
            Map<String, String[]> expected = new LinkedHashMap<>();
            String text = new String(read(apk, "main-280171-derived.tsv"), StandardCharsets.US_ASCII);
            must(text.endsWith("\n"), "Unterminated receipt");
            for (String line : text.split("\n")) {
                String[] row = line.split("\t");
                must(row.length == 3 && expected.put(row[0], row) == null, "Invalid receipt row");
            }
            must(Arrays.equals(expected.keySet().toArray(), new String[] {
                    MainDexRecipe.NAME, LevyDexRecipe.NAME, MainSlot5Recipe.NAME,
                    BotSpeechDexRecipe.NAME, MenuDexRecipe.NAME}), "Wrong receipt inventory");
            Map<String, byte[]> built = new LinkedHashMap<>();
            built.put(MainDexRecipe.NAME, MainDexRecipe.rebuild(base));
            built.put(LevyDexRecipe.NAME, LevyDexRecipe.rebuild(base, read(apk, LevyDexRecipe.HELPER_NAME)));
            built.put(MainSlot5Recipe.NAME, MainSlot5Recipe.rebuild(base, read(apk, MainSlot5Recipe.HELPER_NAME)));
            byte[] mittens = read(apk, "mittens-280171-helper.dex");
            String[] menu = expected.get(MenuDexRecipe.NAME);
            built.put(MenuDexRecipe.NAME, MenuDexRecipe.rebuild(base, read(apk, "fan-280171-helper.dex"),
                    mittens, Integer.parseInt(menu[1]), menu[2]));
            built.put(BotSpeechDexRecipe.NAME, BotSpeechDexRecipe.rebuild(base, mittens));
            for (Map.Entry<String, byte[]> out : built.entrySet()) {
                String[] row = expected.get(out.getKey());
                must(out.getValue().length == Integer.parseInt(row[1]), "Wrong size " + row[0]);
                must(ApkRepacker.digest(out.getValue()).equals(row[2]), "Wrong SHA-256 " + row[0]);
                System.out.println("Exact " + row[0] + " " + row[2]);
            }
        }
    }
}
