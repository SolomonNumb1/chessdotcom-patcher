import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.writer.io.MemoryDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import com.android.tools.smali.smali.Smali;
import com.android.tools.smali.smali.SmaliOptions;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Assemble the three local Mittens helpers independently, then insert only into their approved slots. */
public final class BuildMittens {
    private static final String CATALOG = "Llocal/mittens/Catalog;";
    private static final String LANGUAGE = "Llocal/mittens/Language;";
    private static final String SPEECH = "Llocal/mittens/Speech;";

    private static Map<String, ClassDef> classes(DexBackedDexFile dex) {
        Map<String, ClassDef> result = new LinkedHashMap<>();
        for (ClassDef c : dex.getClasses())
            if (result.put(c.getType(), c) != null)
                throw new IllegalArgumentException("Duplicate class: " + c.getType());
        return result;
    }

    private static byte[] encode(DexBackedDexFile d, Iterable<ClassDef> types) throws Exception {
        var pool = new DexPool(d.getOpcodes());
        for (var type : types) pool.internClass(type);
        var store = new MemoryDataStore();
        pool.writeTo(store);
        return store.getData();
    }

    private static void same(DexBackedDexFile slot, ClassDef a, ClassDef b) throws Exception {
        if (b == null || !Arrays.equals(encode(slot, List.of(a)), encode(slot, List.of(b))))
            throw new IllegalArgumentException("Mittens migration mismatch: " + a.getType());
    }

    private static void merge(Path src, Path target, Map<String, ClassDef> built, Set<String> selected,
                              int expectedCount) throws Exception {
        byte[] raw = Files.readAllBytes(src);
        var original = new DexBackedDexFile(null, raw);
        var before = classes(original);
        if (before.size() != expectedCount || !before.keySet().containsAll(selected))
            throw new IllegalArgumentException("Unexpected inventory: " + src);
        for (String name : selected) same(original, before.get(name), built.get(name));
        var merged = new LinkedHashMap<>(before);
        for (String name : selected) merged.put(name, built.get(name));
        byte[] output = encode(original, merged.values());
        if (!Arrays.equals(raw, 0, 8, output, 0, 8)) throw new IllegalArgumentException("DEX version changed");
        var after = classes(new DexBackedDexFile(null, output));
        if (!before.keySet().equals(after.keySet())) throw new IllegalArgumentException("Inventory changed");
        for (String name : before.keySet()) same(original, before.get(name), after.get(name));
        Files.write(target, output);
        System.out.println(src.getFileName() + ": " + selected.size() + " Mittens helpers rebuilt, "
                           + before.size() + " classes verified");
    }

    public static void main(String[] args) throws Exception {
        Path output = Path.of(args[0]);
        SmaliOptions options = new SmaliOptions();
        options.jobs = 1;
        options.apiLevel = 28;
        Path dex = output.resolve("Mittens.dex");
        options.outputDexFile = dex.toString();
        if (Files.exists(dex) || !Smali.assemble(options, output.resolve("mittens").toString()))
            throw new IllegalArgumentException("Mittens assembly failed");
        var built = classes(new DexBackedDexFile(null, Files.readAllBytes(dex)));
        if (!built.keySet().equals(Set.of(CATALOG, LANGUAGE, SPEECH)))
            throw new IllegalArgumentException("Unexpected local Mittens class set");
        if (args.length == 2) {
            Path reference = Path.of(args[1]);
            merge(reference.resolve("classes10.dex"), output.resolve("classes10.dex"),
                  built, Set.of(CATALOG, LANGUAGE), 6);
            merge(reference.resolve("classes11.dex"), output.resolve("classes11.dex"),
                  built, Set.of(SPEECH), 8);
        }
    }
}
