package local.botpatcher.core;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

public final class OperationEngineTest {
    public static void main(String[] args) throws Exception {
        byte[] a = bytes("a");
        byte[] b = bytes("b");
        FileSet base = new FileSet();
        base.put("assets/a.txt", a);

        FileSet result =
                OperationEngine.apply(
                        base,
                        Arrays.asList(
                                AssetOperation.add("assets/b.txt", b),
                                AssetOperation.replace("assets/a.txt", bytes("a2")),
                                AssetOperation.addIfAbsent("assets/a.txt", bytes("ignored"))));
        eq("a2", text(result.get("assets/a.txt")), "replace");
        eq("b", text(result.get("assets/b.txt")), "add");
        eq("a", text(base.get("assets/a.txt")), "input untouched");
        check(!base.has("assets/b.txt"), "copy untouched");

        rejects(base, Arrays.asList(AssetOperation.add("assets/a.txt", b)), "add exists");
        rejects(base, Arrays.asList(AssetOperation.replace("assets/none", b)), "replace missing");
        rejects(base, Arrays.asList(AssetOperation.remove("assets/none")), "remove missing");
        rejects(
                base,
                Arrays.asList(
                        AssetOperation.add("assets/c.txt", b),
                        AssetOperation.replace("assets/none", b)),
                "atomic");
        check(!base.has("assets/c.txt"), "failed batch left no trace");

        FileSet removed =
                OperationEngine.apply(
                        base,
                        Arrays.asList(
                                AssetOperation.remove("assets/a.txt"),
                                AssetOperation.removeIfPresent("assets/none")));
        check(!removed.has("assets/a.txt"), "remove");
        eq(0, removed.size(), "remove size");

        EventCatalog catalog;
        try (FileInputStream stream = new FileInputStream("assets/events.tsv")) {
            catalog = EventCatalog.parse(stream);
        }
        byte[] png =
                Base64.getDecoder()
                        .decode(
                                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR4nGP4z8DwHwAFAAH/iZk9HQAAAABJRU5ErkJggg==");
        BotSpec spec = BotSpec.create("engine-bot", "Engine Bot", "Engine test.", 1600);
        spec.sortOrder = 10220;
        Dialogue en = new Dialogue();
        en.setLine("computer", "first_move", 0, "Go.");
        spec.put("en", "Engine Bot", "Engine test.", en);

        FileSet built =
                OperationEngine.apply(
                        new FileSet(),
                        Arrays.asList(new AddBotOperation(spec, catalog, png)));
        check(built.has("assets/retired-bots/v1/engine-bot/en.pb"), "bot profile");
        check(built.has("assets/retired-bots/v1/engine-bot/en.bzp"), "bot pack");
        check(built.has("assets/bots_avatars/local-custom-engine-bot.png"), "bot avatar");

        FileSet conflict = new FileSet();
        conflict.put("assets/bots_avatars/local-custom-engine-bot.png", png);
        rejects(conflict, Arrays.asList(new AddBotOperation(spec, catalog, png)), "bot conflict");
        System.out.println("OperationEngineTest OK");
    }

    private static void rejects(FileSet base, List<Operation> operations, String label) {
        try {
            OperationEngine.apply(base, operations);
            throw new AssertionError(label + " accepted");
        } catch (IOException expected) {
            // ok
        }
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private static String text(byte[] data) {
        return data == null ? null : new String(data, StandardCharsets.UTF_8);
    }

    private static void eq(Object expected, Object actual, String label) {
        if (expected == null ? actual != null : !expected.equals(actual))
            throw new AssertionError(label + ": " + expected + " != " + actual);
    }

    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }
}
