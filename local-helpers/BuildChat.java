import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction;
import com.android.tools.smali.dexlib2.iface.reference.StringReference;
import com.android.tools.smali.dexlib2.writer.io.MemoryDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import com.android.tools.smali.smali.Smali;
import com.android.tools.smali.smali.SmaliOptions;
import com.android.tools.smali.util.StringUtils;
import java.nio.file.*;
import java.util.*;
import java.security.*;
import java.util.zip.*;

/** Only translation pairs are read from the pinned pack. Never copy method bodies. */
public final class BuildChat {
    static final String TYPE = "Llocal/gothamru/Chat;";
    static final String CLASS_SHA = "c97ec2de5be21f2cfbbb6ed707843722352e48e048c7fd95fdb37bc7d92621ad";

    static void pin(byte[] data, String expected) throws Exception {
        String actual = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        if (!actual.equals(expected)) throw new IllegalStateException("Gotham digest mismatch: " + actual);
    }

    static byte[] reference(Path pack) throws Exception {
        byte[] raw = null;
        try (ZipFile zip = new ZipFile(pack.toFile());
             ZipInputStream in = new ZipInputStream(zip.getInputStream(zip.getEntry("patch-payload.zip")))) {
            for (ZipEntry e; (e = in.getNextEntry()) != null;) {
                if (!e.getName().equals("classes5.dex")) continue;
                if (raw != null) throw new IllegalArgumentException("Duplicate Gotham reference");
                raw = in.readNBytes(12_259_337);
            }
        }
        if (raw == null) throw new IllegalArgumentException("Missing Gotham reference");
        pin(raw, "00f971a3571f30e35fa725fed20829f1c1c60b8e57113ca6382a774644e3b62b");
        return raw;
    }

    static String fill(String template, DexBackedDexFile dex) throws Exception {
        int groups = 0;
        for (var c : dex.getClasses()) {
            if (!TYPE.equals(c.getType())) continue;
            for (var m : c.getMethods()) {
                if (!m.getName().matches("add[012]")) continue;
                var strings = new ArrayList<String>();
                for (var i : m.getImplementation().getInstructions()) {
                    if (i instanceof ReferenceInstruction ref && ref.getReference() instanceof StringReference str)
                        strings.add(StringUtils.escapeString(str.getString()));
                }
                if (strings.size() != (m.getName().equals("add2") ? 60 : 256))
                    throw new IllegalStateException("Invalid translation count");
                var body = new StringBuilder();
                for (int i = 0; i < strings.size(); i += 2) {
                    body.append("    const-string/jumbo v0, \"").append(strings.get(i)).append("\"\n")
                        .append("    const-string/jumbo v1, \"").append(strings.get(i + 1)).append("\"\n")
                        .append("    invoke-virtual {p0, v0, v1}, Ljava/util/HashMap;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;\n");
                }
                template = template.replace("@" + m.getName() + "@", body);
                groups++;
            }
        }
        if (groups != 3) throw new IllegalStateException("Missing translation groups");
        return template;
    }

    public static void main(String[] args) throws Exception {
        var original = new DexBackedDexFile(null, reference(Path.of(args[0])));
        Path smali = Path.of(args[2]);
        Path out = Path.of(args[3]);
        Files.writeString(smali, fill(Files.readString(Path.of(args[1])), original), StandardOpenOption.CREATE_NEW);
        var options = new SmaliOptions();
        options.apiLevel = 28;
        options.jobs = 1;
        options.outputDexFile = out.toString();
        if (Files.exists(out) || !Smali.assemble(options, smali.toString()))
            throw new IllegalStateException("Cannot assemble local Gotham helper");
        var dex = new DexBackedDexFile(null, Files.readAllBytes(out));
        if (dex.getClasses().size() != 1 || !TYPE.equals(dex.getClasses().iterator().next().getType()))
            throw new IllegalStateException("Invalid helper inventory");
        var pool = new DexPool(original.getOpcodes());
        pool.internClass(dex.getClasses().iterator().next());
        var bytes = new MemoryDataStore();
        pool.writeTo(bytes);
        pin(bytes.getData(), CLASS_SHA);
    }
}
