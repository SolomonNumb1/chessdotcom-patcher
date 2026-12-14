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
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction22x;
import com.android.tools.smali.dexlib2.writer.io.MemoryDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.Adler32;
import java.util.zip.InflaterInputStream;

/** Recreate the 280179 selector slot; 22 relocated classes are supplied by slot 9. */
final class BetaSlot4Recipe {
    static final String NAME = "classes4.dex";
    static final int SIZE = 12_217_292;
    static final String SHA = "4beca72d2c6fa212e1dea77bae2b7541b2236f23af16c9276d73071013c6dcb4";
    private static final String WRITER_SHA =
            "01f3298931a4a5f5289d4aba79d002d3b4bd8c58d9ba8a89d5ddb03c4c0b63e0";
    private static final int CLASSES = 16_231;
    private static final String[] MOVED = {
        "Lcom/chess/features/settings/main/g;",
        "Lcom/chess/features/versusbots/BotScoresSync$syncScores$2;",
        "Lcom/chess/features/versusbots/BotScoresSync;",
        "Lcom/chess/features/versusbots/CachingBotsStore$loadDataFromLocalCache$1;",
        "Lcom/chess/features/versusbots/archive/ArchivedBotGameActivityV2$b;",
        "Lcom/chess/features/versusbots/archive/ArchivedBotGameActivityV2$onCreate$4;",
        "Lcom/chess/features/versusbots/archive/ArchivedBotGameViewModel$deleteGame$1;",
        "Lcom/chess/features/versusbots/archive/ArchivedBotGameViewModel$special$$inlined$map$2$2;",
        "Lcom/chess/features/versusbots/archive/ArchivedBotGameViewModel;",
        "Lcom/chess/features/versusbots/archive/k;",
        "Lcom/chess/features/versusbots/game/BotGameEngine$state$30;",
        "Lcom/chess/features/versusbots/game/BotHandler$prepareSpeechAssets$assetsSingle$1;",
        "Lcom/chess/features/versusbots/game/l;",
        "Lcom/chess/features/versusbots/game/r;",
        "Lcom/chess/features/versusbots/groups/s;",
        "Lcom/chess/features/versusbots/h0;",
        "Lcom/chess/features/versusbots/l0;",
        "Lcom/chess/features/versusbots/w;",
        "Lcom/chess/finishedgames/FinishedGamesViewModel$unsyncedGames$1;",
        "Lcom/chess/finishedgames/m;",
        "Lcom/chess/finishedgames/n;",
        "Lcom/chess/finishedgames/o;"
    };
    private static final PinnedDexRecipe SOURCE = new PinnedDexRecipe("280179", NAME,
            12_253_024, "d7d90641f44363d378eda5a1f93dec419d1ff8a37518953eaa9e583889ca3b7e",
            CLASSES, SIZE, SHA, MOVED);

    private BetaSlot4Recipe() {}

    private static final String BOTS = "Lcom/chess/features/versusbots/";
    private static final String TARGET = BOTS + "game/BotHandler;";
    private static final String BOT = BOTS + "Bot;";
    private static final String VARIANT = "Lcom/chess/chessboard/variants/e;";
    private static final String SETTINGS = BOTS + "ChessEngineSettings;";
    private static final String SELECTOR = "Llocal/retired/AngryDuo;";

    private static ClassDef withSelector(ClassDef target) throws IOException {
        Method original = null;
        for (Method method : target.getMethods()) {
            if (!"a".equals(method.getName()) || !"Ljava/lang/Object;".equals(method.getReturnType())
                    || !method.getParameterTypes().equals(Arrays.asList(BOT,
                        "Lchesscom/explanation_engine/v1/BotMoveConfiguration;", TARGET, VARIANT,
                        BOTS + "ChessClockState;", "Lkotlin/coroutines/jvm/internal/ContinuationImpl;")))
                continue;
            if (original != null) throw new IOException("Ambiguous 280179 bot selector");
            original = method;
        }
        if (original == null || original.getImplementation() == null
                || original.getImplementation().getRegisterCount() != 24)
            throw new IOException("Missing 280179 bot selector");
        MutableMethodImplementation body = new MutableMethodImplementation(original.getImplementation());
        if (body.getInstructions().size() != 141) throw new IOException("Unexpected 280179 selector shape");
        // In the pinned method v18 holds the bot, v2 the variant, v4 the original settings.
        ImmutableMethodReference select = new ImmutableMethodReference(
                SELECTOR, "select", Arrays.asList(BOT, VARIANT, SETTINGS), SETTINGS);
        body.addInstruction(57, new BuilderInstruction22x(Opcode.MOVE_OBJECT_FROM16, 10, 18));
        body.addInstruction(58, new BuilderInstruction35c(Opcode.INVOKE_STATIC, 3, 10, 2, 4, 0, 0, select));
        body.addInstruction(59, new BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT, 4));
        final Method updated = new ImmutableMethod(original.getDefiningClass(), original.getName(),
                original.getParameters(), original.getReturnType(), original.getAccessFlags(),
                original.getAnnotations(), original.getHiddenApiRestrictions(), body);
        return new DexRewriter(new RewriterModule() {
            @Override public Rewriter<Method> getMethodRewriter(Rewriters rewriters) {
                return m -> m.equals(updated) ? updated : m;
            }
        }).getClassDefRewriter().rewrite(target);
    }

    private static int bucket(ClassDef c) {
        // Explicit bucket order instead of relying on platform-dependent HashSet iteration.
        int hash = c.getType().hashCode();
        return (hash ^ (hash >>> 16)) & 32767;
    }

    static byte[] write(File verifiedBase) throws Exception {
        DexBackedDexFile dex = new DexBackedDexFile(null, SOURCE.read(verifiedBase));
        if (dex.getClasses().size() != CLASSES) throw new IOException("Unexpected 280179 slot 4");
        ArrayList<ClassDef> classes = new ArrayList<>(dex.getClasses());
        classes.sort((a, b) -> Integer.compare(bucket(a), bucket(b)));
        Set<String> missing = new HashSet<>(Arrays.asList(MOVED));
        Set<String> seen = new HashSet<>();
        DexPool pool = new DexPool(dex.getOpcodes());
        for (ClassDef c : classes) {
            String type = c.getType();
            if (!seen.add(type)) throw new IOException("Duplicate class in " + NAME);
            if (!missing.remove(type)) pool.internClass(TARGET.equals(type) ? withSelector(c) : c);
        }
        if (!missing.isEmpty() || !seen.contains(TARGET)) throw new IOException("Missing 280179 bot class");
        MemoryDataStore out = new MemoryDataStore(SIZE);
        pool.writeTo(out);
        if (out.getSize() != SIZE) throw new IOException("Unexpected 280179 slot 4 size");
        byte[] bytes = out.getBuffer().length == SIZE ? out.getBuffer() : out.getData();
        PinnedDexRecipe.verify(bytes, WRITER_SHA, "280179 writer", NAME);
        return bytes;
    }

    // Only signed index displacements (-3..3), never DEX bytes. See BetaSlot4RecipeProof.
    private static final String ORDER =
            "eJydW4mW5CAI1J7//+TtbDyhisJkJu/tTuKJHAWiXUop9Srj+Vz97f6u9Ts//NMbtlqoudveJa5sNdttW63vYw3cJL7Bp3xn" +
            "Xa31HxFxTxe61E+hZrNBvbChn/MeaVEHA9Jgq7YRNdrjJJ1Yx5WxOj2GYJ+fH3h+l95Dj7oxR1/5T/kSuZubcdlQ1/5Gqe7l" +
            "fS5kYZ8zeybvRIVTITWU6tVaf74XUjp7Xm6xwEXVmjmrVMXxMnLON52cvy7s//l8D3zh6YUVaQJl9YXa4qXKZEdmKF2zik7Y" +
            "sLMunPt/1j7xGovmUEvf9XyqXGrsLk+UL9Ge5Gubj5VcUuSzoxLHzzUoyRYGsy2yp6XREltZYja0+oEzSI0wdi/fuda2QAWq" +
            "s1/781PKP+ODMB4/R8pcANbUAmGSMW7kMWK0VGBhqW7OmkoI/Q40p1Fy+RJhZ4sOPb2AxPwPcz4Xlq257FC5iRKoG7mpRSGX" +
            "GXgsqHeLHBR0fGRZsVSfgI9p/ak46vbdh1FanzURC+/QUUJGCapCKyrAMtOZrZyxvX2QMQGxP1eEZaXW2Qo8SGTY6mKKe9IR" +
            "eGX4v1cpiXDUjkHN6Nt/uBj/RNASoGKUk55XxtqU264zSrbHP6aX9WI+IXxZZRie+KUMxr0GJ+FI5KG7LP3inr3S+1aq6bkn" +
            "kh4idRExL+UZ3BNLV0tDKLIvGYkFZZWxZ72Y+K/v4+Nt3zH7GwZ8IaHRg21tV3pQfyU/nLIb3+L/NstlWbTaVaKE74d9TQcH" +
            "rkgiIFKfWHotR1luYmusM5573BMyWyQ7kdA0/CylymFmcmuFjxSMLgn81CvuW9+Zt0Ew+jjdJ5haiu9W4GNJiVIvnBDRNJiA" +
            "VcK9pLTSjva8jDgO7QebVahe5C87sn1Kh7eGOaKLqTQ5jb19dLB1efNb6j0Uj/A/EiPg9M2jt1OTnCuIKQye2XKAL3pfy2hy" +
            "z0M+qAL2KEhyGqA50QH8YMQGQ1ivdcmwg4KXI/N38PN+u4CareygE+KyVxkhfs40i7N6jch6lHjcTiwroK1XAdvjSK/GtO3R" +
            "XqC4It0hSMZmNKh6IYKMeSuHek140yPmTF6l9VoJwLg8YbyjFeUUUOdnj5kqUNoqzBUzKJm9ii/aPR+zfmGgsdyGjWiKk8qe" +
            "GXpGq7ti+0lHPPHywZKCwRzi7vUVdjoQGAW9SGZyxWgprEPcd3Cppom3bLIXBJywbDyHmEugzSwWGC61TdOFo2l5Cls+mB5V" +
            "Y0vUPrQa6GQ2FbFvPRbIHbif1+5Wygtq21Slui4UML5YoxHL+KBk/Is+pLjA/GE6LYLxZk4TQ0kQsjczksPG7ZZgfoI19Ugc" +
            "2Icd/UNL1lP4rORq0hzLYED0UTzScFGYxjIaE6WMMEOfpiGLkiw1/pt1b/XcPOclqZyKe0HhV9iP1XWYmE+LFvP5RoOXCg1U" +
            "CNtZ/EHiaQwXKUTJygebCeETXlrGqSUG5ny8UcidrDpO8GOLyGy+Vd4Xz/rmuviIpbMw9WfY3OWaBVRln5U3kKeOTw1Sw16+" +
            "+WkE8B7A4hkWJjNMac4UjbbX0DWeKiuLUFSnsZQijxnLMXOk1HAOTOQXZyU4FdBafGIxc0WAAYdjvmxOPq4r4H1ouid/qJjk" +
            "IJzcZSg5EZ5tMKgWs545KARbOkV8KcIcDZgPULbKPhCGLQC/hRB48DhgMhegMHR/RG9qrRD2aVLFJ9Gofr1EVTBRv7iAnbzb" +
            "pcNpJD6FCcLjDQFPa8j5DsEddhGakWyJYnA8DmVogL40uK7g1jcFs3Pn/qaKqVMCYuRTySqJOls92bNYs2Rh0mIKoKUE5pms" +
            "K9+k2fpoYE1OEIe0HjuyoUqapHL0Kq2/XpFtEZkj/bHmfltpqswocVlDA3NlxILU4hm6Zrqeiru2Bd1Fh6KwDpNL7d/YLO0v" +
            "dTigl90nbH6SdMIJp4/o9Ol8nANewZ3saZhHxKGGD6q3q3yt6XGWgclktjCPmAdEJLq/PicF1flG9x73k0LB10eSTOPMxKZj" +
            "rjue6ATn4LcprnKOTCucsBiDTUmIu9C4hBE26Jhhv91K31Af9xjmJpaCSxYcHzoNlEogYBEJ5l7ZRSuJbJEk4KY6nJ+GkXkA" +
            "cXcWVrnNAPHQ3Usjgft5o5uKQtlPx1gKCfxmInjAhwCuxgQqxKU50Xnm6fSQTm2LXXJcOwlh/+iX6nRbe78lyNDXgcH/UEUv" +
            "PF18wpvAeyhn/1BGQ4vh4ujkECCxpPU9kQBqs60qMFKt7tUT4X+eNpzOHMFu9mlzjTu5cWzzeNqhaKKPzU3YqDqtsqOnYx7Q" +
            "QrqM6QqtYxDBCOhxT6uKJwJqA3siDEgcj8870c9W/eKe1pZlmdbY5RrDpYwABqae8nDAgZ3xZIBAoCa/ymZkqVj89JwAtfjt" +
            "yTx0DFqVJlxws1T95SJ5wUaRxq8YIoVmoiu+vUAWYEhMgp+YxT71gGvjVWSANFFIj13IYxxK+wQrkrD+h4csk4w5zy9kQ5Tl" +
            "N3lvU+iuX6LmDEmxzTgjzsmZwAoXt7JR+fHn8t6xMiEZbVpxlpooYQ1QibBiYSHUCVbL55WhpMcO9dLISCZYPel1baA23jL9" +
            "5lWjD/1L2lcUBD6mb2GERv+lI0j4frVbc10jGMGo5EWJZ0d0nxhULK1DrNYaj64qI3j9XZe7edrtEeUIRhoRBjSdtFf/PDAo" +
            "oLIRZUvw+v5peQwBIpr2SDAbCC6Gx9Ck0V2l7HdxnIDcUQuwzbqsYCbJ1jNnI595WedVJNV4A3ySOS9pG+FCyJEgXB+5ShSb" +
            "4LsQysaxRxNULZ6QGRdT/e/ARCJdMvmdKq8r78fW4iY+UCuK7So9t+Hj8F9pxB+fgOW+DO9Rw5uThv1eqTNX7rolbqXuwdl+" +
            "y8y3VEnbGSRK8+Li2KYs45klVAn+cXFhdDV3ilOLBF+8A6fcIs4y0nnFhFxendFgJLggkdlGZ2NxubDBAbcqKdykPKvyu2Pm" +
            "4DTIGyoqqrpuAa9qGV5kigSl6nb9F6oXVtdrwwnql56LS9c7/FQHTrWs2ev9ypwk9VXvNjpQBTTbUWpiUtP+1k5gB21vsDG9" +
            "EKJ7RDNb3VPbVAVqIUEbeEThPJGO+axI+10yjTU5nqggVpmEBrMhNBqHu8I5qbcHoh73MaTce7P3rF6l8I/VaCuhhsCzkmxc" +
            "jwZ+w7urZZpTK42/V4ZoRaanBoMm57vXNqGQXcZNboj+WLWwri49neqo/yUO9tK3FQjF/wO61Gp5";

    private static final int COUNT = 17_737;
    private static final int ITEMS = 4_646_173;
    private static final int SETS = 5_170_912;
    private static final int SET_COUNT = 15_349;

    // Fixed section boundaries are valid only after the entire writer SHA has matched.
    static int[] references(ByteBuffer dex) throws IOException {
        int[] refs = new int[34_189];
        int cursor = SETS, n = 0;
        for (int i = 0; i < SET_COUNT; i++) {
            int length = dex.getInt(cursor);
            cursor += 4;
            for (int j = 0; j < length; j++, cursor += 4) refs[n++] = cursor;
        }
        if (n != refs.length || cursor != 5_369_064) throw new IOException("Invalid annotation sets");
        return refs;
    }

    static int[] offsets(ByteBuffer dex, int[] refs) throws IOException {
        int[] items = new int[refs.length];
        for (int i = 0; i < refs.length; i++) items[i] = dex.getInt(refs[i]);
        Arrays.sort(items);
        int n = 0;
        for (int offset : items) if (n == 0 || items[n - 1] != offset) items[n++] = offset;
        if (n != COUNT || items[0] != ITEMS) throw new IOException("Invalid annotation offsets");
        return Arrays.copyOf(items, n);
    }

    static byte[] rebuild(File verifiedBase) throws Exception {
        byte[] data = write(verifiedBase);
        ByteBuffer dex = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        int[] refs = references(dex);
        int[] old = offsets(dex, refs);
        int[] updated = new int[COUNT];
        // The last three bytes before annotation_set_item are alignment padding.
        byte[] source = Arrays.copyOfRange(data, ITEMS, SETS - 3);
        int cursor = ITEMS;
        try (DataInputStream order = new DataInputStream(new InflaterInputStream(
                new ByteArrayInputStream(Base64.getDecoder().decode(ORDER))))) {
            for (int i = 0; i < COUNT; i++) {
                int shift = order.readByte();
                int index = i + shift;
                if (Math.abs(shift) > 3 || index < 0 || index >= COUNT || updated[index] != 0)
                    throw new IOException("Invalid annotation permutation");
                int end = index + 1 == COUNT ? SETS - 3 : old[index + 1];
                int length = end - old[index];
                System.arraycopy(source, old[index] - ITEMS, data, cursor, length);
                updated[index] = cursor;
                cursor += length;
            }
            if (order.read() != -1 || cursor != SETS - 3) throw new IOException("Bad annotation count");
        }
        for (int ref : refs) dex.putInt(ref, updated[Arrays.binarySearch(old, dex.getInt(ref))]);
        MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
        sha1.update(data, 32, data.length - 32);
        System.arraycopy(sha1.digest(), 0, data, 12, 20);
        Adler32 checksum = new Adler32();
        checksum.update(data, 12, data.length - 12);
        dex.putInt(8, (int)checksum.getValue());
        PinnedDexRecipe.verify(data, SHA, "280179", NAME);
        return data;
    }
}
