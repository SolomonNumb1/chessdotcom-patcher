import com.android.tools.smali.baksmali.Baksmali;
import com.android.tools.smali.baksmali.BaksmaliOptions;
import com.android.tools.smali.dexlib2.Opcodes;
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
import java.util.TreeSet;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction;
import com.android.tools.smali.dexlib2.iface.reference.StringReference;
import com.android.tools.smali.dexlib2.iface.reference.MethodReference;

/** Replace only our FanCatalog in temporary build copies, never in the input resource pack. */
public final class FanCatalogCheck {
    private static final String REGISTRY = "Llocal/retired/Registry;";
    private static final String TYPE = "Llocal/mittens/FanCatalog;";

    private static void disassemble(DexBackedDexFile dex, Path input) throws Exception {
        Path out = input.resolveSibling(input.getFileName() + ".check");
        BaksmaliOptions read = new BaksmaliOptions();
        read.apiLevel = 28;
        Files.createDirectory(out);
        if (!Baksmali.disassembleDexFile(dex, out.toFile(), 1, read, List.of(TYPE)))
            throw new Exception("FanCatalog disassembly failed");
    }

    private static Map<String, ClassDef> classes(DexBackedDexFile dex) {
        Map<String, ClassDef> result = new LinkedHashMap<>();
        for (ClassDef c : dex.getClasses()) {
            if (result.put(c.getType(), c) != null)
                throw new IllegalArgumentException("Duplicate class: " + c.getType());
        }
        return result;
    }

    // Serialize classes independently so table offsets and ordering in their parent DEX
    // cannot mask a change to a method, annotation, field or referenced symbol.
    private static byte[] encode(Opcodes opcodes, Iterable<ClassDef> classes) throws Exception {
        DexPool pool = new DexPool(opcodes);
        for (ClassDef c : classes) pool.internClass(c);
        MemoryDataStore bytes = new MemoryDataStore();
        pool.writeTo(bytes);
        return bytes.getData();
    }

    private static Set<String> publicApi(ClassDef type) {
        Set<String> result = new TreeSet<>();
        for (Method method : type.getMethods()) {
            if ((method.getAccessFlags() & 1) != 0)
                result.add(method.getAccessFlags() + ":" + method.getName() +
                           method.getParameterTypes() + method.getReturnType());
        }
        return result;
    }

    private static void checkRegistry(ClassDef old, ClassDef next) {
        if (old == null || next == null || !publicApi(old).equals(publicApi(next)))
            throw new IllegalArgumentException("Incompatible bot registry API");
        boolean attach = false, slots = false, header = false;
        for (Method method : next.getMethods()) {
            if (method.getImplementation() == null) continue;
            for (var instruction : method.getImplementation().getInstructions()) {
                if (!(instruction instanceof ReferenceInstruction ref)) continue;
                if (method.getName().equals("attach") && ref.getReference() instanceof MethodReference call
                        && call.getDefiningClass().equals(REGISTRY) && call.getName().equals("load"))
                    attach = true;
                if (method.getName().equals("load") && ref.getReference() instanceof StringReference s) {
                    slots |= s.getString().equals("patcher-selection/v1/custom-slots.tsv");
                    header |= s.getString().equals("BOTSLOT1\t280171");
                }
            }
        }
        if (!attach || !slots || !header) throw new IllegalArgumentException("Custom slot loader missing");
    }

    private static void merge(Path slot, ClassDef generated, ClassDef registry) throws Exception {
        byte[] source = Files.readAllBytes(slot);
        DexBackedDexFile original = new DexBackedDexFile(null, source);
        disassemble(original, slot);
        Map<String, ClassDef> expected = classes(original);
        if (expected.put(TYPE, generated) == null) throw new IllegalArgumentException("Missing FanCatalog");
        if (registry != null) {
            checkRegistry(expected.get(REGISTRY), registry);
            expected.put(REGISTRY, registry);
        }
        Opcodes opcodes = original.getOpcodes();
        byte[] result = encode(opcodes, expected.values());
        if (!Arrays.equals(source, 0, 8, result, 0, 8)) throw new Exception("Changed DEX version");
        DexBackedDexFile rebuilt = new DexBackedDexFile(null, result);
        Map<String, ClassDef> actual = classes(rebuilt);
        if (!expected.keySet().equals(actual.keySet())) throw new Exception("Class inventory mismatch");
        for (String name : expected.keySet()) {
            if (!Arrays.equals(encode(opcodes, List.of(expected.get(name))),
                               encode(opcodes, List.of(actual.get(name)))))
                throw new Exception("Class parity failed: " + name);
        }
        Path merged = slot.resolveSibling("merged-" + slot.getFileName());
        disassemble(rebuilt, merged);
        Files.write(merged, result);
        int changed = registry == null ? 1 : 2;
        System.out.println(slot.getFileName() + ": verified " + changed + " source-built and " +
                           (actual.size() - changed) + " unchanged classes");
    }

    public static void main(String[] args) throws Exception {
        Path smali = Path.of(args[0]);
        SmaliOptions options = new SmaliOptions();
        options.apiLevel = 28;
        options.jobs = 1;
        options.outputDexFile = smali.resolveSibling("FanCatalog.dex").toString();
        if (!Smali.assemble(options, smali.toString())) throw new Exception("Assembly failed");
        DexBackedDexFile dex = new DexBackedDexFile(null, Files.readAllBytes(Path.of(options.outputDexFile)));
        Map<String, ClassDef> generated = classes(dex);
        if (generated.size() != 1 || !generated.containsKey(TYPE)) throw new Exception("Unexpected additional class");
        disassemble(dex, smali);
        ClassDef registry = null;
        if (!args[1].equals("-")) {
            Map<String, ClassDef> local = classes(new DexBackedDexFile(null, Files.readAllBytes(Path.of(args[1]))));
            if (local.size() != 1 || !local.containsKey(REGISTRY))
                throw new IllegalArgumentException("Expected only local.retired.Registry");
            registry = local.get(REGISTRY);
        }
        boolean used = false;
        for (int i = 2; i < args.length; i++) {
            Path slot = Path.of(args[i]);
            boolean beta = slot.getFileName().toString().equals("classes9.dex");
            merge(slot, generated.get(TYPE), beta ? registry : null);
            used |= beta;
        }
        if (registry != null && !used) throw new IllegalArgumentException("Missing Registry destination");
    }
}
