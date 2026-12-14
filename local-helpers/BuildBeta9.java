import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.writer.io.MemoryDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import com.android.tools.smali.smali.Smali;
import com.android.tools.smali.smali.SmaliOptions;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Assemble the local 280179 helper DEX in descriptor order. No game classes are accepted. */
public final class BuildBeta9 {
    static final String FAN = "Llocal/mittens/FanCatalog;";
    static final String REGISTRY = "Llocal/retired/Registry;";

    static Map<String,ClassDef> classes(DexBackedDexFile dex) throws IOException {
        var result = new TreeMap<String,ClassDef>();
        for (var c : dex.getClasses()) {
            if (!c.getType().startsWith("Llocal/") || result.put(c.getType(), c) != null)
                throw new IOException("Unexpected 280179 helper: " + c.getType());
        }
        return result;
    }

    static byte[] encode(DexBackedDexFile dex, Iterable<ClassDef> types) throws Exception {
        var pool = new DexPool(dex.getOpcodes());
        for (var c : types) pool.internClass(c);
        var out = new MemoryDataStore();
        pool.writeTo(out);
        return out.getData();
    }

    static String digest(DexBackedDexFile dex, ClassDef cls) throws Exception {
        byte[] raw = encode(dex, List.of(cls));
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw));
    }

    static void include(Map<String,ClassDef> dst, Path path, String name) throws Exception {
        var extra = classes(new DexBackedDexFile(null, Files.readAllBytes(path)));
        if (!extra.keySet().equals(Set.of(name)) || dst.put(name, extra.get(name)) != null)
            throw new IOException("Expected one source-built class: " + name);
    }

    public static void main(String[] args) throws Exception {
        Path work = Path.of(args[0]);
        SmaliOptions options = new SmaliOptions();
        options.apiLevel = 28;
        options.jobs = 1;
        options.outputDexFile = work.resolve("local.dex").toString();
        if (!Smali.assemble(options, work.resolve("smali").toString()))
            throw new IOException("Could not assemble 280179 local helpers");
        var dex = new DexBackedDexFile(null, Files.readAllBytes(Path.of(options.outputDexFile)));
        var all = classes(dex);
        var pins = new TreeMap<String,String>();
        for (String line : Files.readAllLines(Path.of(args[3]))) {
            String[] row = line.split(" ", -1);
            if (row.length != 2 || !row[0].matches("[0-9a-f]{64}") || pins.put(row[1], row[0]) != null)
                throw new IOException("Malformed 280179 helper pin");
        }
        if (pins.size() != 22 || !pins.keySet().equals(all.keySet()))
            throw new IOException("Wrong static helper inventory");
        include(all, Path.of(args[1]), FAN);
        include(all, Path.of(args[2]), REGISTRY);
        byte[] result = encode(dex, all.values());
        var rebuilt = classes(new DexBackedDexFile(null, result));
        if (!rebuilt.keySet().equals(all.keySet())) throw new IOException("Lost helper after assembly");
        for (var entry : all.entrySet()) {
            String name = entry.getKey();
            String original = digest(dex, entry.getValue());
            if (!original.equals(pins.getOrDefault(name, original)) ||
                    !original.equals(digest(dex, rebuilt.get(name))))
                throw new IOException("280179 class mismatch: " + name);
        }
        Files.write(Path.of(args[4]), result, StandardOpenOption.CREATE_NEW);
        System.out.println("280179: verified 22 pinned helpers plus source FanCatalog and Registry");
    }
}
