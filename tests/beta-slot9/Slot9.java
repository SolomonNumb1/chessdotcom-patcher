import com.android.tools.smali.baksmali.BaksmaliOptions;
import com.android.tools.smali.baksmali.Adaptors.ClassDefinition;
import com.android.tools.smali.baksmali.formatter.BaksmaliWriter;
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.writer.io.MemoryDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import com.android.tools.smali.smali.Smali;
import com.android.tools.smali.smali.SmaliOptions;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/** Host-only: materialize the moved stock classes in a private temporary directory. */
public final class Slot9 {
    static DexBackedDexFile read(Path file) throws IOException {
        return new DexBackedDexFile(null, Files.readAllBytes(file));
    }
    static void extract(Path apk, Path output, Path edits) throws Exception {
        var needed = new HashSet<String>();
        for (String line : Files.readAllLines(edits))
            if (line.startsWith("@ Lcom/chess/")) needed.add(line.split(" ")[1]);
        if (needed.size() != 27) throw new IOException("Unexpected stock class count");
        try (var zip = new ZipFile(apk.toFile())) {
            int index = 0;
            for (String name : List.of("classes3.dex", "classes4.dex")) {
                try (var in = zip.getInputStream(zip.getEntry(name))) {
                    var dex = new DexBackedDexFile(null, in.readAllBytes());
                    for (var c : dex.getClasses()) {
                        if (!needed.remove(c.getType())) continue;
                        var definition = new ClassDefinition(new BaksmaliOptions(), c);
                        try (var writer = new BaksmaliWriter(Files.newBufferedWriter(output.resolve(index++ + ".smali")))) {
                            definition.writeTo(writer);
                        }
                        if (definition.hadValidationErrors()) throw new IOException(c.getType());
                    }
                }
            }
        }
        if (!needed.isEmpty()) throw new IOException("Missing " + needed);
    }
    public static void main(String[] args) throws Exception {
        if (args[0].equals("extract")) {
            extract(Path.of(args[1]), Path.of(args[2]), Path.of(args[3]));
            return;
        }
        Path dir = Path.of(args[1]);
        var options = new SmaliOptions();
        options.apiLevel = 28;
        options.jobs = 1;
        options.outputDexFile = dir.resolve("patched.dex").toString();
        if (!Smali.assemble(options, dir.resolve("smali").toString())) throw new IOException("Assembly failed");
        var classes = new TreeMap<String,ClassDef>();
        var main = read(Path.of(options.outputDexFile));
        for (var dex : List.of(main, read(dir.resolve("FanCatalog.dex")), read(dir.resolve("registry-dex/classes.dex"))))
            for (var c : dex.getClasses())
                if (classes.put(c.getType(), c) != null) throw new IOException("Duplicate " + c.getType());
        if (classes.size() != 51) throw new IOException("Unexpected inventory");
        var pool = new DexPool(main.getOpcodes());
        for (var c : classes.values()) pool.internClass(c);
        var out = new MemoryDataStore();
        pool.writeTo(out);
        Files.write(dir.resolve("classes9.dex"), out.getData());
    }
}
