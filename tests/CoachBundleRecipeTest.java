package local.botpatcher;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipFile;

/** Private fixtures: verified base 280171, complete bot payload, original and compact coach bundles. */
public final class CoachBundleRecipeTest {
    private static void must(boolean condition, String reason) {
        if (!condition) throw new AssertionError(reason);
    }

    private static void rejected(File stock, String pack, Map<String,byte[]> map) throws Exception {
        Map<String,byte[]> before = new LinkedHashMap<>(map);
        try {
            CoachPreviewBundle.apply(new FileInputStream(pack), stock, map);
            throw new AssertionError("invalid input accepted");
        } catch (IOException expected) {
            must(before.equals(map), "failed step changed the input");
        }
    }

    public static void main(String[] args) throws Exception {
        File base = new File(args[0]);
        must(ApkRepacker.digest(base).equals(
                "0f025c7864713781025493355e8e8ea492eed44fa5f4aea57cd07dd47559aecb"), "wrong base");
        Map<String,byte[]> prior = new LinkedHashMap<>();
        try (ZipFile payload = new ZipFile(args[1]); ZipFile compact = new ZipFile(args[3])) {
            for (var entry : Collections.list(payload.entries()))
                if (entry.getName().endsWith(".dex"))
                    prior.put(entry.getName(), payload.getInputStream(entry).readAllBytes());
            for (int slot : new int[]{2, 4, 5, 6})
                must(compact.getEntry("classes" + slot + ".dex") == null, "prebuilt DEX");
        }
        var damaged = new LinkedHashMap<>(prior);
        damaged.put("classes4.dex", new byte[128]);
        rejected(base, args[3], damaged);
        var collision = new LinkedHashMap<>(prior);
        collision.put("classes16.dex", new byte[128]);
        rejected(base, args[3], collision);
        Map<String,byte[]> legacy = new LinkedHashMap<>(prior);
        CoachPreviewBundle.apply(new FileInputStream(args[2]), base, legacy);
        Map<String,byte[]> current = new LinkedHashMap<>(prior);
        must(FeatureOperations.transform(current, true, staged -> {
            CoachPreviewBundle.apply(new FileInputStream(args[3]), base, staged);
            return true;
        }), "coach transform declined");
        must(new ArrayList<>(current.keySet()).equals(new ArrayList<>(legacy.keySet())), "inventory");
        for (String name : legacy.keySet())
            must(Arrays.equals(current.get(name), legacy.get(name)), "changed bytes: " + name);
        must(current.keySet().stream().filter(n -> n.startsWith("assets/local-coach/v1/stock-ru/"))
                .count() == 17, "stock roster");
        System.out.println("280171 legacy and compact coach maps identical in order and content: "
                + current.size() + " entries. Bad priors and helper collisions rejected.");
    }
}
