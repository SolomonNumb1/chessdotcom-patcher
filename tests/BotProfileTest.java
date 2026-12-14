package local.botpatcher.core;

import java.util.HashMap;
import java.util.Map;

public final class BotProfileTest {
    public static void main(String[] args) throws Exception {
        BotProfile profile =
                new BotProfile(
                        "14419c1e-3e75-50f9-909d-62dfb8375f05",
                        "local-custom-test-01",
                        "Test Bot",
                        2000);
        profile.sortOrder = 10200;
        profile.description = "A test bot.";
        profile.avatar = "local-custom-test.png";
        profile.personality = BotProfile.PERSONALITY_AGGRESSIVE;
        profile.book = "aggressive";
        byte[] data = profile.encode();

        Map<Integer, Object> fields = parse(data);
        eq("14419c1e-3e75-50f9-909d-62dfb8375f05", fields.get(1), "uuid");
        eq(10200L, fields.get(2), "sort order");
        eq("local-custom-test-01", fields.get(4), "username");
        eq("Test Bot", fields.get(7), "name");
        eq(16L, fields.get(11), "level");
        eq(3L, fields.get(15), "personality");
        eq("aggressive", fields.get(16), "book");
        eq(2000L, fields.get(19), "rating");
        eq("file:///android_asset/bots_avatars/local-custom-test.png", fields.get(30), "image");
        eq(1L, fields.get(36), "can play");
        eq("file:///android_asset/bots_avatars/local-custom-test.png", fields.get(39), "plain avatar");
        if (fields.containsKey(34)) throw new AssertionError("languages should stay unset");

        eq("file:///android_asset/bots_avatars/x.png", BotProfile.avatarUrl("x.png"), "avatar url");
        eq(
                "file:///android_asset/bots_avatars/x.png",
                BotProfile.avatarUrl("/tmp/dir/x.png"),
                "avatar path");

        eq(1, BotProfile.levelForRating(300), "300 level");
        eq(3, BotProfile.levelForRating(500), "500 level");
        eq(7, BotProfile.levelForRating(1000), "1000 level");
        eq(11, BotProfile.levelForRating(1500), "1500 level");
        eq(16, BotProfile.levelForRating(2000), "2000 level");
        eq(21, BotProfile.levelForRating(2600), "2600 level");
        eq(25, BotProfile.levelForRating(4000), "4000 level");
        eq(1, BotProfile.levelForRating(1), "min level");

        BotProfile noDescription = profile.copy();
        noDescription.description = "";
        noDescription.validate();

        BotProfile languages = profile.copy();
        languages.supportedLanguages.add("en");
        languages.supportedLanguages.add("ru");
        Map<Integer, Object> withLanguage = parse(languages.encode());
        eq("ru", withLanguage.get(34), "last language");

        rejects(profile, p -> p.uuid = "nope", "uuid");
        rejects(profile, p -> p.name = "", "name");
        rejects(profile, p -> p.rating = 0, "rating");
        rejects(profile, p -> p.skillLevel = 26, "level");
        rejects(profile, p -> p.avatar = "x.txt", "avatar");
        rejects(profile, p -> p.name = "bad\u202ename", "bidi");
        rejects(profile, p -> p.supportedLanguages.add("../x"), "language");
        eq(14, BotProfile.bundledBooks().length, "bundled opening books");
        String fen = "r3k2r/ppp2ppp/8/8/8/8/PPP2PPP/R3K2R b KQkq - 0 1";
        BotProfile advanced = profile.copy();
        advanced.book = "fischer";
        advanced.fenAsBlack = BotProfile.normalizeStartFen("  " + fen + "  ");
        advanced.countryCode = "fi";
        advanced.ratingText = "!!";
        Map<Integer, Object> advancedFields = parse(advanced.encode());
        eq("fischer", advancedFields.get(16), "opening book ID");
        eq("fi", advancedFields.get(17), "country");
        eq("!!", advancedFields.get(20), "rating label");
        eq(fen, advancedFields.get(37), "FEN as Black");
        eq("", BotProfile.normalizeStartFen(" "), "default FEN");
        for (String valid : new String[] {
                "4k3/8/8/3p4/8/8/8/4K3 w - d6 0 2",
                "4k3/8/8/8/4P3/8/8/4K3 b - e3 0 1",
                "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
                "4k2r/8/8/8/8/8/8/R3K3 b Qk - 0 1",
                "r3k3/8/8/8/8/8/4r3/4K2R w Kq - 2 12",
                "8/8/8/8/8/8/7k/K7 w - - 0 1"})
            eq(valid, BotProfile.normalizeStartFen(valid), "valid FEN");
        for (String invalid : new String[] {
                "4k3/8/8/4P3/8/8/8/4K3 w - d6 0 1",
                "4k3/3n4/8/3p4/8/8/8/4K3 w - d6 0 1",
                "4k3/8/8/8/4P3/4n3/8/4K3 b - e3 0 1",
                "4k3/8/8/8/4p3/8/8/4K3 b - e3 0 1",
                "4k3/8/8/8/8/8/8/4K3 w K - 0 1",
                "4k3/8/8/8/8/8/8/r3K3 w Q - 0 1",
                "4k3/8/8/8/8/8/8/4K3 w k - 0 1",
                "r2k4/8/8/8/8/8/8/4K3 w q - 0 1",
                "4k3/8/8/8/8/8/8/3K3R w K - 0 1",
                "8/8/8/8/8/8/8/3kK3 w - - 0 1",
                "8/8/8/8/8/8/4k3/4K3 w - - 0 1",
                "8/8/8/8/8/8/5k2/4K3 w - - 0 1",
                "4k3/8/8/8/8/8/8/8K w - - 0 1"}) {
            try {
                BotProfile.normalizeStartFen(invalid);
                throw new AssertionError("Invalid FEN accepted: " + invalid);
            } catch (IllegalArgumentException expected) {}
        }
        try {
            BotProfile.normalizeStartFen("8/8/8/8/8/8/8/8 w - - 0 1");
            throw new AssertionError("FEN without kings accepted");
        } catch (IllegalArgumentException expected) {
            // Expected.
        }
        System.out.println("BotProfileTest OK");
    }

    interface Change {
        void apply(BotProfile profile);
    }

    private static void rejects(BotProfile base, Change change, String label) {
        BotProfile copy = base.copy();
        change.apply(copy);
        try {
            copy.validate();
            throw new AssertionError(label + " accepted");
        } catch (IllegalArgumentException expected) {
            // ok
        }
    }

    static Map<Integer, Object> parse(byte[] data) {
        Map<Integer, Object> out = new HashMap<>();
        int i = 0;
        while (i < data.length) {
            long key = 0;
            int shift = 0;
            while (true) {
                int b = data[i++] & 0xFF;
                key |= (long) (b & 0x7F) << shift;
                if ((b & 0x80) == 0) break;
                shift += 7;
            }
            int tag = (int) (key >>> 3);
            int wire = (int) (key & 7);
            if (wire == 0) {
                long value = 0;
                shift = 0;
                while (true) {
                    int b = data[i++] & 0xFF;
                    value |= (long) (b & 0x7F) << shift;
                    if ((b & 0x80) == 0) break;
                    shift += 7;
                }
                out.put(tag, value);
            } else if (wire == 2) {
                int length = 0;
                shift = 0;
                while (true) {
                    int b = data[i++] & 0xFF;
                    length |= (b & 0x7F) << shift;
                    if ((b & 0x80) == 0) break;
                    shift += 7;
                }
                out.put(tag, new String(data, i, length, java.nio.charset.StandardCharsets.UTF_8));
                i += length;
            } else {
                throw new AssertionError("wire " + wire);
            }
        }
        return out;
    }

    static void eq(Object expected, Object actual, String label) {
        if (!expected.equals(actual))
            throw new AssertionError(label + ": " + expected + " != " + actual);
    }
}
