package local.botpatcher.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Everything needed to add one data-only bot: localized profiles, dialogue
 * packs and optional conditional rules.
 *
 * <p>The engine turns this into ordinary assets. No game code is changed, so
 * a new bot survives a Chess.com update exactly like the stock dialogue does.
 */
public final class BotSpec {
    private static final Pattern SLUG = Pattern.compile("[a-z0-9][a-z0-9-]{0,63}");
    private static final Pattern KEY =
            Pattern.compile("botchat-(computer|player)_(.+)");
    private static final Pattern VARIANT = Pattern.compile("-(?:unhinged-)?\\d+$");

    public static final class Text {
        public final String name;
        public final String description;

        public Text(String name, String description) {
            this.name = name;
            this.description = description;
        }
    }

    public final String slug;
    public String uuid;
    public int sortOrder;
    public String avatar;
    public String defaultLocale = "en";
    public BotProfile base = new BotProfile();
    public final TreeMap<String, Text> texts = new TreeMap<>();
    public final TreeMap<String, Dialogue> packs = new TreeMap<>();
    public final RuleSet rules = new RuleSet();

    public BotSpec(String slug, String uuid) {
        this.slug = slug;
        this.uuid = uuid;
    }

    public static BotSpec create(String slug, String name, String description, int rating) {
        BotSpec spec = new BotSpec(slug, UUID.randomUUID().toString());
        spec.base.username = "local-custom-" + slug + "-01";
        spec.base.rating = rating;
        spec.base.skillLevel = BotProfile.levelForRating(rating);
        spec.avatar = "local-custom-" + slug + ".png";
        spec.put(spec.defaultLocale, name, description, new Dialogue());
        return spec;
    }

    public void put(String locale, String name, String description, Dialogue dialogue) {
        if (locale == null || !locale.matches("[a-z]{2,3}(?:[-_][a-z0-9]{2,8})?"))
            throw new IllegalArgumentException("locale");
        if (dialogue == null) throw new IllegalArgumentException("dialogue");
        texts.put(locale, new Text(name, description));
        packs.put(locale, dialogue);
    }

    public String packPath(String locale) {
        return "assets/retired-bots/v1/" + slug + "/" + locale + ".bzp";
    }

    public String profilePath(String locale) {
        return "assets/retired-bots/v1/" + slug + "/" + locale + ".pb";
    }

    public String avatarPath() {
        return "assets/bots_avatars/" + BotProfile.fileName(avatar);
    }

    public BotProfile profile(String locale) {
        Text text = texts.get(locale);
        if (text == null) throw new IllegalArgumentException("locale " + locale);
        BotProfile profile = base.copy();
        profile.uuid = uuid;
        profile.sortOrder = sortOrder;
        profile.name = text.name;
        profile.description = text.description;
        profile.avatar = avatar;
        profile.avatarWithoutBackground = null;
        profile.supportedLanguages = new ArrayList<>();
        return profile;
    }

    public Map<String, byte[]> profiles() {
        Map<String, byte[]> out = new LinkedHashMap<>();
        for (String locale : texts.keySet()) out.put(locale, profile(locale).encode());
        return out;
    }

    public Map<String, byte[]> dialoguePacks() {
        Map<String, byte[]> out = new LinkedHashMap<>();
        for (Map.Entry<String, Dialogue> entry : packs.entrySet())
            out.put(entry.getKey(), Bzp.encode(entry.getValue().json()));
        return out;
    }

    public void validate(EventCatalog catalog) {
        if (slug == null || !SLUG.matcher(slug).matches()) throw new IllegalArgumentException("slug");
        if (texts.isEmpty()) throw new IllegalArgumentException("no locales");
        if (!texts.containsKey(defaultLocale)) throw new IllegalArgumentException("default locale");
        if (sortOrder <= 0) throw new IllegalArgumentException("sortOrder");
        if (avatar == null || avatar.trim().isEmpty()) throw new IllegalArgumentException("avatar");
        for (String locale : texts.keySet()) {
            BotProfile profile = profile(locale);
            profile.validate();
            Dialogue dialogue = packs.get(locale);
            if (dialogue == null || dialogue.isEmpty())
                throw new IllegalArgumentException("empty dialogue " + locale);
            for (String key : dialogue.lines().keySet()) {
                Matcher matcher = KEY.matcher(key);
                if (!matcher.matches()) throw new IllegalArgumentException("key " + key);
                String event = VARIANT.matcher(matcher.group(2)).replaceAll("");
                if (catalog != null && catalog.find(matcher.group(1), event) == null
                        && !EventCatalog.positionKey(event))
                    throw new IllegalArgumentException("unknown event " + key);
            }
        }
        for (Rule rule : rules.rules()) {
            if (catalog != null && catalog.find(rule.side, rule.event) == null)
                throw new IllegalArgumentException("unknown rule event " + rule.event);
        }
    }

    /** Locale list for the UI and for the selection manifest. */
    public List<String> locales() {
        return new ArrayList<>(texts.keySet());
    }
}
