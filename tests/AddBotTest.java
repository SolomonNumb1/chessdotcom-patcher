package local.botpatcher.core;

import java.io.FileInputStream;
import java.util.Base64;
import java.util.Map;

public final class AddBotTest {
    public static void main(String[] args) throws Exception {
        EventCatalog catalog;
        try (FileInputStream stream = new FileInputStream("assets/events.tsv")) {
            catalog = EventCatalog.parse(stream);
        }
        byte[] png =
                Base64.getDecoder()
                        .decode(
                                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR4nGP4z8DwHwAFAAH/iZk9HQAAAABJRU5ErkJggg==");
        if (!AddBot.isPng(png)) throw new AssertionError("png fixture rejected");

        BotSpec spec = BotSpec.create("asset-bot", "Asset Bot", "Asset test.", 1750);
        spec.sortOrder = 10210;
        Dialogue en = new Dialogue();
        en.setLine("computer", "first_move", 0, "Ready.");
        spec.put("en", "Asset Bot", "Asset test.", en);

        Map<String, byte[]> files = new AddBot(spec, catalog, png).apply();
        eq(3, files.size(), "files");
        check(files.containsKey("assets/retired-bots/v1/asset-bot/en.pb"), "profile file");
        check(files.containsKey("assets/retired-bots/v1/asset-bot/en.bzp"), "pack file");
        check(files.containsKey("assets/bots_avatars/local-custom-asset-bot.png"), "avatar file");
        eq(png.length, files.get("assets/bots_avatars/local-custom-asset-bot.png").length, "avatar bytes");
        check(Bzp.decode(files.get("assets/retired-bots/v1/asset-bot/en.bzp")).contains("Ready."), "pack text");

        try {
            new AddBot(spec, catalog, new byte[8]).apply();
            throw new AssertionError("bad avatar accepted");
        } catch (java.io.IOException expected) {
            // ok
        }

        BotSpec custom = BotSpec.create("custom-test-ab12", "Тест", "Свой бот.", 1500);
        custom.sortOrder = 10101;
        custom.put("en", "Test", "Own bot.", customDialogue(false));
        custom.put("ru", "Тест", "Свой бот.", customDialogue(true));
        Map<String, byte[]> own = new AddBot(custom, catalog, png).apply();
        eq(5, own.size(), "custom files");
        for (String locale : new String[] {"en", "ru"}) {
            check(own.containsKey("assets/retired-bots/v1/custom-test-ab12/" + locale + ".pb"),
                    "custom profile " + locale);
            check(own.containsKey("assets/retired-bots/v1/custom-test-ab12/" + locale + ".bzp"),
                    "custom pack " + locale);
        }
        check(own.containsKey("assets/bots_avatars/local-custom-custom-test-ab12.png"),
                "custom avatar");
        check(Bzp.decode(own.get("assets/retired-bots/v1/custom-test-ab12/ru.bzp"))
                .contains("Удачи!"), "custom pack text");

        Dialogue es = customDialogue(false).copy();
        es.setLine("computer", "first_move", 1, "Hola.");
        es.setUnhingedLine("computer", "first_move", 3, "Jaque en camino.");
        es.setTrigger("first_move", 8, 2);
        custom.put("es", "Amigo", "Personalidad local.", es);
        AddBot localized = new AddBot(custom, catalog, png);
        Map<String, byte[]> auto = localized.applyForGame("");
        Map<String, byte[]> spanish = localized.applyForGame("es");
        eq(7, auto.size(), "assets for three languages");
        for (String gameSlot : new String[] {"en", "ru"}) {
            check(java.util.Arrays.equals(auto.get(custom.profilePath("es")),
                    spanish.get(custom.profilePath(gameSlot))), "Spanish profile for " + gameSlot);
            String speech = Bzp.decode(spanish.get(custom.packPath(gameSlot)));
            check(speech.contains("Hola.") && speech.contains("first_move-unhinged-3")
                    && speech.contains("\"plyLimit\":8"), "Spanish dialogue and trigger for " + gameSlot);
        }
        check(!Bzp.decode(auto.get(custom.packPath("en"))).contains("Hola."),
                "automatic English retains independent dialogue");
        check(!Bzp.decode(localized.applyForGame("").get(custom.packPath("ru"))).contains("Hola."),
                "forcing a language did not mutate the source packs");
        try {
            localized.applyForGame("de");
            throw new AssertionError("missing language accepted");
        } catch (java.io.IOException expected) {
            // Expected: choice must be a language the bot has.
        }
        System.out.println("AddBotTest OK");
    }

    private static Dialogue customDialogue(boolean ru) {
        Dialogue d = new Dialogue();
        d.setLine("computer", "first_move", 0, ru ? "Привет!" : "Hello!");
        d.setTrigger("first_move", 0, 0);
        d.setLine("player", "first_move", 0, ru ? "Удачи!" : "Good luck!");
        d.setLine("computer", "idle_banter", 0, ru ? "Не спеши." : "Take your time.");
        d.setLine("computer", "captures", 0, ru ? "Съел." : "Took it.");
        d.setLine("computer", "castles", 0, ru ? "Рокировочка." : "Castling.");
        d.setLine("computer", "gives_check", 0, ru ? "Шах!" : "Check!");
        d.setLine("computer", "win_by_checkmate", 0, ru ? "Мат." : "Mate.");
        d.setLine("computer", "draws", 0, ru ? "Ничья." : "A draw.");
        d.setLine("computer", "opponent_resignation", 0, ru ? "Сдался? Ладно." : "Resigned? Fine.");
        return d;
    }

    private static void eq(Object expected, Object actual, String label) {
        if (expected == null ? actual != null : !expected.equals(actual))
            throw new AssertionError(label + ": " + expected + " != " + actual);
    }

    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }
}
