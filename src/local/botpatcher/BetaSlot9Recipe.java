package local.botpatcher;

import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.*;
import com.android.tools.smali.dexlib2.iface.debug.*;
import com.android.tools.smali.dexlib2.iface.instruction.Instruction;
import com.android.tools.smali.dexlib2.immutable.*;
import com.android.tools.smali.dexlib2.immutable.debug.ImmutableLineNumber;
import com.android.tools.smali.dexlib2.writer.io.MemoryDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import java.io.File;
import java.io.IOException;
import java.util.*;

/** Build the 27 relocated stock definitions + 24 local helpers. No smali compiler on device. */
final class BetaSlot9Recipe {
    static final String NAME = "classes9.dex";
    private static final String BUILD = "280179";

    static byte[] rebuild(File verifiedBase, byte[] helpers, int expectedSize, String expectedSha) throws Exception {
        if (helpers == null || helpers.length == 0 || helpers.length > 2_000_000 ||
                expectedSize <= 0 || expectedSize > 3_000_000 ||
                expectedSha == null || !expectedSha.matches("[a-f0-9]{64}"))
            throw new IOException("Invalid slot 9 manifest");
        Editor editor = new Editor();
        BetaSlot9Edits.apply(editor);
        if (editor.edits.size() != 35 || editor.types.size() != 27)
            throw new IOException("Unexpected 280179 recipe");
        editor.collect(verifiedBase, "classes3.dex", 12_967_592,
                "c90190e782ac5a020ea2507d08cbae290d11588036f0764a273309838f2ea189", 5);
        editor.collect(verifiedBase, "classes4.dex", 12_253_024,
                "d7d90641f44363d378eda5a1f93dec419d1ff8a37518953eaa9e583889ca3b7e", 22);
        if (!editor.types.isEmpty() || !editor.edits.isEmpty()) throw new IOException("Missing stock definitions");
        DexBackedDexFile local = new DexBackedDexFile(null, helpers);
        for (ClassDef c : local.getClasses()) {
            if (!c.getType().startsWith("Llocal/") || editor.classes.put(c.getType(), c) != null)
                throw new IOException("Invalid 280179 helper");
        }
        if (editor.classes.size() != 51) throw new IOException("Missing 280179 helpers");
        DexPool pool = new DexPool(local.getOpcodes());
        for (ClassDef c : editor.classes.values()) pool.internClass(c);
        MemoryDataStore out = new MemoryDataStore(expectedSize);
        pool.writeTo(out);
        if (out.getSize() != expectedSize) throw new IOException("Unexpected rebuilt classes9.dex size " + out.getSize());
        // Immutable annotations need not retain the DEX type-index order. Re-read once to
        // normalize annotation encounter order just as in the smali host assembly.
        DexBackedDexFile normalized = new DexBackedDexFile(null, out.getData());
        DexPool ordered = new DexPool(normalized.getOpcodes());
        for (ClassDef c : normalized.getClasses()) ordered.internClass(c);
        MemoryDataStore canonical = new MemoryDataStore(expectedSize);
        ordered.writeTo(canonical);
        byte[] result = canonical.getData();
        PinnedDexRecipe.verify(result, expectedSha, BUILD, NAME);
        return result;
    }

    private static final class Edit {
        final List<Splice> changes = new ArrayList<>();
        final Map<Integer, Integer> lines = new HashMap<>();
        final Map<Integer, int[]> handlers = new HashMap<>();

        Method apply(Method m) throws IOException {
            MethodImplementation impl = m.getImplementation();
            if (impl == null) throw new IOException("Missing code " + m);
            List<Instruction> before = new ArrayList<>();
            for (Instruction i : impl.getInstructions()) before.add(i);
            List<Instruction> after = new ArrayList<>();
            int cursor = 0;
            for (Splice op : changes) {
                if (op.index < cursor || op.index + op.remove > before.size())
                    throw new IOException("Bad edit " + m);
                after.addAll(before.subList(cursor, op.index));
                Collections.addAll(after, op.insert);
                cursor = op.index + op.remove;
            }
            after.addAll(before.subList(cursor, before.size()));
            List<DebugItem> debug = new ArrayList<>();
            int shift = 0;
            for (DebugItem d : impl.getDebugItems()) {
                Integer change = lines.remove(debug.size());
                if (change != null) shift = change;
                if (!(d instanceof LineNumber)) throw new IOException("Unexpected debug item");
                debug.add(new ImmutableLineNumber(d.getCodeAddress() + shift, ((LineNumber) d).getLineNumber()));
            }
            List<TryBlock<? extends ExceptionHandler>> blocks = new ArrayList<>();
            for (TryBlock<? extends ExceptionHandler> block : impl.getTryBlocks()) {
                int[] move = handlers.remove(blocks.size());
                if (move == null) blocks.add(block);
                else {
                    if (block.getExceptionHandlers().size() != 1) throw new IOException("Unexpected try block");
                    String type = block.getExceptionHandlers().get(0).getExceptionType();
                    blocks.add(new ImmutableTryBlock(move[0], move[1], Collections.singletonList(
                            new ImmutableExceptionHandler(type, move[2]))));
                }
            }
            if (!lines.isEmpty() || !handlers.isEmpty()) throw new IOException("Incomplete relocation");
            return new ImmutableMethod(m.getDefiningClass(), m.getName(), m.getParameters(), m.getReturnType(),
                    m.getAccessFlags(), m.getAnnotations(), m.getHiddenApiRestrictions(),
                    new ImmutableMethodImplementation(impl.getRegisterCount(), after, blocks, debug));
        }
    }

    private static final class Splice {
        final int index, remove;
        final Instruction[] insert;
        Splice(int index, int remove, Instruction[] insert) {
            this.index = index;
            this.remove = remove;
            this.insert = insert;
        }
    }

    static final class Editor {
        final Map<String, ClassDef> classes = new TreeMap<>();
        final Map<String, Edit> edits = new HashMap<>();
        final Set<String> types = new HashSet<>();
        private Edit current;

        void begin(String signature) throws IOException {
            types.add(signature.substring(0, signature.indexOf("->")));
            current = new Edit();
            if (edits.put(signature, current) != null) throw new IOException("Duplicate edit");
        }
        void splice(int index, int remove, Instruction... insert) {
            current.changes.add(new Splice(index, remove, insert));
        }
        void lines(int index, int shift) { current.lines.put(index, shift); }
        void handler(int index, int start, int count, int target) {
            current.handlers.put(index, new int[] {start, count, target});
        }
        void end() { current = null; }

        // Copy only selected definitions into immutable objects before reading the next stock slot.
        void collect(File base, String name, int size, String sha, int expected) throws Exception {
            PinnedDexRecipe source = new PinnedDexRecipe(BUILD, name, size, sha, 0, 0, "", new String[0]);
            DexBackedDexFile dex = new DexBackedDexFile(null, source.read(base));
            for (ClassDef c : dex.getClasses()) {
                if (!types.remove(c.getType())) continue;
                List<Method> methods = new ArrayList<>();
                for (Method m : c.getMethods()) {
                    Edit edit = edits.remove(m.toString());
                    methods.add(edit == null ? m : edit.apply(m));
                }
                classes.put(c.getType(), new ImmutableClassDef(c.getType(), c.getAccessFlags(),
                        c.getSuperclass(), c.getInterfaces(), c.getSourceFile(), c.getAnnotations(),
                        c.getFields(), methods));
                expected--;
            }
            if (expected != 0) throw new IOException("Wrong relocation count for " + name);
        }
    }
}
