import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction;
import com.android.tools.smali.dexlib2.iface.reference.StringReference;
import com.android.tools.smali.dexlib2.writer.io.MemoryDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import com.android.tools.smali.smali.Smali;
import com.android.tools.smali.smali.SmaliOptions;
import java.nio.file.*;
import java.util.*;
import java.security.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.*;

/** Only read the pinned RU translation data; no DEX instructions are copied from the archive. */
public final class BuildLevy {
    static void pin(byte[] data, String expected) throws Exception {
        String actual = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        if (!actual.equals(expected)) throw new IllegalStateException("Levy digest mismatch: " + actual);
    }

    static String translation(Path pack) throws Exception {
        byte[] raw = null;
        try (ZipFile zip = new ZipFile(pack.toFile());
             ZipInputStream in = new ZipInputStream(zip.getInputStream(zip.getEntry("patch-payload.zip")))) {
            for (ZipEntry e; (e = in.getNextEntry()) != null;) {
                if (!e.getName().equals("classes4.dex")) continue;
                if (raw != null) throw new IllegalArgumentException("Duplicate Levy reference");
                raw = in.readNBytes(12_391_897);
            }
        }
        if (raw == null) throw new IllegalArgumentException("Missing Levy reference");
        pin(raw, "fc6e1fa2becb541a4e05f92df4c4bd2dd22cd22ea375035b18bc34481f26e6cd");
        StringBuilder text = new StringBuilder();
        for (var c : new DexBackedDexFile(null, raw).getClasses()) {
            if (!c.getType().equals("Llocal/levyru/Text;")) continue;
            for (var m : c.getMethods()) {
                if (!m.getName().equals("select")) continue;
                for (var i : m.getImplementation().getInstructions()) {
                    if (i instanceof ReferenceInstruction ref && ref.getReference() instanceof StringReference str
                            && str.getString().length() > 512) text.append(str.getString());
                }
            }
        }
        pin(text.toString().getBytes(StandardCharsets.US_ASCII),
                "7ac4c73a31988d290bce24b12e25eaa87cd295bea4f4ea43734198f7c4b39fbb");
        return Base64.getEncoder().encodeToString(Base64.getDecoder().decode(text.toString()));
    }

    public static void main(String[] args) throws Exception {
        String data = translation(Path.of(args[0]));
        String source = Files.readString(Path.of(args[1]));
        StringBuilder body = new StringBuilder();
        for (int i = 0; i < data.length(); i += 16000) {
            body.append("    const-string/jumbo v1, \"").append(data, i, Math.min(i + 16000, data.length()))
                    .append("\"\n    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;\n");
        }
        Path smali = Path.of(args[2]);
        Path out = Path.of(args[3]);
        Files.writeString(smali, source.replace("@RU_CHUNKS@", body), StandardOpenOption.CREATE_NEW);
        var options = new SmaliOptions();
        options.apiLevel = 28;
        options.jobs = 1;
        options.outputDexFile = out.toString();
        if (Files.exists(out) || !Smali.assemble(options, smali.toString()))
            throw new IllegalStateException("Cannot assemble local Levy helper");
        var dex = new DexBackedDexFile(null, Files.readAllBytes(out));
        if (dex.getClasses().size() != 1) throw new IllegalStateException("Invalid helper inventory");
        var pool = new DexPool(dex.getOpcodes());
        pool.internClass(dex.getClasses().iterator().next());
        var bytes = new MemoryDataStore();
        pool.writeTo(bytes);
        pin(bytes.getData(), "9349569780b5d37cbbfb992a2426aa1786bec526922e1472bddba8133157f9fb");
    }
}
