import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.writer.io.MemoryDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import com.android.tools.smali.smali.Smali;
import com.android.tools.smali.smali.SmaliOptions;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;

/** Build only the four local-only helper slots. Never copy a class from the reference. */
public final class BuildHelpers {
    private static final String[] PACKAGES = {"botru", "retired", "bothistory", "botpatch"};
    private static final int[] COUNTS = {1, 2, 16, 1};

    private static Map<String, byte[]> canonical(Path path, int index) throws Exception {
        byte[] bytes = Files.readAllBytes(path);
        if (!Arrays.equals(bytes, 0, 8, new byte[]{100,101,120,10,48,51,57,0}, 0, 8))
            throw new IllegalArgumentException("Expected dex 039: " + path);
        var dex = new DexBackedDexFile(null, bytes);
        Map<String, byte[]> result = new TreeMap<>();
        for (var c : dex.getClasses()) {
            String type = c.getType();
            if (!type.startsWith("Llocal/" + PACKAGES[index] + "/") || result.containsKey(type))
                throw new IllegalArgumentException("Unexpected helper class: " + type);
            var pool = new DexPool(dex.getOpcodes());
            pool.internClass(c);
            var store = new MemoryDataStore();
            pool.writeTo(store);
            result.put(type, store.getData());
        }
        if (result.size() != COUNTS[index]) throw new IllegalArgumentException("Wrong class count: " + path);
        return result;
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 2 && args.length != 3)
            throw new IllegalArgumentException("source output [reference]");
        for (int i = 0; i < PACKAGES.length; i++) {
            String slot = "classes" + (12 + i);
            var source = Path.of(args[0], slot);
            var out = Path.of(args[1], slot + ".dex");
            var options = new SmaliOptions();
            options.apiLevel = 28;
            options.jobs = 1;
            options.outputDexFile = out.toString();
            if (Files.exists(out) || !Smali.assemble(options, source.toString()))
                throw new IllegalStateException("Cannot assemble " + slot);
            var built = canonical(out, i);
            if (args.length == 3) {
                var old = canonical(Path.of(args[2], slot + ".dex"), i);
                if (!old.keySet().equals(built.keySet()))
                    throw new IllegalArgumentException("Changed inventory: " + slot);
                for (String type : old.keySet())
                    if (!Arrays.equals(old.get(type), built.get(type)))
                        throw new IllegalArgumentException("Changed helper: " + type);
            }
            System.out.println(slot + ": assembled " + built.size() + " local classes");
        }
    }
}
