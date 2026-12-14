package local.botpatcher;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import local.botpatcher.core.AssetOperation;
import local.botpatcher.core.FileSet;
import local.botpatcher.core.Operation;
import local.botpatcher.core.OperationEngine;

/** The verified bot payload family, not a promise of compatibility based on version alone. */
enum BotPatchProfile {
    FULL_280171,
    STATIC_280179,
    DYNAMIC_280179,
    ADAPTIVE_SPEECH;

    static final String SPEECH_HELPER = "classes12.dex";
    private static final String SELECTION = "assets/patcher-selection/v1/";

    static final String REGISTRY_RECEIPT = "registry-280179.sha256";

    // A legacy profile has a fixed roster. The source-built Registry must be bound to
    // the exact DEX that passed build-time checks, not just the game version.
    static BotPatchProfile betaRegistry(byte[] receipt, String actualSha256) throws IOException {
        if (receipt == null) return STATIC_280179;
        if (receipt.length != 64 || actualSha256 == null || !actualSha256.matches("[0-9a-f]{64}")
                || !actualSha256.equals(new String(receipt, StandardCharsets.US_ASCII)))
            throw new IOException("invalid 280179 registry digest");
        return DYNAMIC_280179;
    }

    boolean supportsCustomBots() { return this == FULL_280171 || this == DYNAMIC_280179; }

    /** Only filter entries after the full bundle has passed its per-entry checks. */
    boolean includesPayload(String path) {
        switch (this) {
            case FULL_280171: return true;
            case DYNAMIC_280179:
            case STATIC_280179: return !path.endsWith(".dex"); // verified separately by BetaProfile
            case ADAPTIVE_SPEECH: return SPEECH_HELPER.equals(path) || path.startsWith(SpeechAssets.DIR);
            default: throw new AssertionError(this);
        }
    }

    /**
     * Publish profiles, dialogue, books and masks as a single transaction. CustomBots
     * has already resolved forced languages, deduplicated books and hashed the slot data.
     * The coach step stages its own mutable copy of this read-only result.
     */
    Map<String, byte[]> assembleRegistry(Map<String, byte[]> payload, Map<String, byte[]> generated,
            byte[] slots, byte[] speech, byte[] selected, byte[] translated) throws IOException {
        if (this == ADAPTIVE_SPEECH) throw new IOException("bot registry unavailable");
        if (!supportsCustomBots() && (slots != null || !generated.isEmpty()))
            throw new IOException("custom bot registry unavailable");
        if ((slots == null) != generated.isEmpty()) throw new IOException("incomplete custom bot files");
        List<Operation> operations = new ArrayList<>();
        for (Map.Entry<String, byte[]> file : generated.entrySet()) {
            String path = file.getKey();
            if (path == null || !path.startsWith("assets/") || path.startsWith(SELECTION)
                    || path.startsWith(SpeechAssets.DIR))
                throw new IOException("invalid custom bot asset");
            operations.add(AssetOperation.add(path, file.getValue()));
        }
        operations.add(AssetOperation.replace(SpeechAssets.MANIFEST, speech));
        if (slots != null) operations.add(AssetOperation.add(SELECTION + "custom-slots.tsv", slots));
        operations.add(AssetOperation.add(SELECTION + "retired.tsv", selected));
        operations.add(AssetOperation.add(SELECTION + "retired-ru.tsv", translated));
        return OperationEngine.apply(new FileSet(payload), operations).files();
    }
}
