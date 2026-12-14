package local.botpatcher;

import java.io.File;

/** Rebuild the 280179 slot from the verified vendor APK. Slot 9 supplies the five relocations. */
final class BetaDexRecipe {
    static final String NAME = "classes3.dex";
    static final int SIZE = 12_956_544;
    static final String SHA = "18a7590a77038a6e642e6627960a88136d4632fd7c21e8c483f799c0edf8b918";
    private static final int ORIGINAL_SIZE = 12_967_592;
    private static final String ORIGINAL_SHA = "c90190e782ac5a020ea2507d08cbae290d11588036f0764a273309838f2ea189";
    private static final String[] MOVED = {
        "Lcom/chess/features/analysis/standalone/StandaloneAnalysisActivity$subscribeToUiCommands$$inlined$receiveWhenResumed$1$1;",
        "Lcom/chess/features/analysis/standalone/StandaloneAnalysisActivity;",
        "Lcom/chess/features/analysis/standalone/StandaloneAnalysisViewModel$moveFeedbackState$1;",
        "Lcom/chess/features/analysis/standalone/StandaloneAnalysisViewModel$openingFlow$1$1;",
        "Lcom/chess/features/analysis/standalone/StandaloneAnalysisViewModel;"
    };

    private BetaDexRecipe() {}

    static byte[] rebuild(File verifiedBase) throws Exception {
        return new PinnedDexRecipe("280179", NAME, ORIGINAL_SIZE, ORIGINAL_SHA,
                12_048, SIZE, SHA, MOVED).rebuild(verifiedBase);
    }
}
