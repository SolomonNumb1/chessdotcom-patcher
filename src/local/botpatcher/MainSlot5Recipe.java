package local.botpatcher;

import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.*;
import com.android.tools.smali.dexlib2.iface.reference.Reference;
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation;
import com.android.tools.smali.dexlib2.builder.instruction.*;
import com.android.tools.smali.dexlib2.immutable.*;
import com.android.tools.smali.dexlib2.immutable.reference.*;
import com.android.tools.smali.dexlib2.writer.io.MemoryDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import static com.android.tools.smali.dexlib2.Opcode.*;
import com.android.tools.smali.dexlib2.rewriter.*;
import java.util.*;
import java.util.zip.*;
import java.io.*;

/**
 * 280171 local game history, archived analysis, bot settings and translated dialogue.
 * Only the additional operations are defined here. Unrelated game code comes from
 * the verified user APK, and the complete generated slot must equal the reference.
 */
final class MainSlot5Recipe {
    static final String NAME = "classes5.dex";
    static final int SIZE = 12_259_336;
    static final String SHA = "00f971a3571f30e35fa725fed20829f1c1c60b8e57113ca6382a774644e3b62b";
    static final String HELPER_NAME = "gotham-280171-helper.dex";
    static final int HELPER_SIZE = 63_836;
    static final String HELPER_SHA = "2c8092b13ea7d5e3fd166354653209833d3cc40f22bc1ce753e1bf26d87eff03";
    private static final String ORIGINAL_SHA = "db28e08a672ebf2a476e2684beb97fade4c98b1742755cca1ae4599a349d12b7";
    private static final int ORIGINAL_SIZE = 12_211_096;
    private MainSlot5Recipe() {}

    private static final String CHAT = "Llocal/gothamru/Chat;";
    private static final String LINE = "Lcom/chess/features/versusbots/game/n0;";
    private static final String STR = "Ljava/lang/String;";
    private static final Set<String> CHANGED = new HashSet<>(Arrays.asList(
            "Lcom/chess/features/analysis/standalone/StandaloneAnalysisActivity$subscribeToUiCommands$$inlined$receiveWhenResumed$1$1;",
            "Lcom/chess/features/analysis/standalone/StandaloneAnalysisActivity;",
            "Lcom/chess/features/analysis/standalone/StandaloneAnalysisViewModel$moveFeedbackState$1;",
            "Lcom/chess/features/analysis/standalone/StandaloneAnalysisViewModel$openingFlow$1$1;",
            "Lcom/chess/features/analysis/standalone/StandaloneAnalysisViewModel;",
            "Lcom/chess/features/gameplayv6/api/a;",
            "Lcom/chess/features/versusbots/archive/ArchivedBotGameActivityV2$b;",
            "Lcom/chess/features/versusbots/archive/ArchivedBotGameActivityV2;",
            "Lcom/chess/features/versusbots/archive/ArchivedBotGameViewModel;",
            "Lcom/chess/features/versusbots/game/BotGameViewModel$uiModel$lambda$3$$inlined$combine$3$1$1;",
            "Lcom/chess/features/versusbots/game/BotHandler;",
            "Lcom/chess/features/versusbots/game/n0;",
            "Lcom/chess/finishedgames/FinishedGamesViewModel$unsyncedGames$1;",
            "Lcom/chess/finishedgames/n;",
            "Lcom/chess/finishedgames/p;",
            "Lcom/chess/finishedgames/q;"));
    private static final Set<String> MOVED = new HashSet<>(Arrays.asList(
            "Lcom/chess/features/versusbots/BotScoresSync$syncScores$2;",
            "Lcom/chess/features/versusbots/archive/i;",
            "Lcom/chess/features/versusbots/game/BotHandler$prepareSpeechAssets$assetsSingle$1;",
            "Lcom/chess/features/versusbots/game/u;",
            "Lcom/chess/features/versusbots/game/w;",
            "Lcom/chess/features/versusbots/groups/w;",
            "Lcom/chess/features/versusbots/l0;"));
    private static final Reference ANALYSIS_OWNER =
            new ImmutableFieldReference("Lcom/chess/features/analysis/standalone/StandaloneAnalysisActivity$subscribeToUiCommands$$inlined$receiveWhenResumed$1$1;", "this$0", "Lcom/chess/features/analysis/standalone/StandaloneAnalysisActivity;");
    private static final Reference ANALYSIS_VM =
            new ImmutableMethodReference("Lcom/chess/features/analysis/standalone/StandaloneAnalysisActivity;", "w3", Arrays.asList(), "Lcom/chess/features/analysis/standalone/StandaloneAnalysisViewModel;");
    private static final Reference ANALYSIS_CONFIG =
            new ImmutableFieldReference("Lcom/chess/features/analysis/standalone/StandaloneAnalysisViewModel;", "d", "Lcom/chess/entities/StandaloneAnalysisGameConfiguration;");
    private static final Reference IS_LOCAL_ANALYSIS =
            new ImmutableMethodReference("Llocal/bothistory/HistoryRows;", "isLocalAnalysis", Arrays.asList("Lcom/chess/entities/StandaloneAnalysisGameConfiguration;"), "Z");
    private static final Reference UNIT =
            new ImmutableFieldReference("Lkotlin/Unit;", "a", "Lkotlin/Unit;");
    private static final Reference FEEDBACK_OWNER =
            new ImmutableFieldReference("Lcom/chess/features/analysis/standalone/StandaloneAnalysisViewModel$moveFeedbackState$1;", "this$0", "Lcom/chess/features/analysis/standalone/StandaloneAnalysisViewModel;");
    private static final Reference ANALYSIS_STATE =
            new ImmutableFieldReference("Lcom/chess/gamereview/api/AnalysisFeatureState;", "b", "Lcom/chess/gamereview/api/AnalysisFeatureState;");
    private static final Reference FLOW_OWNER =
            new ImmutableFieldReference("Lcom/chess/features/analysis/standalone/StandaloneAnalysisViewModel$openingFlow$1$1;", "$this_run", "Lcom/chess/features/analysis/standalone/StandaloneAnalysisViewModel;");
    private static final Reference DEFAULT_FLOW =
            new ImmutableFieldReference("Lcom/chess/features/analysis/standalone/o$c;", "a", "Lcom/chess/features/analysis/standalone/o$c;");
    private static final Reference ANALYSIS_OPTION =
            new ImmutableTypeReference("Lcom/chess/internal/views/StandaloneAnalysisControls$a$b;");
    private static final Reference BOT_CONFIG =
            new ImmutableFieldReference("Lcom/chess/features/versusbots/BotGameState;", "a", "Lcom/chess/features/versusbots/BotGameConfig;");
    private static final Reference BOT_PLAYER =
            new ImmutableFieldReference("Lcom/chess/features/versusbots/BotGameConfig;", "d", "Lcom/chess/features/versusbots/Bot;");
    private static final Reference IS_LOCAL_BOT =
            new ImmutableMethodReference("Llocal/mittens/Speech;", "isLocal", Arrays.asList("Lcom/chess/features/versusbots/Bot;"), "Z");
    private static final Reference FINISHED_GAME =
            new ImmutableMethodReference("Lcom/chess/features/versusbots/archive/ArchivedBotGameActivityV2;", "u3", Arrays.asList(), "Lcom/chess/features/versusbots/FinishedBotGame;");
    private static final Reference IS_LOCAL_GAME =
            new ImmutableMethodReference("Llocal/bothistory/HistoryRows;", "isLocal", Arrays.asList("Lcom/chess/features/versusbots/FinishedBotGame;"), "Z");
    private static final Reference OPTION_TYPE =
            new ImmutableTypeReference("Lcom/chess/utils/palette/dialogs/api/DialogOptionResId;");
    private static final Reference OPTION_INIT =
            new ImmutableMethodReference("Lcom/chess/utils/palette/dialogs/api/DialogOptionResId;", "<init>", Arrays.asList("I", "I", "Z", "Ljava/lang/Integer;", "I"), "V");
    private static final Reference LIST_ADD =
            new ImmutableMethodReference("Ljava/util/ArrayList;", "add", Arrays.asList("Ljava/lang/Object;"), "Z");
    private static final Reference ARCHIVE_OWNER =
            new ImmutableFieldReference("Lcom/chess/features/versusbots/archive/ArchivedBotGameActivityV2$b;", "a", "Lcom/chess/features/versusbots/archive/ArchivedBotGameActivityV2;");
    private static final Reference ANALYZE =
            new ImmutableMethodReference("Llocal/bothistory/HistoryRows;", "analyze", Arrays.asList("Landroid/app/Activity;", "Lcom/chess/features/versusbots/FinishedBotGame;"), "Z");
    private static final Reference EXPORT_DIALOG =
            new ImmutableMethodReference("Llocal/bothistory/HistoryRows;", "exportDialog", Arrays.asList("Landroid/app/Activity;", "Lcom/chess/features/versusbots/FinishedBotGame;"), "Z");
    private static final Reference ARCHIVE_GAME =
            new ImmutableFieldReference("Lcom/chess/features/versusbots/archive/ArchivedBotGameViewModel;", "k", "Lcom/chess/features/versusbots/FinishedBotGame;");
    private static final Reference FALSE_BOX =
            new ImmutableFieldReference("Ljava/lang/Boolean;", "FALSE", "Ljava/lang/Boolean;");
    private static final Reference FLOW_FACTORY =
            new ImmutableMethodReference("Lcom/google/android/ze6;", "e", Arrays.asList("Ljava/lang/Object;"), "Lkotlinx/coroutines/flow/StateFlowImpl;");
    private static final Reference FLOW_TYPE =
            new ImmutableTypeReference("Lcom/google/android/tx6;");
    private static final Reference FLOW_INIT =
            new ImmutableMethodReference("Lcom/google/android/tx6;", "<init>", Arrays.asList("Lcom/google/android/re5;", "Lcom/google/android/e68;"), "V");
    private static final Reference COMBINE_VALUES =
            new ImmutableFieldReference("Lcom/chess/features/versusbots/game/BotGameViewModel$uiModel$lambda$3$$inlined$combine$3$1$1;", "c", "[Ljava/lang/Object;");
    private static final Reference BOT_TYPE =
            new ImmutableTypeReference("Lcom/chess/features/versusbots/Bot;");
    private static final Reference LOCAL_CONSTRUCTOR =
            new ImmutableMethodReference("Lcom/chess/features/versusbots/game/n0;", "<init>", Arrays.asList("Lcom/chess/features/versusbots/game/z0;", "Z", "Lcom/chess/features/versusbots/Bot;"), "V");
    private static final Reference SELECT =
            new ImmutableMethodReference("Llocal/retired/AngryDuo;", "select", Arrays.asList("Lcom/chess/features/versusbots/Bot;", "Lcom/chess/chessboard/variants/e;", "Lcom/chess/features/versusbots/ChessEngineSettings;"), "Lcom/chess/features/versusbots/ChessEngineSettings;");
    private static final Reference ORIGINAL_CONSTRUCTOR =
            new ImmutableMethodReference("Lcom/chess/features/versusbots/game/n0;", "<init>", Arrays.asList("Lcom/chess/features/versusbots/game/z0;", "Z"), "V");
    private static final Reference ORIGINAL_TEXT =
            new ImmutableFieldReference("Lcom/chess/features/versusbots/game/z0;", "a", "Ljava/lang/String;");
    private static final Reference TRANSLATE =
            new ImmutableMethodReference("Llocal/gothamru/Chat;", "translate", Arrays.asList("Ljava/lang/String;", "Lcom/chess/features/versusbots/Bot;"), "Ljava/lang/String;");
    private static final Reference LOCAL_TEXT =
            new ImmutableFieldReference("Lcom/chess/features/versusbots/game/n0;", "gothamRuText", "Ljava/lang/String;");
    private static final Reference MERGE =
            new ImmutableMethodReference("Llocal/bothistory/HistoryRows;", "merge", Arrays.asList("Ljava/util/List;"), "Ljava/util/List;");
    private static final Reference FINISHED_GAME_ROW =
            new ImmutableFieldReference("Lcom/chess/gamereposimpl/j;", "q", "Lcom/chess/features/versusbots/FinishedBotGame;");
    private static final Reference DISPATCH =
            new ImmutableMethodReference("Llocal/bothistory/HistoryRows;", "dispatch", Arrays.asList("Landroid/app/Activity;", "Lcom/chess/features/versusbots/FinishedBotGame;"), "Z");

    private static final class Editor {
        int count;
        Method match(Method m) throws Exception {
            switch (m.toString()) {
            case "Lcom/chess/features/analysis/standalone/StandaloneAnalysisActivity$subscribeToUiCommands$$inlined$receiveWhenResumed$1$1;->invokeSuspend(Ljava/lang/Object;)Ljava/lang/Object;": return edit(m, 0, 199, 208, 15);
            case "Lcom/chess/features/analysis/standalone/StandaloneAnalysisActivity;->O(Lcom/chess/gamereview/api/e;)V": return edit(m, 1, 74, 81, 22);
            case "Lcom/chess/features/analysis/standalone/StandaloneAnalysisActivity;->q1(Lcom/chess/utils/palette/dialogs/api/DialogOption;)V": return edit(m, 2, 104, 111, 14);
            case "Lcom/chess/features/analysis/standalone/StandaloneAnalysisViewModel$moveFeedbackState$1;->invokeSuspend(Ljava/lang/Object;)Ljava/lang/Object;": return edit(m, 3, 58, 64, 10);
            case "Lcom/chess/features/analysis/standalone/StandaloneAnalysisViewModel$openingFlow$1$1;->invokeSuspend(Ljava/lang/Object;)Ljava/lang/Object;": return edit(m, 4, 69, 76, 7);
            case "Lcom/chess/features/analysis/standalone/StandaloneAnalysisViewModel;->g5(Lcom/chess/internal/views/StandaloneAnalysisControls$a;)V": return edit(m, 5, 107, 114, 13);
            case "Lcom/chess/features/analysis/standalone/StandaloneAnalysisViewModel;->h5()V": return edit(m, 6, 41, 46, 3);
            case "Lcom/chess/features/analysis/standalone/StandaloneAnalysisViewModel;->onPause(Lcom/google/android/um4;)V": return edit(m, 7, 10, 15, 5);
            case "Lcom/chess/features/gameplayv6/api/a;->w0(Lcom/chess/features/versusbots/BotGameState;Lchesscom/bots/v2/BotGameAbandonmentReason;)V": return edit(m, 8, 119, 125, 28);
            case "Lcom/chess/features/versusbots/archive/ArchivedBotGameActivityV2$b;->J()V": return edit(m, 9, 68, 90, 12);
            case "Lcom/chess/features/versusbots/archive/ArchivedBotGameActivityV2$b;->f()V": return edit(m, 10, 31, 38, 6);
            case "Lcom/chess/features/versusbots/archive/ArchivedBotGameActivityV2$b;->j()V": return edit(m, 11, 13, 20, 5);
            case "Lcom/chess/features/versusbots/archive/ArchivedBotGameActivityV2$b;->k()V": return edit(m, 12, 7, 14, 4);
            case "Lcom/chess/features/versusbots/archive/ArchivedBotGameActivityV2$b;->x()V": return edit(m, 13, 13, 23, 5);
            case "Lcom/chess/features/versusbots/archive/ArchivedBotGameActivityV2;->D2()V": return edit(m, 14, 11, 17, 5);
            case "Lcom/chess/features/versusbots/archive/ArchivedBotGameActivityV2;->f2()V": return edit(m, 15, 11, 20, 5);
            case "Lcom/chess/features/versusbots/archive/ArchivedBotGameActivityV2;->onCreate(Landroid/os/Bundle;)V": return edit(m, 16, 55, 60, 5);
            case "Lcom/chess/features/versusbots/archive/ArchivedBotGameActivityV2;->q1(Lcom/chess/utils/palette/dialogs/api/DialogOption;)V": return edit(m, 17, 64, 83, 10);
            case "Lcom/chess/features/versusbots/archive/ArchivedBotGameActivityV2;->t2()V": return edit(m, 18, 11, 17, 5);
            case "Lcom/chess/features/versusbots/archive/ArchivedBotGameViewModel;-><init>(Landroid/content/Context;Lcom/chess/errorhandler/c;Lcom/chess/settings/GamesSettingsStore;Lcom/chess/features/versusbots/gameover/e;Lcom/chess/stats/f;Lcom/chess/features/versusbots/archive/ArchivedBotGameExtras;Lcom/chess/features/versusbots/game/l1;Lcom/chess/themes/k0;Lcom/chess/themes/e0;Lcom/chess/themes/d1;Lcom/chess/themes/d;Lcom/chess/features/versusbots/f;Lcom/chess/features/versusbots/archive/o;Lcom/chess/features/versusbots/archive/i;Lcom/chess/utils/android/coroutines/CoroutineContextProvider;Lcom/chess/soundandhaptics/impl/a;Lcom/chess/features/versusbots/groups/p;Lcom/chess/web/a;Lcom/chess/featureflags/b;)V": return edit(m, 19, 454, 465, 54);
            case "Lcom/chess/features/versusbots/game/BotGameViewModel$uiModel$lambda$3$$inlined$combine$3$1$1;->emit(Ljava/lang/Object;Lcom/google/android/i91;)Ljava/lang/Object;": return edit(m, 20, 159, 163, 19);
            case "Lcom/chess/features/versusbots/game/BotHandler;->a(Lcom/chess/features/versusbots/Bot;Lchesscom/explanation_engine/v1/BotMoveConfiguration;Lcom/chess/features/versusbots/game/BotHandler;Lcom/chess/chessboard/variants/e;Lcom/chess/features/versusbots/ChessClockState;Lkotlin/coroutines/jvm/internal/ContinuationImpl;)Ljava/lang/Object;": return edit(m, 21, 141, 144, 24);
            case "Lcom/chess/features/versusbots/game/n0;->invoke(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;": return edit(m, 23, 28, 30, 9);
            case "Lcom/chess/finishedgames/FinishedGamesViewModel$unsyncedGames$1;->invokeSuspend(Ljava/lang/Object;)Ljava/lang/Object;": return edit(m, 24, 105, 107, 11);
            case "Lcom/chess/finishedgames/n;->invoke(Ljava/lang/Object;)Ljava/lang/Object;": return edit(m, 25, 43, 49, 7);
            case "Lcom/chess/finishedgames/p;->invoke(Ljava/lang/Object;)Ljava/lang/Object;": return edit(m, 26, 21, 27, 6);
            case "Lcom/chess/finishedgames/q;->invoke(Ljava/lang/Object;)Ljava/lang/Object;": return edit(m, 27, 47, 52, 6);
            default: return m;
            }
        }

        private Method edit(Method m, int operation, int before, int after, int registers) throws Exception {
            MutableMethodImplementation b = new MutableMethodImplementation(m.getImplementation());
            if (b.getRegisterCount() != registers || b.getInstructions().size() != before)
                throw new IOException("Unexpected method shape: " + operation);
            insert(b, operation);
            if (b.getInstructions().size() != after)
                throw new IOException("Wrong method size: " + operation + " got " + b.getInstructions().size());
            count++;
            return new ImmutableMethod(m.getDefiningClass(), m.getName(), m.getParameters(), m.getReturnType(),
                    m.getAccessFlags(), m.getAnnotations(), m.getHiddenApiRestrictions(), b);
        }

        ClassDef update(ClassDef c) throws Exception {
            List<Method> methods = new ArrayList<>();
            for (Method m : c.getMethods()) methods.add(match(m));
            List<Field> fields = new ArrayList<>();
            for (Field f : c.getFields()) fields.add(f);
            if (LINE.equals(c.getType())) {
                fields.add(new ImmutableField(LINE, "gothamRuText", STR, 2, null, null, null));
                MutableMethodImplementation constructor = new MutableMethodImplementation(5);
                insert(constructor, 22);
                methods.add(new ImmutableMethod(LINE, "<init>", Arrays.asList(
                        new ImmutableMethodParameter("Lcom/chess/features/versusbots/game/z0;", null, null),
                        new ImmutableMethodParameter("Z", null, null),
                        new ImmutableMethodParameter("Lcom/chess/features/versusbots/Bot;", null, null)),
                        "V", 65537, null, null, constructor));
            }
            return new ImmutableClassDef(c.getType(), c.getAccessFlags(), c.getSuperclass(),
                    c.getInterfaces(), c.getSourceFile(), c.getAnnotations(), fields, methods);
        }
    }

    // Reserve branch positions first, then link labels once every target exists.
    // All indexes are guarded by exact stock SHA, method descriptor and frame size.
    private static void insert(MutableMethodImplementation b, int operation) throws Exception {
        switch (operation) {
            case 0: // invokeSuspend in StandaloneAnalysisActivity$subscribeToUiCommands$$inlined$receiveWhenResumed$1$1;
                b.addInstruction(0, new BuilderInstruction22c(IGET_OBJECT, 0, 13, ANALYSIS_OWNER));
                b.addInstruction(1, new BuilderInstruction3rc(INVOKE_VIRTUAL_RANGE, 0, 1, ANALYSIS_VM));
                b.addInstruction(2, new BuilderInstruction11x(MOVE_RESULT_OBJECT, 0));
                b.addInstruction(3, new BuilderInstruction22c(IGET_OBJECT, 0, 0, ANALYSIS_CONFIG));
                b.addInstruction(4, new BuilderInstruction35c(INVOKE_STATIC, 1, 0, 0, 0, 0, 0, IS_LOCAL_ANALYSIS));
                b.addInstruction(5, new BuilderInstruction11x(MOVE_RESULT, 0));
                b.addInstruction(6, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(7, new BuilderInstruction21c(SGET_OBJECT, 0, UNIT));
                b.addInstruction(8, new BuilderInstruction11x(RETURN_OBJECT, 0));
                b.replaceInstruction(6, new BuilderInstruction21t(IF_EQZ, 0, b.newLabelForIndex(9)));
                break;
            case 1: // O in StandaloneAnalysisActivity;
                b.addInstruction(0, new BuilderInstruction3rc(INVOKE_VIRTUAL_RANGE, 20, 1, ANALYSIS_VM));
                b.addInstruction(1, new BuilderInstruction11x(MOVE_RESULT_OBJECT, 0));
                b.addInstruction(2, new BuilderInstruction22c(IGET_OBJECT, 0, 0, ANALYSIS_CONFIG));
                b.addInstruction(3, new BuilderInstruction35c(INVOKE_STATIC, 1, 0, 0, 0, 0, 0, IS_LOCAL_ANALYSIS));
                b.addInstruction(4, new BuilderInstruction11x(MOVE_RESULT, 0));
                b.addInstruction(5, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(6, new BuilderInstruction10x(RETURN_VOID));
                b.replaceInstruction(5, new BuilderInstruction21t(IF_EQZ, 0, b.newLabelForIndex(7)));
                break;
            case 2: // q1 in StandaloneAnalysisActivity;
                b.addInstruction(0, new BuilderInstruction3rc(INVOKE_VIRTUAL_RANGE, 12, 1, ANALYSIS_VM));
                b.addInstruction(1, new BuilderInstruction11x(MOVE_RESULT_OBJECT, 0));
                b.addInstruction(2, new BuilderInstruction22c(IGET_OBJECT, 0, 0, ANALYSIS_CONFIG));
                b.addInstruction(3, new BuilderInstruction35c(INVOKE_STATIC, 1, 0, 0, 0, 0, 0, IS_LOCAL_ANALYSIS));
                b.addInstruction(4, new BuilderInstruction11x(MOVE_RESULT, 0));
                b.addInstruction(5, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(6, new BuilderInstruction10x(RETURN_VOID));
                b.replaceInstruction(5, new BuilderInstruction21t(IF_EQZ, 0, b.newLabelForIndex(7)));
                break;
            case 3: // invokeSuspend in StandaloneAnalysisViewModel$moveFeedbackState$1;
                b.addInstruction(21, new BuilderInstruction22c(IGET_OBJECT, 2, 8, FEEDBACK_OWNER));
                b.addInstruction(22, new BuilderInstruction22c(IGET_OBJECT, 2, 2, ANALYSIS_CONFIG));
                b.addInstruction(23, new BuilderInstruction35c(INVOKE_STATIC, 1, 2, 0, 0, 0, 0, IS_LOCAL_ANALYSIS));
                b.addInstruction(24, new BuilderInstruction11x(MOVE_RESULT, 2));
                b.addInstruction(25, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(26, new BuilderInstruction21c(SGET_OBJECT, 9, ANALYSIS_STATE));
                b.addInstruction(27, new BuilderInstruction10x(RETURN_VOID));
                b.replaceInstruction(25, new BuilderInstruction21t(IF_EQZ, 2, b.newLabelForIndex(28)));
                b.replaceInstruction(27, new BuilderInstruction10t(GOTO, b.newLabelForIndex(54)));
                break;
            case 4: // invokeSuspend in StandaloneAnalysisViewModel$openingFlow$1$1;
                b.addInstruction(0, new BuilderInstruction22c(IGET_OBJECT, 0, 5, FLOW_OWNER));
                b.addInstruction(1, new BuilderInstruction22c(IGET_OBJECT, 0, 0, ANALYSIS_CONFIG));
                b.addInstruction(2, new BuilderInstruction35c(INVOKE_STATIC, 1, 0, 0, 0, 0, 0, IS_LOCAL_ANALYSIS));
                b.addInstruction(3, new BuilderInstruction11x(MOVE_RESULT, 0));
                b.addInstruction(4, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(5, new BuilderInstruction21c(SGET_OBJECT, 0, DEFAULT_FLOW));
                b.addInstruction(6, new BuilderInstruction11x(RETURN_OBJECT, 0));
                b.replaceInstruction(4, new BuilderInstruction21t(IF_EQZ, 0, b.newLabelForIndex(7)));
                break;
            case 5: // g5 in StandaloneAnalysisViewModel;
                b.addInstruction(0, new BuilderInstruction22c(INSTANCE_OF, 0, 12, ANALYSIS_OPTION));
                b.addInstruction(1, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(2, new BuilderInstruction22c(IGET_OBJECT, 0, 11, ANALYSIS_CONFIG));
                b.addInstruction(3, new BuilderInstruction35c(INVOKE_STATIC, 1, 0, 0, 0, 0, 0, IS_LOCAL_ANALYSIS));
                b.addInstruction(4, new BuilderInstruction11x(MOVE_RESULT, 0));
                b.addInstruction(5, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(6, new BuilderInstruction10x(RETURN_VOID));
                b.replaceInstruction(1, new BuilderInstruction21t(IF_EQZ, 0, b.newLabelForIndex(7)));
                b.replaceInstruction(5, new BuilderInstruction21t(IF_EQZ, 0, b.newLabelForIndex(7)));
                break;
            case 6: // h5 in StandaloneAnalysisViewModel;
                b.addInstruction(1, new BuilderInstruction35c(INVOKE_STATIC, 1, 0, 0, 0, 0, 0, IS_LOCAL_ANALYSIS));
                b.addInstruction(2, new BuilderInstruction11x(MOVE_RESULT, 0));
                b.addInstruction(3, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(4, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(5, new BuilderInstruction22c(IGET_OBJECT, 0, 2, ANALYSIS_CONFIG));
                b.replaceInstruction(3, new BuilderInstruction21t(IF_EQZ, 0, b.newLabelForIndex(5)));
                break;
            case 7: // onPause in StandaloneAnalysisViewModel;
                b.addInstruction(0, new BuilderInstruction22c(IGET_OBJECT, 0, 3, ANALYSIS_CONFIG));
                b.addInstruction(1, new BuilderInstruction35c(INVOKE_STATIC, 1, 0, 0, 0, 0, 0, IS_LOCAL_ANALYSIS));
                b.addInstruction(2, new BuilderInstruction11x(MOVE_RESULT, 0));
                b.addInstruction(3, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(4, new BuilderInstruction10x(RETURN_VOID));
                b.replaceInstruction(3, new BuilderInstruction21t(IF_EQZ, 0, b.newLabelForIndex(5)));
                break;
            case 8: // w0 in a;
                b.addInstruction(3, new BuilderInstruction22c(IGET_OBJECT, 1, 0, BOT_CONFIG));
                b.addInstruction(4, new BuilderInstruction22c(IGET_OBJECT, 1, 1, BOT_PLAYER));
                b.addInstruction(5, new BuilderInstruction35c(INVOKE_STATIC, 1, 1, 0, 0, 0, 0, IS_LOCAL_BOT));
                b.addInstruction(6, new BuilderInstruction11x(MOVE_RESULT, 1));
                b.addInstruction(7, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(8, new BuilderInstruction10x(RETURN_VOID));
                b.replaceInstruction(7, new BuilderInstruction21t(IF_EQZ, 1, b.newLabelForIndex(9)));
                break;
            case 9: // J in ArchivedBotGameActivityV2$b;
                b.addInstruction(5, new BuilderInstruction35c(INVOKE_VIRTUAL, 1, 0, 0, 0, 0, 0, FINISHED_GAME));
                b.addInstruction(6, new BuilderInstruction11x(MOVE_RESULT_OBJECT, 3));
                b.addInstruction(7, new BuilderInstruction35c(INVOKE_STATIC, 1, 3, 0, 0, 0, 0, IS_LOCAL_GAME));
                b.addInstruction(8, new BuilderInstruction11x(MOVE_RESULT, 3));
                b.addInstruction(9, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(10, new BuilderInstruction21c(NEW_INSTANCE, 4, OPTION_TYPE));
                b.addInstruction(11, new BuilderInstruction31i(CONST, 5, 2131428491));
                b.addInstruction(12, new BuilderInstruction31i(CONST, 6, 2131954423));
                b.addInstruction(13, new BuilderInstruction11n(CONST_4, 7, 0));
                b.addInstruction(14, new BuilderInstruction11n(CONST_4, 8, 0));
                b.addInstruction(15, new BuilderInstruction21s(CONST_16, 9, 28));
                b.addInstruction(16, new BuilderInstruction3rc(INVOKE_DIRECT_RANGE, 4, 6, OPTION_INIT));
                b.addInstruction(17, new BuilderInstruction35c(INVOKE_VIRTUAL, 2, 2, 4, 0, 0, 0, LIST_ADD));
                b.addInstruction(18, new BuilderInstruction21c(NEW_INSTANCE, 4, OPTION_TYPE));
                b.addInstruction(19, new BuilderInstruction31i(CONST, 5, 2131427689));
                b.addInstruction(20, new BuilderInstruction31i(CONST, 6, 2131957937));
                b.addInstruction(21, new BuilderInstruction11n(CONST_4, 7, 0));
                b.addInstruction(22, new BuilderInstruction11n(CONST_4, 8, 0));
                b.addInstruction(23, new BuilderInstruction21s(CONST_16, 9, 28));
                b.addInstruction(24, new BuilderInstruction3rc(INVOKE_DIRECT_RANGE, 4, 6, OPTION_INIT));
                b.addInstruction(25, new BuilderInstruction35c(INVOKE_VIRTUAL, 2, 2, 4, 0, 0, 0, LIST_ADD));
                b.addInstruction(26, new BuilderInstruction10x(RETURN_VOID));
                b.replaceInstruction(9, new BuilderInstruction21t(IF_EQZ, 3, b.newLabelForIndex(27)));
                b.replaceInstruction(26, new BuilderInstruction10t(GOTO, b.newLabelForIndex(71)));
                break;
            case 10: // f in ArchivedBotGameActivityV2$b;
                b.addInstruction(1, new BuilderInstruction35c(INVOKE_VIRTUAL, 1, 0, 0, 0, 0, 0, FINISHED_GAME));
                b.addInstruction(2, new BuilderInstruction11x(MOVE_RESULT_OBJECT, 1));
                b.addInstruction(3, new BuilderInstruction35c(INVOKE_STATIC, 1, 1, 0, 0, 0, 0, IS_LOCAL_GAME));
                b.addInstruction(4, new BuilderInstruction11x(MOVE_RESULT, 1));
                b.addInstruction(5, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(6, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(7, new BuilderInstruction22c(IGET_OBJECT, 0, 5, ARCHIVE_OWNER));
                b.replaceInstruction(5, new BuilderInstruction21t(IF_EQZ, 1, b.newLabelForIndex(7)));
                break;
            case 11: // j in ArchivedBotGameActivityV2$b;
                b.addInstruction(0, new BuilderInstruction22c(IGET_OBJECT, 0, 4, ARCHIVE_OWNER));
                b.addInstruction(1, new BuilderInstruction35c(INVOKE_VIRTUAL, 1, 0, 0, 0, 0, 0, FINISHED_GAME));
                b.addInstruction(2, new BuilderInstruction11x(MOVE_RESULT_OBJECT, 1));
                b.addInstruction(3, new BuilderInstruction35c(INVOKE_STATIC, 1, 1, 0, 0, 0, 0, IS_LOCAL_GAME));
                b.addInstruction(4, new BuilderInstruction11x(MOVE_RESULT, 1));
                b.addInstruction(5, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(6, new BuilderInstruction10x(RETURN_VOID));
                b.replaceInstruction(5, new BuilderInstruction21t(IF_EQZ, 1, b.newLabelForIndex(7)));
                break;
            case 12: // k in ArchivedBotGameActivityV2$b;
                b.addInstruction(1, new BuilderInstruction35c(INVOKE_VIRTUAL, 1, 0, 0, 0, 0, 0, FINISHED_GAME));
                b.addInstruction(2, new BuilderInstruction11x(MOVE_RESULT_OBJECT, 1));
                b.addInstruction(3, new BuilderInstruction35c(INVOKE_STATIC, 1, 1, 0, 0, 0, 0, IS_LOCAL_GAME));
                b.addInstruction(4, new BuilderInstruction11x(MOVE_RESULT, 1));
                b.addInstruction(5, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(6, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(7, new BuilderInstruction22c(IGET_OBJECT, 0, 3, ARCHIVE_OWNER));
                b.replaceInstruction(5, new BuilderInstruction21t(IF_EQZ, 1, b.newLabelForIndex(7)));
                break;
            case 13: // x in ArchivedBotGameActivityV2$b;
                b.addInstruction(0, new BuilderInstruction22c(IGET_OBJECT, 0, 4, ARCHIVE_OWNER));
                b.addInstruction(1, new BuilderInstruction35c(INVOKE_VIRTUAL, 1, 0, 0, 0, 0, 0, FINISHED_GAME));
                b.addInstruction(2, new BuilderInstruction11x(MOVE_RESULT_OBJECT, 1));
                b.addInstruction(3, new BuilderInstruction35c(INVOKE_STATIC, 1, 1, 0, 0, 0, 0, IS_LOCAL_GAME));
                b.addInstruction(4, new BuilderInstruction11x(MOVE_RESULT, 1));
                b.addInstruction(5, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(6, new BuilderInstruction35c(INVOKE_VIRTUAL, 1, 0, 0, 0, 0, 0, FINISHED_GAME));
                b.addInstruction(7, new BuilderInstruction11x(MOVE_RESULT_OBJECT, 1));
                b.addInstruction(8, new BuilderInstruction35c(INVOKE_STATIC, 2, 0, 1, 0, 0, 0, ANALYZE));
                b.addInstruction(9, new BuilderInstruction10x(RETURN_VOID));
                b.replaceInstruction(5, new BuilderInstruction21t(IF_EQZ, 1, b.newLabelForIndex(10)));
                break;
            case 14: // D2 in ArchivedBotGameActivityV2;
                b.addInstruction(0, new BuilderInstruction35c(INVOKE_VIRTUAL, 1, 4, 0, 0, 0, 0, FINISHED_GAME));
                b.addInstruction(1, new BuilderInstruction11x(MOVE_RESULT_OBJECT, 1));
                b.addInstruction(2, new BuilderInstruction35c(INVOKE_STATIC, 1, 1, 0, 0, 0, 0, IS_LOCAL_GAME));
                b.addInstruction(3, new BuilderInstruction11x(MOVE_RESULT, 1));
                b.addInstruction(4, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(5, new BuilderInstruction10x(RETURN_VOID));
                b.replaceInstruction(4, new BuilderInstruction21t(IF_EQZ, 1, b.newLabelForIndex(6)));
                break;
            case 15: // f2 in ArchivedBotGameActivityV2;
                b.addInstruction(0, new BuilderInstruction35c(INVOKE_VIRTUAL, 1, 4, 0, 0, 0, 0, FINISHED_GAME));
                b.addInstruction(1, new BuilderInstruction11x(MOVE_RESULT_OBJECT, 1));
                b.addInstruction(2, new BuilderInstruction35c(INVOKE_STATIC, 1, 1, 0, 0, 0, 0, IS_LOCAL_GAME));
                b.addInstruction(3, new BuilderInstruction11x(MOVE_RESULT, 1));
                b.addInstruction(4, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(5, new BuilderInstruction35c(INVOKE_VIRTUAL, 1, 4, 0, 0, 0, 0, FINISHED_GAME));
                b.addInstruction(6, new BuilderInstruction11x(MOVE_RESULT_OBJECT, 1));
                b.addInstruction(7, new BuilderInstruction35c(INVOKE_STATIC, 2, 4, 1, 0, 0, 0, EXPORT_DIALOG));
                b.addInstruction(8, new BuilderInstruction10x(RETURN_VOID));
                b.replaceInstruction(4, new BuilderInstruction21t(IF_EQZ, 1, b.newLabelForIndex(9)));
                break;
            case 16: // onCreate in ArchivedBotGameActivityV2;
                b.addInstruction(24, new BuilderInstruction35c(INVOKE_VIRTUAL, 1, 3, 0, 0, 0, 0, FINISHED_GAME));
                b.addInstruction(25, new BuilderInstruction11x(MOVE_RESULT_OBJECT, 4));
                b.addInstruction(26, new BuilderInstruction35c(INVOKE_STATIC, 1, 4, 0, 0, 0, 0, IS_LOCAL_GAME));
                b.addInstruction(27, new BuilderInstruction11x(MOVE_RESULT, 4));
                b.addInstruction(28, new BuilderInstruction10x(RETURN_VOID));
                b.replaceInstruction(28, new BuilderInstruction21t(IF_NEZ, 4, b.newLabelForIndex(44)));
                break;
            case 17: // q1 in ArchivedBotGameActivityV2;
                b.addInstruction(4, new BuilderInstruction35c(INVOKE_VIRTUAL, 1, 8, 0, 0, 0, 0, FINISHED_GAME));
                b.addInstruction(5, new BuilderInstruction11x(MOVE_RESULT_OBJECT, 1));
                b.addInstruction(6, new BuilderInstruction35c(INVOKE_STATIC, 1, 1, 0, 0, 0, 0, IS_LOCAL_GAME));
                b.addInstruction(7, new BuilderInstruction11x(MOVE_RESULT, 1));
                b.addInstruction(8, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(9, new BuilderInstruction31i(CONST, 1, 2131427685));
                b.addInstruction(10, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(11, new BuilderInstruction31i(CONST, 1, 2131427689));
                b.addInstruction(12, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(13, new BuilderInstruction35c(INVOKE_VIRTUAL, 1, 8, 0, 0, 0, 0, FINISHED_GAME));
                b.addInstruction(14, new BuilderInstruction11x(MOVE_RESULT_OBJECT, 1));
                b.addInstruction(15, new BuilderInstruction35c(INVOKE_STATIC, 2, 8, 1, 0, 0, 0, ANALYZE));
                b.addInstruction(16, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(17, new BuilderInstruction31i(CONST, 1, 2131428491));
                b.addInstruction(18, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(19, new BuilderInstruction35c(INVOKE_VIRTUAL, 1, 8, 0, 0, 0, 0, FINISHED_GAME));
                b.addInstruction(20, new BuilderInstruction11x(MOVE_RESULT_OBJECT, 1));
                b.addInstruction(21, new BuilderInstruction35c(INVOKE_STATIC, 2, 8, 1, 0, 0, 0, EXPORT_DIALOG));
                b.addInstruction(22, new BuilderInstruction10x(RETURN_VOID));
                b.replaceInstruction(8, new BuilderInstruction21t(IF_EQZ, 1, b.newLabelForIndex(23)));
                b.replaceInstruction(10, new BuilderInstruction22t(IF_EQ, 0, 1, b.newLabelForIndex(23)));
                b.replaceInstruction(12, new BuilderInstruction22t(IF_NE, 0, 1, b.newLabelForIndex(17)));
                b.replaceInstruction(18, new BuilderInstruction22t(IF_NE, 0, 1, b.newLabelForIndex(22)));
                break;
            case 18: // t2 in ArchivedBotGameActivityV2;
                b.addInstruction(0, new BuilderInstruction35c(INVOKE_VIRTUAL, 1, 4, 0, 0, 0, 0, FINISHED_GAME));
                b.addInstruction(1, new BuilderInstruction11x(MOVE_RESULT_OBJECT, 1));
                b.addInstruction(2, new BuilderInstruction35c(INVOKE_STATIC, 1, 1, 0, 0, 0, 0, IS_LOCAL_GAME));
                b.addInstruction(3, new BuilderInstruction11x(MOVE_RESULT, 1));
                b.addInstruction(4, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(5, new BuilderInstruction10x(RETURN_VOID));
                b.replaceInstruction(4, new BuilderInstruction21t(IF_EQZ, 1, b.newLabelForIndex(6)));
                break;
            case 19: // <init> in ArchivedBotGameViewModel;
                b.addInstruction(221, new BuilderInstruction22c(IGET_OBJECT, 4, 9, ARCHIVE_GAME));
                b.addInstruction(222, new BuilderInstruction35c(INVOKE_STATIC, 1, 4, 0, 0, 0, 0, IS_LOCAL_GAME));
                b.addInstruction(223, new BuilderInstruction11x(MOVE_RESULT, 4));
                b.addInstruction(224, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(225, new BuilderInstruction21c(SGET_OBJECT, 4, FALSE_BOX));
                b.addInstruction(226, new BuilderInstruction35c(INVOKE_STATIC, 1, 4, 0, 0, 0, 0, FLOW_FACTORY));
                b.addInstruction(227, new BuilderInstruction11x(MOVE_RESULT_OBJECT, 4));
                b.addInstruction(228, new BuilderInstruction21c(NEW_INSTANCE, 1, FLOW_TYPE));
                b.addInstruction(229, new BuilderInstruction11n(CONST_4, 2, 0));
                b.addInstruction(230, new BuilderInstruction35c(INVOKE_DIRECT, 3, 1, 4, 2, 0, 0, FLOW_INIT));
                b.addInstruction(231, new BuilderInstruction10x(RETURN_VOID));
                b.replaceInstruction(224, new BuilderInstruction21t(IF_EQZ, 4, b.newLabelForIndex(232)));
                b.replaceInstruction(231, new BuilderInstruction10t(GOTO, b.newLabelForIndex(248)));
                break;
            case 20: // emit in BotGameViewModel$uiModel$lambda$3$$inlined$combine$3$1$1;
                b.addInstruction(117, new BuilderInstruction22c(IGET_OBJECT, 8, 1, COMBINE_VALUES));
                b.addInstruction(118, new BuilderInstruction11n(CONST_4, 15, 2));
                b.addInstruction(119, new BuilderInstruction23x(AGET_OBJECT, 8, 8, 15));
                b.addInstruction(120, new BuilderInstruction21c(CHECK_CAST, 8, BOT_TYPE));
                b.replaceInstruction(122, new BuilderInstruction35c(INVOKE_DIRECT, 4, 15, 12, 9, 8, 0, LOCAL_CONSTRUCTOR));
                break;
            case 21: // a in BotHandler;
                b.addInstruction(57, new BuilderInstruction22x(MOVE_OBJECT_FROM16, 10, 18));
                b.addInstruction(58, new BuilderInstruction35c(INVOKE_STATIC, 3, 10, 2, 4, 0, 0, SELECT));
                b.addInstruction(59, new BuilderInstruction11x(MOVE_RESULT_OBJECT, 4));
                break;
            case 22: // <init> in n0;
                b.addInstruction(0, new BuilderInstruction35c(INVOKE_DIRECT, 3, 1, 2, 3, 0, 0, ORIGINAL_CONSTRUCTOR));
                b.addInstruction(1, new BuilderInstruction22c(IGET_OBJECT, 0, 2, ORIGINAL_TEXT));
                b.addInstruction(2, new BuilderInstruction35c(INVOKE_STATIC, 2, 0, 4, 0, 0, 0, TRANSLATE));
                b.addInstruction(3, new BuilderInstruction11x(MOVE_RESULT_OBJECT, 0));
                b.addInstruction(4, new BuilderInstruction22c(IPUT_OBJECT, 0, 1, LOCAL_TEXT));
                b.addInstruction(5, new BuilderInstruction10x(RETURN_VOID));
                break;
            case 23: // invoke in n0;
                b.addInstruction(17, new BuilderInstruction22c(IGET_OBJECT, 4, 6, LOCAL_TEXT));
                b.addInstruction(18, new BuilderInstruction10x(RETURN_VOID));
                b.replaceInstruction(18, new BuilderInstruction21t(IF_NEZ, 4, b.newLabelForIndex(20)));
                break;
            case 24: // invokeSuspend in FinishedGamesViewModel$unsyncedGames$1;
                b.addInstruction(2, new BuilderInstruction35c(INVOKE_STATIC, 1, 0, 0, 0, 0, 0, MERGE));
                b.addInstruction(3, new BuilderInstruction11x(MOVE_RESULT_OBJECT, 0));
                break;
            case 25: // invoke in n;
                b.addInstruction(5, new BuilderInstruction22c(IGET_OBJECT, 2, 6, FINISHED_GAME_ROW));
                b.addInstruction(6, new BuilderInstruction35c(INVOKE_STATIC, 2, 1, 2, 0, 0, 0, DISPATCH));
                b.addInstruction(7, new BuilderInstruction11x(MOVE_RESULT, 2));
                b.addInstruction(8, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(9, new BuilderInstruction21c(SGET_OBJECT, 6, UNIT));
                b.addInstruction(10, new BuilderInstruction11x(RETURN_OBJECT, 6));
                b.replaceInstruction(8, new BuilderInstruction21t(IF_EQZ, 2, b.newLabelForIndex(11)));
                break;
            case 26: // invoke in p;
                b.addInstruction(5, new BuilderInstruction22c(IGET_OBJECT, 1, 5, FINISHED_GAME_ROW));
                b.addInstruction(6, new BuilderInstruction35c(INVOKE_STATIC, 2, 0, 1, 0, 0, 0, DISPATCH));
                b.addInstruction(7, new BuilderInstruction11x(MOVE_RESULT, 1));
                b.addInstruction(8, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(9, new BuilderInstruction21c(SGET_OBJECT, 5, UNIT));
                b.addInstruction(10, new BuilderInstruction11x(RETURN_OBJECT, 5));
                b.replaceInstruction(8, new BuilderInstruction21t(IF_EQZ, 1, b.newLabelForIndex(11)));
                break;
            case 27: // invoke in q;
                b.addInstruction(30, new BuilderInstruction22c(IGET_OBJECT, 0, 5, FINISHED_GAME_ROW));
                b.addInstruction(31, new BuilderInstruction35c(INVOKE_STATIC, 2, 2, 0, 0, 0, 0, DISPATCH));
                b.addInstruction(32, new BuilderInstruction11x(MOVE_RESULT, 0));
                b.addInstruction(33, new BuilderInstruction10x(RETURN_VOID));
                b.addInstruction(34, new BuilderInstruction21c(SGET_OBJECT, 5, UNIT));
                b.addInstruction(35, new BuilderInstruction11x(RETURN_OBJECT, 5));
                b.replaceInstruction(33, new BuilderInstruction21t(IF_EQZ, 0, b.newLabelForIndex(36)));
                break;
            default: throw new IOException("Unknown local operation");
        }
    }

    private static byte[] read(File base) throws Exception {
        try (ZipFile zip = new ZipFile(base)) {
            ZipEntry slot = null;
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (!NAME.equals(entry.getName())) continue;
                if (slot != null) throw new IOException("Duplicate " + NAME);
                slot = entry;
            }
            if (slot == null || slot.getSize() != ORIGINAL_SIZE)
                throw new IOException("Invalid stock " + NAME);
            byte[] data = new byte[ORIGINAL_SIZE];
            try (DataInputStream in = new DataInputStream(zip.getInputStream(slot))) {
                in.readFully(data);
                if (in.read() != -1) throw new IOException("Oversized " + NAME);
            }
            PinnedDexRecipe.verify(data, ORIGINAL_SHA, "280171", NAME);
            return data;
        }
    }

    // Normalize individual class annotations with a lightweight view.
    // Multi-annotation methods, fields and parameters require complete normalization.
    // Keep method bodies backed by the input buffer instead of materializing an
    // immutable copy of every instruction in the 16k-class slot.
    private static final Rewriter<ClassDef> ORDERED = new ClassDefRewriter(new DexRewriter(new RewriterModule())) {
        @Override public ClassDef rewrite(final ClassDef c) {
            for (Method m : c.getMethods()) {
                if (m.getAnnotations().size() > 1) return ImmutableClassDef.of(c);
                for (MethodParameter p : m.getParameters())
                    if (p.getAnnotations().size() > 1) return ImmutableClassDef.of(c);
            }
            for (Field f : c.getFields())
                if (f.getAnnotations().size() > 1) return ImmutableClassDef.of(c);
            if (c.getAnnotations().size() < 2) return c;
            return new RewrittenClassDef(c) {
                @Override public Set<? extends Annotation> getAnnotations() {
                    return ImmutableAnnotation.immutableSetOf(c.getAnnotations());
                }
                @Override public String getType() { return c.getType(); }
                @Override public String getSuperclass() { return c.getSuperclass(); }
                @Override public List<String> getInterfaces() { return c.getInterfaces(); }
                @Override public Iterable<? extends Field> getStaticFields() { return c.getStaticFields(); }
                @Override public Iterable<? extends Field> getInstanceFields() { return c.getInstanceFields(); }
                @Override public Iterable<? extends Field> getFields() { return c.getFields(); }
                @Override public Iterable<? extends Method> getDirectMethods() { return c.getDirectMethods(); }
                @Override public Iterable<? extends Method> getVirtualMethods() { return c.getVirtualMethods(); }
                @Override public Iterable<? extends Method> getMethods() { return c.getMethods(); }
            };
        }
    };

    // The pinned writer used Java's 32768-bucket ordering. Make it explicit so
    // ART dictionary iteration order cannot silently change the serialized bytes.
    private static int rank(String type) {
        int h = type.hashCode();
        return (h ^ (h >>> 16)) & 32767;
    }

    static byte[] rebuild(File verifiedBase, byte[] helper) throws Exception {
        if (helper == null || helper.length != HELPER_SIZE) throw new IOException("Invalid Gotham helper");
        PinnedDexRecipe.verify(helper, HELPER_SHA, "280171", HELPER_NAME);
        DexBackedDexFile local = new DexBackedDexFile(null, helper);
        if (local.getClasses().size() != 1) throw new IOException("Invalid Gotham inventory");
        ClassDef chat = local.getClasses().iterator().next();
        if (!CHAT.equals(chat.getType())) throw new IOException("Wrong Gotham class");

        DexBackedDexFile stock = new DexBackedDexFile(null, read(verifiedBase));
        Editor editor = new Editor();
        Map<String,ClassDef> classes = new LinkedHashMap<>();
        Set<String> missing = new HashSet<>(MOVED);
        int updated = 0;
        for (ClassDef c : stock.getClasses()) {
            String type = c.getType();
            if (MOVED.contains(type)) {
                if (!missing.remove(type)) throw new IOException("Duplicate relocation");
                continue;
            }
            if (classes.containsKey(type)) throw new IOException("Duplicate " + type);
            if (CHANGED.contains(type)) {
                classes.put(type, editor.update(c));
                updated++;
            } else classes.put(type, c);
        }
        if (!missing.isEmpty() || classes.size() != 16_358 || updated != 16
                || editor.count != 27 || classes.containsKey(CHAT))
            throw new IOException("Unexpected 280171 slot 5 inventory");
        classes.put(CHAT, chat);
        List<String> order = new ArrayList<>(classes.keySet());
        Collections.sort(order, (a, b) -> Integer.compare(rank(a), rank(b)));
        DexPool pool = new DexPool(stock.getOpcodes());
        for (String type : order) pool.internClass(ORDERED.rewrite(classes.get(type)));
        MemoryDataStore out = new MemoryDataStore(SIZE);
        pool.writeTo(out);
        if (out.getSize() != SIZE) throw new IOException("Wrong " + NAME + " size");
        byte[] result = out.getBuffer();
        if (result.length != SIZE) result = out.getData();
        PinnedDexRecipe.verify(result, SHA, "280171", NAME);
        return result;
    }
}
