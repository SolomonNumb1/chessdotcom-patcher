import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.writer.io.MemoryDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.zip.*;

/**
 * Read-only differential audit for the 280179 base APK and original resource pack.
 * Run from repo root: java -Xmx1g -cp path/to/jadx-1.5.3-all.jar tests/mixed-dex/MixedDexAudit.java path/to/com.chess.apk
 * Append --classes3-only to prove exact reconstruction without opening the resource pack.
 * Verify jar SHA-256 first: 05b8f908d6f5cdde2e5fae25e87c2d74095ca2e0fc1ef6aa8aa9b9619ecc3cb3
 * Single-class serialization equality does not imply runtime equivalence.
 */
public final class MixedDexAudit {
    static final String STOCK = "7748bea89f6fa9facfd7eef144d5d3636305ecebaa6da7eee0d4ca76cf153224";
    static final Map<String,String> PINS = Map.of(
        "classes3.dex", "18a7590a77038a6e642e6627960a88136d4632fd7c21e8c483f799c0edf8b918",
        "classes4.dex", "4beca72d2c6fa212e1dea77bae2b7541b2236f23af16c9276d73071013c6dcb4",
        "classes9.dex", "66785b5c37da540f5e7f6a3718512ebadc6314618e5baaa01dc9ec872361919c");
    // These five definitions are provided by slot 9 in the reference profile.
    // Never install this slot in isolation: the corresponding definitions must exist.
    static final Set<String> MOVED = Set.of(
        "Lcom/chess/features/analysis/standalone/StandaloneAnalysisActivity$subscribeToUiCommands$$inlined$receiveWhenResumed$1$1;",
        "Lcom/chess/features/analysis/standalone/StandaloneAnalysisActivity;",
        "Lcom/chess/features/analysis/standalone/StandaloneAnalysisViewModel$moveFeedbackState$1;",
        "Lcom/chess/features/analysis/standalone/StandaloneAnalysisViewModel$openingFlow$1$1;",
        "Lcom/chess/features/analysis/standalone/StandaloneAnalysisViewModel;");
    record Item(String slot, DexBackedDexFile dex, ClassDef cls) {}

    static void check(byte[] bytes, String hash) throws Exception {
        if (!HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)).equals(hash))
            throw new IOException("Unexpected input SHA-256; expected " + hash);
    }
    static void add(Map<String,Item> items, String slot, byte[] bytes) throws Exception {
        var dex = new DexBackedDexFile(null, bytes);
        for (var c : dex.getClasses())
            if (items.put(c.getType(), new Item(slot, dex, c)) != null)
                throw new IOException("Duplicate class " + c.getType());
    }
    static byte[] canonical(Item item) throws Exception {
        var pool = new DexPool(item.dex.getOpcodes());
        pool.internClass(item.cls);
        var out = new MemoryDataStore(2048);
        pool.writeTo(out);
        return out.getData();
    }
    public static void main(String[] args) throws Exception {
        boolean only = args.length == 2 && args[1].equals("--classes3-only");
        if (!only && args.length != 1) throw new IllegalArgumentException("Expected 280179 stock base APK");
        var stock = new LinkedHashMap<String,Item>();
        var patched = new TreeMap<String,Item>();
        check(Files.readAllBytes(Path.of(args[0])), STOCK);
        try (var apk = new ZipFile(args[0])) {
            for (String name : only ? List.of("classes3.dex") : List.of("classes3.dex", "classes4.dex"))
                add(stock, name, apk.getInputStream(apk.getEntry(name)).readAllBytes());
        }
        // DexPool iteration order is significant. Do not sort the vendor class_defs.
        var pool = new DexPool(stock.values().iterator().next().dex.getOpcodes());
        var omitted = new HashSet<String>();
        int kept = 0;
        for (var entry : stock.entrySet()) {
            var original = entry.getValue();
            if (!original.slot.equals("classes3.dex")) continue;
            if (MOVED.contains(entry.getKey())) omitted.add(entry.getKey());
            else {
                pool.internClass(original.cls);
                kept++;
            }
        }
        if (!omitted.equals(MOVED) || kept != 12043) throw new IOException("Unexpected definitions");
        var rebuilt = new MemoryDataStore();
        pool.writeTo(rebuilt);
        check(rebuilt.getData(), PINS.get("classes3.dex"));
        System.out.println("PASS: stock APK + 5 exclusions -> classes3.dex " + PINS.get("classes3.dex"));
        if (only) return;
        try (var zip = new ZipFile("inputs/resource-pack.zip");
             var in = new ZipInputStream(zip.getInputStream(zip.getEntry("profile-280179.zip")))) {
            var slots = new HashSet<String>();
            for (ZipEntry e; (e = in.getNextEntry()) != null;) {
                String name = e.getName();
                if (name.equals("profile.tsv")) continue;
                if (!PINS.containsKey(name) || !slots.add(name)) throw new IOException(name);
                byte[] bytes = in.readNBytes(32_000_001);
                check(bytes, PINS.get(name));
                add(patched, name, bytes);
            }
            if (!slots.equals(PINS.keySet())) throw new IOException("Missing profile DEX");
        }
        for (String type : MOVED)
            if (!patched.containsKey(type) || !patched.get(type).slot.equals("classes9.dex"))
                throw new IOException("Missing relocation " + type);
        var counts = new TreeMap<String,Integer>();
        var changed = new TreeSet<String>();
        for (var entry : patched.entrySet()) {
            String type = entry.getKey();
            var before = stock.remove(type);
            var after = entry.getValue();
            String source = before == null ? "new" : before.slot;
            String kind;
            if (before == null) kind = type.startsWith("Llocal/") ? "local" : "extra";
            else kind = Arrays.equals(canonical(before), canonical(after)) ? "same" : "different";
            if (kind.equals("extra") || kind.equals("different")) changed.add(type + " [" + source + " -> " + after.slot + "]");
            counts.merge(source + " -> " + after.slot + " " + kind, 1, Integer::sum);
        }
        System.out.println(counts);
        System.out.println("Missing: " + stock.size() + "; different/extra: " + changed.size());
        changed.stream().limit(40).forEach(System.out::println);
        if (!stock.isEmpty() || !counts.equals(Map.of(
                "classes3.dex -> classes3.dex same", 12043,
                "classes3.dex -> classes9.dex different", 5,
                "classes4.dex -> classes4.dex same", 16208,
                "classes4.dex -> classes4.dex different", 1,
                "classes4.dex -> classes9.dex different", 22,
                "new -> classes9.dex local", 24)))
            throw new IOException("Unexpected differential inventory");
    }
}
