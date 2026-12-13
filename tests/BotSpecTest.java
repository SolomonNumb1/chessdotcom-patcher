package local.botpatcher.core;

import java.io.FileInputStream;
import java.util.Arrays;
import java.util.Map;

public final class BotSpecTest {
    public static void main(String[] args) throws Exception {
        EventCatalog catalog;
        try (FileInputStream stream = new FileInputStream("assets/events.tsv")) {
            catalog = EventCatalog.parse(stream);
        }

        BotSpec spec = BotSpec.create("test-bot", "Test Bot", "Local test bot.", 1500);
        spec.sortOrder = 10200;
        Dialogue en = new Dialogue();
        en.setLine("computer", "first_move", 0, "Hello!");
        en.setLine("player", "first_move", 1, "Good luck!");
        en.setTrigger("first_move", 0, 0);
        spec.put("en", "Test Bot", "Local test bot.", en);

        Dialogue ru = new Dialogue();
        ru.setLine("computer", "first_move", 0, "Привет!");
        spec.put("ru", "Тестовый бот", "Локальный тестовый бот.", ru);

        Condition condition = new Condition();
        condition.maxPly = 20;
        spec.rules.add(
                new Rule(
                        "test-bot:computer:captures",
                        "computer",
                        "captures",
                        Arrays.asList("Nice capture!"),
                        condition));
        spec.validate(catalog);
        check(spec.uuid.matches("[0-9a-f-]{36}"), "uuid");

        Map<String, byte[]> profiles = spec.profiles();
        eq(2, profiles.size(), "profile locales");
        Map<Integer, Object> enProfile = BotProfileTest.parse(profiles.get("en"));
        eq("Test Bot", enProfile.get(7), "english name");
        eq(
                "file:///android_asset/bots_avatars/local-custom-test-bot.png",
                enProfile.get(30),
                "avatar");
        eq(1500L, enProfile.get(19), "rating");
        eq(11L, enProfile.get(11), "level");
        Map<Integer, Object> ruProfile = BotProfileTest.parse(profiles.get("ru"));
        eq("Тестовый бот", ruProfile.get(7), "russian name");
        eq(spec.uuid, enProfile.get(1), "ru uuid");

        Map<String, byte[]> packs = spec.dialoguePacks();
        eq(2, packs.size(), "pack locales");
        String decoded = Bzp.decode(packs.get("en"));
        check(decoded.contains("\"botchat-computer_first_move\":\"Hello!\""), "english line");
        check(decoded.contains("\"first_move\":{\"plyLimit\":0,\"tier\":0}"), "trigger metadata");
        check(decoded.contains("\"botchat-player_first_move-1\":\"Good luck!\""), "variant line");

        eq("assets/retired-bots/v1/test-bot/en.pb", spec.profilePath("en"), "profile path");
        eq("assets/retired-bots/v1/test-bot/ru.bzp", spec.packPath("ru"), "pack path");
        eq("assets/bots_avatars/local-custom-test-bot.png", spec.avatarPath(), "avatar path");

        BotSpec broken = BotSpec.create("broken-bot", "Broken", "Broken bot.", 1200);
        broken.sortOrder = 10201;
        Dialogue bad = new Dialogue();
        bad.put("botchat-computer_not_a_real_event", "oops");
        broken.put("en", "Broken", "Broken bot.", bad);
        try {
            broken.validate(catalog);
            throw new AssertionError("unknown event accepted");
        } catch (IllegalArgumentException expected) {
            // ok
        }

        BotSpec noPacks = BotSpec.create("no-packs", "No Packs", "No lines.", 1000);
        noPacks.sortOrder = 10202;
        try {
            noPacks.validate(catalog);
            throw new AssertionError("empty dialogue accepted");
        } catch (IllegalArgumentException expected) {
            // ok
        }

        String alien = "rnbqkb1r/pp2pNp1/2p2n1p/8/3P4/8/PPP2PPP/R1BQKBNR b KQkq -";
        check(EventCatalog.positionKey(alien), "valid exact board trigger");
        check(catalog.find("computer", alien) == null, "not part of the stock catalog");
        en.setLine("computer", alien, 1, "ALIEN GAMBIT! MY GAMBIT! MY LEGACY!");
        spec.validate(catalog);
        check(Bzp.decode(spec.dialoguePacks().get("en")).contains(alien + "-1"),
                "exact position survives speech packing");
        check(!EventCatalog.positionKey(alien + " 0 6"), "only the four-field game key is valid");
        check(!EventCatalog.positionKey("8/8/8/8/8/8/8/8 w - -"), "invalid board rejected");
        System.out.println("BotSpecTest OK");
    }

    private static void eq(Object expected, Object actual, String label) {
        if (expected == null ? actual != null : !expected.equals(actual))
            throw new AssertionError(label + ": " + expected + " != " + actual);
    }

    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }
}
