package local.botpatcher;

import java.io.File;

/** Rebuild the 280171 slot from the verified vendor APK. Slot 10 supplies the three relocations. */
final class MainDexRecipe {
    static final String NAME = "classes2.dex";
    static final int SIZE = 10_212_664;
    static final String SHA = "b630cb4d45df77a054835fef4630b9a7412aca9d2a2b4a31d613e53c4faa3add";
    private static final int ORIGINAL_SIZE = 10_214_984;
    private static final String ORIGINAL_SHA = "17e89fe18cbc6621103544411bda9059dfad64719ba0bbbcb06df02516267947";
    private static final String[] MOVED = {
        "Lcom/chess/features/versusbots/CachingBotsStore$loadDataFromLocalCache$1;",
        "Lcom/chess/features/versusbots/h0;",
        "Lcom/chess/features/versusbots/x;"
    };

    private MainDexRecipe() {}

    static byte[] rebuild(File verifiedBase) throws Exception {
        return new PinnedDexRecipe("280171", NAME, ORIGINAL_SIZE, ORIGINAL_SHA,
                10_339, SIZE, SHA, MOVED).rebuild(verifiedBase);
    }
}
