package local.botpatcher;

import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.writer.io.MemoryDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Exact reconstruction of one slot whose relocated definitions are supplied elsewhere. */
final class PinnedDexRecipe {
    private final String build;
    private final String name;
    private final int originalSize;
    private final String originalHash;
    private final int originalCount;
    private final int size;
    private final String hash;
    private final String[] moved;

    PinnedDexRecipe(String build, String name, int originalSize, String originalHash,
                    int originalCount, int size, String hash, String[] moved) {
        this.build = build;
        this.name = name;
        this.originalSize = originalSize;
        this.originalHash = originalHash;
        this.originalCount = originalCount;
        this.size = size;
        this.hash = hash;
        this.moved = moved.clone();
    }

    static void verify(byte[] bytes, String hash, String build, String name) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
        for (int i = 0; i < digest.length; i++) {
            if ((digest[i] & 255) != Integer.parseInt(hash.substring(i * 2, i * 2 + 2), 16))
                throw new IOException("Unexpected " + build + " " + name + " hash");
        }
    }

    byte[] read(File base) throws Exception {
        try (ZipFile zip = new ZipFile(base)) {
            ZipEntry slot = null;
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (!name.equals(entry.getName())) continue;
                if (slot != null) throw new IOException("Duplicate " + name);
                slot = entry;
            }
            if (slot == null || slot.getSize() != originalSize)
                throw new IOException("Invalid stock " + name);
            byte[] data = new byte[originalSize];
            try (DataInputStream in = new DataInputStream(zip.getInputStream(slot))) {
                in.readFully(data);
                if (in.read() != -1) throw new IOException("Oversized " + name);
            }
            verify(data, originalHash, build, name);
            return data;
        }
    }

    interface FinalClasses {
        void append(DexPool pool, ClassDef target) throws Exception;
    }

    byte[] rebuild(File verifiedBase) throws Exception {
        return rebuild(verifiedBase, null);
    }

    byte[] rebuild(File verifiedBase, FinalClasses finalClasses) throws Exception {
        if (finalClasses != null && moved.length != 1)
            throw new IllegalStateException("Expected one deferred class");
        ClassDef deferred = null;
        DexBackedDexFile dex = new DexBackedDexFile(null, read(verifiedBase));
        DexPool pool = new DexPool(dex.getOpcodes());
        Set<String> missing = new HashSet<>(Arrays.asList(moved));
        Set<String> seen = new HashSet<>();
        // Preserve class_defs order: sorting changes the writer's pool layout.
        for (ClassDef c : dex.getClasses()) {
            if (!seen.add(c.getType())) throw new IOException("Duplicate class in " + name);
            if (!missing.remove(c.getType())) pool.internClass(c);
            else if (finalClasses != null) deferred = c;
        }
        if (!missing.isEmpty() || seen.size() != originalCount)
            throw new IOException("Unexpected " + build + " class inventory");
        if (finalClasses != null) finalClasses.append(pool, deferred);
        MemoryDataStore out = new MemoryDataStore(size);
        pool.writeTo(out);
        if (out.getSize() != size) throw new IOException("Unexpected rebuilt " + name + " size");
        byte[] result = out.getBuffer();
        if (result.length != size) result = out.getData();
        verify(result, hash, build, name);
        return result;
    }
}
