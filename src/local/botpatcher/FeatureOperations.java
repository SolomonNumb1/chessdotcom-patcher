package local.botpatcher;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import local.botpatcher.core.AssetOperation;
import local.botpatcher.core.FileSet;
import local.botpatcher.core.Operation;
import local.botpatcher.core.OperationEngine;

/** Transaction boundary for verified transforms. Arrays are immutable, as in FileSet. */
final class FeatureOperations {
    static final String COACH = "assets/local-coach/v1/";
    private static final String STOCK = COACH + "stock-ru/";
    private FeatureOperations() {}

    /** Only structural incompatibility can be downgraded to a missing feature. */
    static final class UnsupportedLayout extends IOException {
        UnsupportedLayout(String message) { super(message); }
    }

    interface Transform {
        boolean apply(Map<String, byte[]> staged) throws Exception;
    }

    private static boolean dex(String path) {
        return path != null && path.matches("classes(?:[2-9]|[1-9][0-9])?[.]dex");
    }

    private static void validate(byte[] bytes, boolean dex) throws IOException {
        if (bytes == null || bytes.length == 0 || (dex && bytes.length > 32_000_000))
            throw new IOException("invalid feature output size");
    }

    static Map<String, byte[]> speech(Map<String, byte[]> selected, Map<String, byte[]> hooks)
            throws IOException {
        if (hooks.size() < 2 || hooks.size() > 3 || selected.size() < 2
                || !selected.containsKey(SpeechAssets.MANIFEST))
            throw new IOException("incomplete adaptive speech output");
        List<Operation> ops = new ArrayList<>();
        for (Map.Entry<String, byte[]> e : selected.entrySet()) {
            String name = e.getKey();
            if (!SpeechAssets.MANIFEST.equals(name)
                    && !(name != null && name.startsWith(SpeechAssets.DIR) && name.endsWith(".bzp")))
                throw new IOException("unexpected adaptive speech file");
            validate(e.getValue(), false);
            ops.add(AssetOperation.add(name, e.getValue()));
        }
        for (Map.Entry<String, byte[]> e : hooks.entrySet()) {
            if (!dex(e.getKey())) throw new IOException("unexpected adaptive speech hook");
            validate(e.getValue(), true);
            ops.add(AssetOperation.add(e.getKey(), e.getValue()));
        }
        return OperationEngine.apply(new FileSet(), ops).files();
    }

    // Work on an isolated view. A declined hook cannot leak edits into subsequent steps.
    static boolean transform(Map<String, byte[]> entries, boolean bundle, Transform transform)
            throws Exception {
        Map<String, byte[]> staged = new LinkedHashMap<>(entries);
        try {
            if (!transform.apply(staged)) return false;
        } catch (UnsupportedLayout mismatch) {
            if (mismatch.getSuppressed().length != 0) throw mismatch;
            return false;
        }
        if (!staged.keySet().containsAll(entries.keySet()))
            throw new IOException("transform removed existing files");
        List<Operation> ops = new ArrayList<>();
        boolean hasDex = false;
        for (Map.Entry<String, byte[]> e : staged.entrySet()) {
            String path = e.getKey();
            boolean exists = entries.containsKey(path);
            if (exists && entries.get(path) == e.getValue()) continue;
            boolean code = dex(path);
            if (!code && !(bundle && path != null && path.startsWith(COACH)))
                throw new IOException("unexpected coach transform path");
            validate(e.getValue(), code);
            hasDex |= code;
            // A DEX may already carry bot or prior coach changes. Assets are additions only.
            ops.add(code && exists ? AssetOperation.replace(path, e.getValue())
                                   : AssetOperation.add(path, e.getValue()));
        }
        if (!hasDex) throw new IOException("coach transform produced no DEX");
        publish(entries, ops);
        return true;
    }

    static void profiles(Map<String, byte[]> entries, Map<String, byte[]> bases,
            Map<String, byte[]> profiles, boolean russian) throws IOException {
        if (!profiles.containsKey(COACH + "profiles.json")
                || !bases.containsKey(COACH + "custom-base/en.bzp")
                || !bases.containsKey(COACH + "custom-base/ru.bzp"))
            throw new IOException("incomplete coach profiles");
        List<Operation> ops = new ArrayList<>();
        for (Map.Entry<String, byte[]> e : bases.entrySet()) {
            if (!e.getKey().startsWith(COACH + "custom-base/"))
                throw new IOException("unexpected coach base");
            validate(e.getValue(), false);
            ops.add(AssetOperation.add(e.getKey(), e.getValue()));
        }
        for (Map.Entry<String, byte[]> e : profiles.entrySet()) {
            String path = e.getKey();
            if (!(path.equals(COACH + "profiles.json") || path.startsWith(COACH + "voice/")
                    || path.startsWith(COACH + "custom/")))
                throw new IOException("unexpected coach profile");
            validate(e.getValue(), false);
            ops.add(AssetOperation.add(path, e.getValue()));
        }
        boolean stock = false;
        for (String path : entries.keySet()) {
            if (!path.startsWith(STOCK)) continue;
            stock = true;
            if (!russian) ops.add(AssetOperation.remove(path));
        }
        // Bundle schema 2 checks every required stock ID and codec; legacy schema 1 has none.
        if (russian && !stock) throw new IOException("missing Russian coach pack");
        publish(entries, ops);
    }

    private static void publish(Map<String, byte[]> entries, List<Operation> ops) throws IOException {
        Map<String, byte[]> result = OperationEngine.apply(new FileSet(entries), ops).files();
        entries.clear();
        entries.putAll(result);
    }
}
