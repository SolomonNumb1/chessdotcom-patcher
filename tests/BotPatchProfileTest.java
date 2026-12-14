package local.botpatcher;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import local.botpatcher.core.AddBot;
import local.botpatcher.core.BotSpec;
import local.botpatcher.core.Bzp;
import local.botpatcher.core.Dialogue;
import local.botpatcher.core.EventCatalog;

public final class BotPatchProfileTest {
    private static final String DIR = "assets/patcher-selection/v1/";
    private static final String BOOK = "localbook-0123456789abcdef0123456789abcdef";
    private static final byte[] PNG = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR4nGP4z8DwHwAFAAH/iZk9HQAAAABJRU5ErkJggg==");

    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }

    private static byte[] bytes(String s) { return s.getBytes(StandardCharsets.US_ASCII); }

    private static Map<String, byte[]> bot(String slug, EventCatalog catalog, String locale)
            throws IOException {
        BotSpec spec = BotSpec.create(slug, slug, "Test", 1500);
        spec.sortOrder = 10101;
        spec.base.book = BOOK;
        for (String lang : new String[]{"en", "ru", "es"}) {
            Dialogue lines = new Dialogue();
            lines.setLine("computer", "first_move", 0, "Test " + lang);
            spec.put(lang, slug, "Test", lines);
        }
        return new AddBot(spec, catalog, PNG).applyForGame(locale);
    }

    private static void rejected(BotPatchProfile profile, Map<String, byte[]> base,
            Map<String, byte[]> custom, byte[] slots) throws IOException {
        Map<String, byte[]> original = new LinkedHashMap<>(base);
        try {
            profile.assembleRegistry(base, custom, slots, bytes("speech"), bytes("selection"), bytes("ru"));
            throw new AssertionError("invalid batch accepted");
        } catch (IOException expected) {
            check(original.equals(base), "failed transaction modified base");
        }
    }

    public static void main(String[] args) throws Exception {
        String digest = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
        check(BotPatchProfile.betaRegistry(null, digest) == BotPatchProfile.STATIC_280179,
                "legacy beta must not gain slot support");
        check(BotPatchProfile.betaRegistry(bytes(digest), digest) == BotPatchProfile.DYNAMIC_280179,
                "source-built beta registry not enabled");
        for (String invalid : new String[]{"", digest.substring(1), digest + "\n", "a" + digest.substring(1),
                digest.toUpperCase(java.util.Locale.ROOT)}) {
            try {
                BotPatchProfile.betaRegistry(bytes(invalid), digest);
                throw new AssertionError("invalid registry receipt accepted");
            } catch (IOException expected) {
                // A supplied but invalid receipt is a build error, not a feature downgrade.
            }
        }
        BotPatchProfile adaptive = BotPatchProfile.ADAPTIVE_SPEECH;
        check(adaptive.includesPayload(SpeechAssets.MANIFEST)
                && adaptive.includesPayload("classes12.dex")
                && !adaptive.includesPayload("classes10.dex")
                && !adaptive.includesPayload("assets/retired-bots/v1/bot/en.pb"), "adaptive filter");
        check(!adaptive.supportsCustomBots(), "adaptive profile advertised custom slots");
        rejected(adaptive, Collections.emptyMap(), Collections.emptyMap(), null);
        EventCatalog catalog;
        try (FileInputStream in = new FileInputStream("assets/events.tsv")) {
            catalog = EventCatalog.parse(in);
        }
        Map<String, byte[]> custom = new LinkedHashMap<>();
        custom.put("assets/" + BOOK + ".bin", new byte[16]);
        custom.putAll(bot("bot-one", catalog, "es"));
        custom.putAll(bot("bot-two", catalog, ""));
        byte[] slots = bytes("BOTSLOT1\t280171\n");
        byte[] speech = bytes("BOTRU1\t280171\n");
        byte[] selected = bytes("BOTSEL1\t280171\nselected\n");
        byte[] translated = bytes("BOTSEL1\t280171\ntranslated\n");

        for (BotPatchProfile profile : new BotPatchProfile[]{
                BotPatchProfile.FULL_280171, BotPatchProfile.STATIC_280179, BotPatchProfile.DYNAMIC_280179}) {
            check(profile.includesPayload("classes10.dex") == (profile == BotPatchProfile.FULL_280171),
                    "wrong full-profile DEX family");
            check(profile.includesPayload(SpeechAssets.MANIFEST), "missing stock speech manifest");
            Map<String, byte[]> base = new LinkedHashMap<>();
            base.put("assets/retired-bots/v1/stock/en.pb", bytes("stock"));
            base.put(SpeechAssets.MANIFEST, bytes("original"));
            base.put(profile == BotPatchProfile.FULL_280171 ? "classes10.dex" : "classes9.dex", bytes("dex"));
            Map<String, byte[]> noCustom = profile.assembleRegistry(base, Collections.emptyMap(), null,
                    speech, selected, translated);
            check(!noCustom.containsKey(DIR + "custom-slots.tsv") && noCustom.size() == 5,
                    "stock selection without custom bots");
            check(noCustom.get(DIR + "retired.tsv") == selected
                    && noCustom.get(DIR + "retired-ru.tsv") == translated
                    && noCustom.get(SpeechAssets.MANIFEST) == speech, "built-in selections lost");
            if (profile == BotPatchProfile.STATIC_280179) {
                check(!profile.supportsCustomBots(), "static registry advertised custom slots");
                rejected(profile, base, custom, slots);
                rejected(profile, base, custom, null);
                continue;
            }
            check(profile.supportsCustomBots(), "dynamic registry lost custom slots");
            Map<String, byte[]> expected = new LinkedHashMap<>(base);
            expected.putAll(custom);
            expected.put(SpeechAssets.MANIFEST, speech);
            expected.put(DIR + "custom-slots.tsv", slots);
            expected.put(DIR + "retired.tsv", selected);
            expected.put(DIR + "retired-ru.tsv", translated);
            Map<String, byte[]> actual = profile.assembleRegistry(base, custom, slots, speech, selected, translated);
            check(new ArrayList<>(actual.keySet()).equals(new ArrayList<>(expected.keySet())), "entry order");
            for (String key : expected.keySet()) {
                check(Arrays.equals(actual.get(key), expected.get(key)), "content " + key);
            }
            check(base.size() == 3 && Arrays.equals(base.get(SpeechAssets.MANIFEST), bytes("original")),
                    "input mutated");
            for (String lang : new String[]{"ru", "en"}) {
                String suffix = "/" + lang + ".bzp";
                check(Bzp.decode(actual.get("assets/retired-bots/v1/bot-one" + suffix)).contains("Test es"),
                        "forced locale");
                check(Bzp.decode(actual.get("assets/retired-bots/v1/bot-two" + suffix)).contains("Test " + lang),
                        "automatic locale");
            }
            rejected(profile, base, custom, null);
            rejected(profile, base, Collections.singletonMap("classes2.dex", PNG), slots);
            rejected(profile, Collections.emptyMap(), custom, slots);
            base.put(DIR + "retired-ru.tsv", bytes("late conflict"));
            rejected(profile, base, custom, slots);
            base.remove(DIR + "retired-ru.tsv");
            base.put("assets/bots_avatars/local-custom-bot-two.png", PNG);
            rejected(profile, base, custom, slots);
        }
        System.out.println("BotPatchProfileTest OK");
    }
}
