package local.botpatcher;

import com.android.tools.smali.dexlib2.Opcode;
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction11x;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction35c;
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod;
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference;
import com.android.tools.smali.dexlib2.rewriter.DexRewriter;
import com.android.tools.smali.dexlib2.rewriter.Rewriter;
import com.android.tools.smali.dexlib2.rewriter.RewriterModule;
import com.android.tools.smali.dexlib2.rewriter.Rewriters;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;

/** Install the local Levy text selector only on the exact 280171 source slot. */
final class LevyDexRecipe {
    static final String NAME = "classes4.dex";
    static final int SIZE = 12_391_896;
    static final String SHA = "fc6e1fa2becb541a4e05f92df4c4bd2dd22cd22ea375035b18bc34481f26e6cd";
    static final String HELPER_NAME = "levy-280171-helper.dex";
    static final int HELPER_SIZE = 949_600;
    static final String HELPER_SHA = "515ddd3b1a8dd89ada45a16ecc2b7adc52f3b2526a6a7d4776971b085befb65e";
    private static final String TARGET =
            "Lcom/chess/compengine/binary/StatelessBinaryEngine$loadCoachSpeechAssets$1;";
    private static final String LOCAL = "Llocal/levyru/Text;";
    private static final String STR = "Ljava/lang/String;";
    private static final PinnedDexRecipe RECIPE = new PinnedDexRecipe("280171", NAME,
            11_439_308, "d046be8beb58d35f15718b18d2398a499b6cc694afcbfbb72c85505cc2307f77",
            9_654, SIZE, SHA, new String[]{TARGET});

    private LevyDexRecipe() {}

    private static ClassDef translated(ClassDef target) throws IOException {
        Method original = null;
        for (Method method : target.getMethods()) {
            if (!"invokeSuspend".equals(method.getName())) continue;
            if (original != null) throw new IOException("Ambiguous Levy entry");
            original = method;
        }
        if (original == null || original.getImplementation() == null
                || original.getImplementation().getRegisterCount() != 23)
            throw new IOException("Missing Levy entry");
        MutableMethodImplementation body = new MutableMethodImplementation(original.getImplementation());
        if (body.getInstructions().size() != 142) throw new IOException("Unexpected Levy entry shape");
        // On this exact hash v9/v8/v11 hold the coach ID, locale and original text.
        ImmutableMethodReference select = new ImmutableMethodReference(
                LOCAL, "select", Arrays.asList(STR, STR, STR), STR);
        body.addInstruction(46, new BuilderInstruction35c(Opcode.INVOKE_STATIC, 3, 9, 8, 11, 0, 0, select));
        body.addInstruction(47, new BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT, 11));
        final Method updated = new ImmutableMethod(original.getDefiningClass(), original.getName(),
                original.getParameters(), original.getReturnType(), original.getAccessFlags(),
                original.getAnnotations(), original.getHiddenApiRestrictions(), body);
        // Keep the original class annotation order and every unrelated method unchanged.
        return new DexRewriter(new RewriterModule() {
            @Override public Rewriter<Method> getMethodRewriter(Rewriters rewriters) {
                return m -> updated.equals(m) ? updated : m;
            }
        }).getClassDefRewriter().rewrite(target);
    }

    static byte[] rebuild(File verifiedBase, byte[] helper) throws Exception {
        if (helper == null || helper.length != HELPER_SIZE) throw new IOException("Invalid Levy helper");
        PinnedDexRecipe.verify(helper, HELPER_SHA, "280171", HELPER_NAME);
        DexBackedDexFile dex = new DexBackedDexFile(null, helper);
        if (dex.getClasses().size() != 1) throw new IOException("Invalid Levy inventory");
        ClassDef local = dex.getClasses().iterator().next();
        if (!LOCAL.equals(local.getType())) throw new IOException("Missing Levy selector");
        return RECIPE.rebuild(verifiedBase, (pool, target) -> {
            pool.internClass(translated(target));
            pool.internClass(local);
        });
    }
}
