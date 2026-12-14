package local.botpatcher;

import static com.android.tools.smali.dexlib2.Opcode.*;
import com.android.tools.smali.dexlib2.Opcode;
import com.android.tools.smali.dexlib2.builder.BuilderInstruction;
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation;
import com.android.tools.smali.dexlib2.builder.instruction.*;
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod;
import com.android.tools.smali.dexlib2.immutable.reference.*;
import com.android.tools.smali.dexlib2.rewriter.*;
import com.android.tools.smali.dexlib2.writer.io.MemoryDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import java.io.File;
import java.io.IOException;
import java.util.*;


/** 280171 only: insert the local speech, archive and offline scoreboard hooks into seven stock classes. */
final class BotSpeechDexRecipe {
    static final String NAME = "classes11.dex";
    static final int SIZE = 88392;
    static final String SHA = "fa6ce0620e1935bc6a49249063304728233150de14d750363a4cfa2ab2055683";
    private static final String ROOT = "Lcom/chess/features/versusbots/";
    private static final String[] TYPES = {
        ROOT + "BotScoresSync$syncScores$2;", ROOT + "archive/i;",
        ROOT + "game/BotHandler$prepareSpeechAssets$assetsSingle$1;", ROOT + "game/u;",
        ROOT + "game/w;", ROOT + "groups/w;", ROOT + "l0;"
    };
    private static final String BOT = ROOT + "Bot;";
    private static final String CONFIG = ROOT + "game/h1$a;";
    private static final String SPEECH = "Llocal/mittens/Speech;";
    private static final String STR = "Ljava/lang/String;";
    private static final String OBJ = "Ljava/lang/Object;";

    private BotSpeechDexRecipe() {}

    private static BuilderInstruction invoke(Opcode op, String type, String method, String result,
                                             int[] args, String... params) {
        int[] r = Arrays.copyOf(args, 5);
        return new BuilderInstruction35c(op, args.length, r[0], r[1], r[2], r[3], r[4],
                new ImmutableMethodReference(type, method, Arrays.asList(params), result));
    }

    private static BuilderInstruction check(boolean uuid, int register) {
        return invoke(INVOKE_STATIC, uuid ? "Llocal/mittens/FanCatalog;" : SPEECH,
                uuid ? "isKnownUuid" : "isLocal", "Z", new int[]{register}, uuid ? OBJ : BOT);
    }

    private static BuilderInstruction field(int a, int b, String owner, String name, String type) {
        return new BuilderInstruction22c(IGET_OBJECT, a, b, new ImmutableFieldReference(owner, name, type));
    }

    private static BuilderInstruction create(int a, String type) {
        return new BuilderInstruction21c(NEW_INSTANCE, a, new ImmutableTypeReference(type));
    }

    private static BuilderInstruction branch(MutableMethodImplementation body, Opcode op, int reg, int target) {
        return new BuilderInstruction21t(op, reg, body.newLabelForIndex(target));
    }

    private static BuilderInstruction jump(MutableMethodImplementation body, int target) {
        return new BuilderInstruction20t(GOTO_16, body.newLabelForIndex(target));
    }

    // Reserve all insertion ranges before binding branches to destination instruction indices.
    private static void reserve(MutableMethodImplementation body, int at, int count) {
        for (int i = 0; i < count; i++) body.addInstruction(at + i, new BuilderInstruction10x(NOP));
    }

    private static void emit(MutableMethodImplementation body, int at, BuilderInstruction... instructions) {
        for (BuilderInstruction i : instructions) body.replaceInstruction(at++, i);
    }

    private static void archive(MutableMethodImplementation body, boolean uuid) {
        int at = uuid ? 0 : 3;
        String error = "Ljava/lang/UnsupportedOperationException;";
        String failure = ROOT + "archive/r$b;";
        reserve(body, at, 11);
        emit(body, at, branch(body, IF_EQZ, uuid ? 10 : 3, at + 11),
                uuid ? field(4, 10, "Lcom/chess/db/model/b;", "i", STR) : field(0, 3, CONFIG, "a", BOT),
                check(uuid, uuid ? 4 : 0), new BuilderInstruction11x(MOVE_RESULT, 0),
                branch(body, IF_EQZ, 0, at + 11), create(0, error),
                new BuilderInstruction21c(CONST_STRING, 4, new ImmutableStringReference("Локальные партии с Миттенс не синхронизируются")),
                invoke(INVOKE_DIRECT, error, "<init>", "V", new int[]{0, 4}, STR),
                create(4, failure), invoke(INVOKE_DIRECT, failure, "<init>", "V", new int[]{4, 0}, "Ljava/lang/Throwable;"),
                new BuilderInstruction11x(RETURN_OBJECT, 4));
    }

    private static void assets(MutableMethodImplementation body) {
        String wrapper = "Lcom/chess/internal/utils/h;";
        String personality = ROOT + "Bot$PersonalityBot;";
        reserve(body, 19, 8);
        reserve(body, 72, 7);
        emit(body, 19, check(false, 5), new BuilderInstruction11x(MOVE_RESULT, 1),
                branch(body, IF_EQZ, 1, 27), invoke(INVOKE_STATIC, SPEECH, "encoded", STR, new int[]{5}, BOT),
                new BuilderInstruction11x(MOVE_RESULT_OBJECT, 1), create(0, wrapper),
                invoke(INVOKE_DIRECT, wrapper, "<init>", "V", new int[]{0, 1}, OBJ),
                new BuilderInstruction11x(RETURN_OBJECT, 0));
        emit(body, 72, field(0, 4, TYPES[2], "$bot", BOT),
                new BuilderInstruction22c(INSTANCE_OF, 1, 0, new ImmutableTypeReference(personality)),
                branch(body, IF_EQZ, 1, 79), new BuilderInstruction21c(CHECK_CAST, 0, new ImmutableTypeReference(personality)),
                field(1, 0, personality, "i", STR),
                invoke(INVOKE_STATIC, "Llocal/botru/Overlay;", "choose", STR, new int[]{1, 5}, STR, STR),
                new BuilderInstruction11x(MOVE_RESULT_OBJECT, 5));
    }

    private static void gameplay(MutableMethodImplementation body) {
        String move = "Lcom/chess/chessboard/variants/e;";
        String list = "Ljava/util/List;";
        String event = ROOT + "game/g1$e$a;";
        String state = ROOT + "game/m1$p0;";
        reserve(body, 352, 16);
        reserve(body, 706, 7);
        reserve(body, 789, 3);
        reserve(body, 881, 5);
        // The existing menu-state branch must enter the local speech block, not skip it.
        com.android.tools.smali.dexlib2.builder.BuilderOffsetInstruction branch =
                (com.android.tools.smali.dexlib2.builder.BuilderOffsetInstruction) body.getInstructions().get(347);
        com.android.tools.smali.dexlib2.builder.Label label = branch.getTarget();
        if (label.getLocation().getIndex() != 368 || !label.getLocation().getLabels().remove(label))
            throw new IllegalStateException("Unexpected local speech branch");
        body.getInstructions().get(352).getLocation().getLabels().add(label);
        emit(body, 352, new BuilderInstruction11n(CONST_4, 13, 3),
                new BuilderInstruction22t(IF_EQ, 6, 13, body.newLabelForIndex(368)),
                new BuilderInstruction21c(CONST_STRING, 13, new ImmutableStringReference("just(...)")),
                invoke(INVOKE_STATIC, SPEECH, "message", list, new int[]{10, 7, 14, 9},
                        BOT, move, "Lcom/chess/entities/Color;", "Lcom/chess/entities/GameResult;"),
                new BuilderInstruction11x(MOVE_RESULT_OBJECT, 16), branch(body, IF_EQZ, 16, 368),
                new BuilderInstruction12x(MOVE_WIDE, 3, 2), new BuilderInstruction12x(MOVE_OBJECT, 12, 7),
                new BuilderInstruction11n(CONST_4, 7, 3), create(2, event),
                new BuilderInstruction22x(MOVE_OBJECT_FROM16, 6, 16),
                invoke(INVOKE_DIRECT, event, "<init>", "V", new int[]{2, 3, 4, 12, 6}, "J", move, list),
                new BuilderInstruction11n(CONST_4, 6, 0),
                invoke(INVOKE_STATIC, "Lcom/google/android/ew7;", "g", "Lcom/google/android/sw7;", new int[]{2}, OBJ),
                new BuilderInstruction11x(MOVE_RESULT_OBJECT, 2), jump(body, 484));
        emit(body, 706, new BuilderInstruction12x(MOVE_OBJECT, 4, 6),
                new BuilderInstruction21c(CHECK_CAST, 4, new ImmutableTypeReference(state)),
                field(4, 4, state, "a", BOT), check(false, 4), new BuilderInstruction11x(MOVE_RESULT, 4),
                branch(body, IF_EQZ, 4, 713), jump(body, 1275));
        emit(body, 789, check(false, 2), new BuilderInstruction11x(MOVE_RESULT, 4),
                branch(body, IF_NEZ, 4, 863));
        emit(body, 881, check(false, 6), new BuilderInstruction11x(MOVE_RESULT, 11),
                branch(body, IF_EQZ, 11, 886),
                invoke(INVOKE_STATIC, "Llocal/bothistory/Recorder;", "record", "V", new int[]{9, 0},
                        ROOT + "BotGameConfig;", CONFIG), jump(body, 977));
    }

    private static ClassDef edit(ClassDef type, int role) throws IOException {
        final Map<Method,Method> edits = new HashMap<>();
        for (Method method : type.getMethods()) {
            if (method.getImplementation() == null) continue;
            String name = method.getName();
            MutableMethodImplementation body = new MutableMethodImplementation(method.getImplementation());
            int count = body.getInstructions().size();
            int regs = body.getRegisterCount();
            if (role == 0 && "invokeSuspend".equals(name) && count == 160 && regs == 13) {
                reserve(body, 62, 3);
                emit(body, 62, check(true, 8), new BuilderInstruction11x(MOVE_RESULT, 9), branch(body, IF_NEZ, 9, 54));
            } else if (role == 1 && "c".equals(name) && count == 219 && regs == 37) {
                archive(body, false);
            } else if (role == 1 && "e".equals(name) && count == 127 && regs == 12) {
                archive(body, true);
            } else if (role == 2 && "invokeSuspend".equals(name) && count == 67 && regs == 6) {
                assets(body);
            } else if (role == 3 && "call".equals(name) && count == 254 && regs == 40) {
                reserve(body, 12, 4);
                emit(body, 12, check(false, 7), new BuilderInstruction11x(MOVE_RESULT, 8),
                        branch(body, IF_EQZ, 8, 16), new BuilderInstruction11n(CONST_4, 2, 1));
            } else if (role == 4 && "invoke".equals(name) && count == 1250 && regs == 46) {
                gameplay(body);
            } else if (role == 5 && "a".equals(name) && count == 141 && regs == 20) {
                reserve(body, 2, 5);
                emit(body, 2, check(false, 2), new BuilderInstruction11x(MOVE_RESULT, 0), branch(body, IF_EQZ, 0, 7),
                        new BuilderInstruction11n(CONST_4, 0, 0), new BuilderInstruction11x(RETURN_OBJECT, 0));
            } else if (role == 6 && "b".equals(name) && count == 65 && regs == 11) {
                reserve(body, 0, 7);
                emit(body, 0, check(true, 9), new BuilderInstruction11x(MOVE_RESULT, 0), branch(body, IF_EQZ, 0, 7),
                        new BuilderInstruction11n(CONST_4, 0, 0),
                        invoke(INVOKE_STATIC, "Ljava/lang/Integer;", "valueOf", "Ljava/lang/Integer;", new int[]{0}, "I"),
                        new BuilderInstruction11x(MOVE_RESULT_OBJECT, 0), new BuilderInstruction11x(RETURN_OBJECT, 0));
            } else continue;
            edits.put(method, new ImmutableMethod(method.getDefiningClass(), method.getName(),
                    method.getParameters(), method.getReturnType(), method.getAccessFlags(),
                    method.getAnnotations(), method.getHiddenApiRestrictions(), body));
        }
        if (edits.size() != (role == 1 ? 2 : 1)) throw new IOException("Unexpected 280171 bot speech shape");
        return new DexRewriter(new RewriterModule() {
            @Override public Rewriter<Method> getMethodRewriter(Rewriters rewriters) {
                return m -> edits.containsKey(m) ? edits.get(m) : m;
            }
        }).getClassDefRewriter().rewrite(type);
    }

    static byte[] rebuild(File verifiedBase, byte[] mittens) throws Exception {
        ClassDef helper = MenuDexRecipe.mittens(mittens).get(SPEECH);
        DexBackedDexFile stock = new DexBackedDexFile(null, MenuDexRecipe.readStock(verifiedBase, "classes5.dex",
                12_211_096, "db28e08a672ebf2a476e2684beb97fade4c98b1742755cca1ae4599a349d12b7"));
        List<String> wanted = Arrays.asList(TYPES);
        Map<String, ClassDef> moved = new HashMap<>();
        int count = 0;
        for (ClassDef c : stock.getClasses()) {
            count++;
            if (wanted.contains(c.getType()) && moved.put(c.getType(), c) != null)
                throw new IOException("Duplicate speech class");
        }
        if (count != 16_365 || moved.size() != TYPES.length)
            throw new IOException("Unexpected speech source inventory");
        DexPool pool = new DexPool(stock.getOpcodes());
        for (int i = 0; i < TYPES.length; i++) pool.internClass(edit(moved.get(TYPES[i]), i));
        pool.internClass(helper);
        MemoryDataStore out = new MemoryDataStore(SIZE);
        pool.writeTo(out);
        if (out.getSize() != SIZE) throw new IOException("Unexpected speech DEX size");
        byte[] result = out.getData();
        PinnedDexRecipe.verify(result, SHA, "280171", NAME);
        return result;
    }
}
