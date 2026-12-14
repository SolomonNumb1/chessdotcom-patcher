package local.botpatcher;

import com.android.tools.smali.dexlib2.Opcode;
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction11x;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction22c;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction35c;
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod;
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference;
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableFieldReference;
import com.android.tools.smali.dexlib2.rewriter.DexRewriter;
import com.android.tools.smali.dexlib2.rewriter.Rewriter;
import com.android.tools.smali.dexlib2.rewriter.RewriterModule;
import com.android.tools.smali.dexlib2.rewriter.Rewriters;
import com.android.tools.smali.dexlib2.writer.io.MemoryDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** 280171 menu: three relocated vendor types from the verified original, plus local app helpers. */
final class MenuDexRecipe {
    static final String NAME = "classes10.dex";
    private static final String ROOT = "Lcom/chess/features/versusbots/";
    private static final String CACHE = ROOT + "CachingBotsStore$loadDataFromLocalCache$1;";
    private static final String CONTEXT_STORE = ROOT + "h0;";
    private static final String MENU = ROOT + "x;";
    private static final String CTX = "Landroid/content/Context;";
    private static final String GROUPS = "Lchesscom/bots/v1/ListBotGroupsResponse;";
    private static final String CATALOG = "Llocal/mittens/Catalog;";
    private static final String FAN = "Llocal/mittens/FanCatalog;";
    private static final String LANG = "Llocal/mittens/Language;";

    private MenuDexRecipe() {}

    private static void append(MutableMethodImplementation body, int at, int result, boolean offline) {
        if (offline) {
            // The late return is also a branch target. Move labels onto the first hook.
            if (body.getInstructions().get(at).getOpcode() != Opcode.RETURN_OBJECT)
                throw new IllegalStateException("Missing offline menu return");
            body.addInstruction(at + 1, new BuilderInstruction11x(Opcode.RETURN_OBJECT, result));
            body.replaceInstruction(at++, new BuilderInstruction22c(Opcode.IGET_OBJECT, 1, 13,
                    new ImmutableFieldReference(CONTEXT_STORE, "b", CTX)));
        }
        ImmutableMethodReference hook = new ImmutableMethodReference(CATALOG,
                offline ? "appendOffline" : "appendForMenu",
                offline ? Arrays.asList(CTX, GROUPS) : Arrays.asList(GROUPS), GROUPS);
        body.addInstruction(at++, new BuilderInstruction35c(Opcode.INVOKE_STATIC,
                offline ? 2 : 1, offline ? 1 : result, offline ? result : 0, 0, 0, 0, hook));
        body.addInstruction(at, new BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT, result));
    }

    private static ClassDef menu(ClassDef type) throws IOException {
        final Map<Method,Method> edits = new HashMap<>();
        for (Method method : type.getMethods()) {
            if (method.getImplementation() == null) continue;
            String name = method.getName();
            String owner = type.getType();
            MutableMethodImplementation body = new MutableMethodImplementation(method.getImplementation());
            int count = body.getInstructions().size();
            int regs = body.getRegisterCount();
            if (CACHE.equals(owner) && "invokeSuspend".equals(name) && count == 67 && regs == 7) {
                append(body, 40, 6, false);
            } else if (MENU.equals(owner) && "a".equals(name) && count == 173 && regs == 23) {
                append(body, 172, 0, false);
            } else if (CONTEXT_STORE.equals(owner) && "<init>".equals(name) && count == 14 && regs == 4) {
                int at = 7;
                for (String local : new String[]{"botru/Overlay", "retired/Registry", "bothistory/History", "botpatch/Selection"}) {
                    ImmutableMethodReference hook = new ImmutableMethodReference("Llocal/" + local + ";",
                            "attach", Arrays.asList(CTX), "V");
                    body.addInstruction(at++, new BuilderInstruction35c(Opcode.INVOKE_STATIC, 1, 3, 0, 0, 0, 0, hook));
                }
            } else if (CONTEXT_STORE.equals(owner) && "b".equals(name) && count == 127 && regs == 14) {
                append(body, 126, 0, true);
                append(body, 71, 2, true);
            } else continue;
            edits.put(method, new ImmutableMethod(method.getDefiningClass(), method.getName(),
                    method.getParameters(), method.getReturnType(), method.getAccessFlags(),
                    method.getAnnotations(), method.getHiddenApiRestrictions(), body));
        }
        if (edits.size() != (CONTEXT_STORE.equals(type.getType()) ? 2 : 1))
            throw new IOException("Unexpected 280171 menu shape");
        return new DexRewriter(new RewriterModule() {
            @Override public Rewriter<Method> getMethodRewriter(Rewriters rewriters) {
                return m -> edits.containsKey(m) ? edits.get(m) : m;
            }
        }).getClassDefRewriter().rewrite(type);
    }

    static byte[] readStock(File verifiedBase, String name, int size, String digest) throws Exception {
        try (ZipFile zip = new ZipFile(verifiedBase)) {
            ZipEntry slot = null;
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (!name.equals(entry.getName())) continue;
                if (slot != null) throw new IOException("Duplicate source DEX");
                slot = entry;
            }
            if (slot == null || slot.getSize() != size) throw new IOException("Unexpected source DEX");
            byte[] data = new byte[size];
            try (DataInputStream in = new DataInputStream(zip.getInputStream(slot))) {
                in.readFully(data);
                if (in.read() != -1) throw new IOException("Oversized source DEX");
            }
            PinnedDexRecipe.verify(data, digest,
                    "280171", name);
            return data;
        }
    }

    private static Map<String, ClassDef> helpers(byte[] bytes, int limit, String... names) throws IOException {
        if (bytes == null || bytes.length < 112 || bytes.length > limit)
            throw new IOException("Unexpected local helper size");
        Map<String, ClassDef> result = new HashMap<>();
        for (ClassDef c : new DexBackedDexFile(null, bytes).getClasses()) {
            if (!Arrays.asList(names).contains(c.getType()) || result.put(c.getType(), c) != null)
                throw new IOException("Unexpected local helper inventory");
        }
        if (result.size() != names.length) throw new IOException("Missing local helper");
        return result;
    }

    static Map<String, ClassDef> mittens(byte[] bytes) throws Exception {
        if (bytes == null || bytes.length != 47_204) throw new IOException("Unexpected Mittens size");
        PinnedDexRecipe.verify(bytes, "8244881b59a1db37cdc760ccca320a4957789af991b84514c028fef26a659905",
                "280171", "Mittens.dex");
        return helpers(bytes, 47_204, CATALOG, LANG, "Llocal/mittens/Speech;");
    }

    static byte[] rebuild(File verifiedBase, byte[] fanCatalog, byte[] mittens,
                          int expectedSize, String expectedSha) throws Exception {
        if (expectedSize < 112 || expectedSize > 3_000_000 ||
                expectedSha == null || !expectedSha.matches("[a-f0-9]{64}"))
            throw new IOException("Invalid menu receipt");
        Map<String, ClassDef> local = mittens(mittens);
        ClassDef fan = helpers(fanCatalog, 2_000_000, FAN).get(FAN);
        DexBackedDexFile stock = new DexBackedDexFile(null, readStock(verifiedBase, "classes2.dex",
                10_214_984, "17e89fe18cbc6621103544411bda9059dfad64719ba0bbbcb06df02516267947"));
        Map<String, ClassDef> moved = new HashMap<>();
        int count = 0;
        for (ClassDef c : stock.getClasses()) {
            count++;
            String type = c.getType();
            if ((CACHE.equals(type) || CONTEXT_STORE.equals(type) || MENU.equals(type))
                    && moved.put(type, c) != null) throw new IOException("Duplicate menu class");
        }
        if (count != 10_339 || moved.size() != 3) throw new IOException("Unexpected menu source inventory");
        DexPool pool = new DexPool(stock.getOpcodes());
        for (String type : new String[]{CACHE, CONTEXT_STORE, MENU}) pool.internClass(menu(moved.get(type)));
        pool.internClass(local.get(CATALOG));
        pool.internClass(fan);
        pool.internClass(local.get(LANG));
        MemoryDataStore out = new MemoryDataStore(expectedSize);
        pool.writeTo(out);
        if (out.getSize() != expectedSize) throw new IOException("Unexpected menu DEX size");
        byte[] result = out.getData();
        PinnedDexRecipe.verify(result, expectedSha, "280171", NAME);
        return result;
    }
}
