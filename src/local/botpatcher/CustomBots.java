package local.botpatcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.net.Uri;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import local.botpatcher.core.AddBot;
import local.botpatcher.core.BotProfile;
import local.botpatcher.core.BotArchive;
import local.botpatcher.core.OpeningBook;
import local.botpatcher.core.BotSpec;
import local.botpatcher.core.Dialogue;
import local.botpatcher.core.EventCatalog;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Local custom bots created on the phone.
 *
 * <p>Each bot is a directory under {@code files/custom-bots/<slug>} with a
 * human-readable {@code spec.json} and a {@code avatar.png}. At build time the
 * bot is encoded by the core ({@code BotSpec} + {@code AddBot}) into the same
 * assets the stock local bots use, so the game needs no code changes.
 *
 * <p>Schema 2 stores every editable part: localized names and descriptions,
 * localized dialogue packs with any number of variants per event, trigger
 * metadata, actions, the personality style and whether the bot is included in
 * the next patch. Schema 1 bots are migrated in memory and written back on the
 * next edit.
 */
final class CustomBots {
    static final int SIZE = 384;
    static final int MAX_BOTS = 32;
    static final int MIN_RATING = BotFormValidator.MIN_RATING, MAX_RATING = BotFormValidator.MAX_RATING;
    static final int DEFAULT_RATING = 1500;
    static final int MAX_REPLIES = 20;
    static final int MAX_LOCALES = 24;
    private static final int MAX_SPEC_BYTES = 2 * 1024 * 1024;
    static final String EN = "en", RU = "ru";

    static final int[] STYLES = {
        BotProfile.PERSONALITY_DEFAULT,
        BotProfile.PERSONALITY_BEGINNER,
        BotProfile.PERSONALITY_AGGRESSIVE,
        BotProfile.PERSONALITY_POSITIONAL,
        BotProfile.PERSONALITY_DEFENSIVE,
        BotProfile.PERSONALITY_ENDGAME,
        BotProfile.PERSONALITY_HUMAN,
        BotProfile.PERSONALITY_ACTIVE,
        BotProfile.PERSONALITY_NEW_TO_CHESS,
        BotProfile.PERSONALITY_UNLEASHED
    };

    private CustomBots() {}

    static final class Text {
        final String name, description;

        Text(String name, String description) {
            this.name = name;
            this.description = description;
        }
    }

    static final class Bot {
        final String slug, uuid;
        final int order;
        int rating, style;
        int skillOverride; // zero keeps the level derived from the rating
        boolean adapt;
        String playLocale = "";
        String book = BotProfile.DEFAULT_BOOK;
        String fenAsWhite = "", fenAsBlack = "", ratingText = "", countryCode = "xx";
        boolean enabled;
        final Map<String, Text> texts = new LinkedHashMap<>();
        final Map<String, Dialogue> packs = new LinkedHashMap<>();
        Bitmap art;
        byte[] png;

        Bot(String slug, String uuid, int order, int rating, int style, boolean enabled) {
            this.slug = slug;
            this.uuid = uuid;
            this.order = order;
            this.rating = rating;
            this.style = style;
            this.enabled = enabled;
        }

        Text text(String locale) {
            Text value = texts.get(locale);
            if (value != null) return value;
            value = texts.get(EN);
            if (value != null) return value;
            for (Text candidate : texts.values()) return candidate;
            return new Text("", "");
        }

        Dialogue pack(String locale) {
            Dialogue value = packs.get(locale);
            if (value != null) return value;
            value = packs.get(EN);
            if (value != null) return value;
            for (Dialogue candidate : packs.values()) return candidate;
            return new Dialogue();
        }

        String name() {
            return text(EN).name;
        }

        String description() {
            return text(EN).description;
        }
    }

    static String localeCode(String input) {
        String code = input.trim().replace('_', '-').toLowerCase(Locale.ROOT);
        if (!code.matches("[a-z]{2,3}(?:-[a-z0-9]{2,8})?")) return null;
        return Locale.forLanguageTag(code).getLanguage().isEmpty() ? null : code;
    }

    static String localeLabel(String code) {
        Locale locale = Locale.forLanguageTag(code);
        return locale.getDisplayName() + " (" + code + ")";
    }

    static File root(Context c) {
        return new File(c.getFilesDir(), "custom-bots");
    }

    static List<Bot> list(Context c) {
        List<Bot> out = new ArrayList<>();
        File[] dirs = ProfileStorage.profileDirectories(root(c));
        if (dirs == null) return out;
        for (File dir : dirs) {
            try {
                out.add(load(c, dir));
            } catch (Exception ignored) {
                // a broken bot directory must not break the list
            }
        }
        out.sort((a, b) -> Integer.compare(a.order, b.order));
        return out;
    }

    static List<Bot> listEnabled(Context c) {
        List<Bot> out = new ArrayList<>();
        for (Bot bot : list(c)) if (bot.enabled) out.add(bot);
        return out;
    }

    static Bot find(Context c, String slug) {
        if (slug == null) return null;
        File dir = new File(root(c), slug);
        if (!dir.isDirectory()) return null;
        try {
            return load(c, dir);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static synchronized Bot load(Context c, File dir) throws Exception {
        new BotProfileFiles(dir).recover();
        JSONObject o =
                new JSONObject(
                        new String(
                                read(new File(dir, "spec.json"), MAX_SPEC_BYTES),
                                StandardCharsets.UTF_8));
        Bot bot = parseBot(o, dir.getName());
        loadAvatar(dir, bot);
        return bot;
    }

    private static Bot parseBot(JSONObject o, String expectedSlug) throws Exception {
        int schema = o.optInt("schema", 0);
        if (schema != 1 && schema != 2) throw new IOException("schema");
        String slug = o.getString("slug"), uuid = o.getString("uuid");
        if (!slug.equals(expectedSlug) || !uuid.matches("[0-9a-fA-F-]{36}")) throw new IOException("id");
        int rating = o.getInt("rating");
        int order = o.optInt("order", 0);
        Bot bot =
                new Bot(
                        slug,
                        uuid,
                        order,
                        rating,
                        o.optInt("style", BotProfile.PERSONALITY_DEFAULT),
                        o.optBoolean("enabled", true));
        int level = o.optInt("skillOverride", 0);
        bot.skillOverride = level >= 1 && level <= BotProfile.MAX_LEVEL ? level : 0;
        bot.adapt = o.optBoolean("adapt", false);
        bot.book = o.optString("book", BotProfile.DEFAULT_BOOK);
        if (!OpeningBooks.isCustom(bot.book)
                && !java.util.Arrays.asList(BotProfile.bundledBooks()).contains(bot.book))
            bot.book = BotProfile.DEFAULT_BOOK;
        bot.fenAsWhite = o.optString("fenAsWhite", "");
        bot.fenAsBlack = o.optString("fenAsBlack", "");
        bot.ratingText = o.optString("ratingText", "");
        bot.countryCode = o.optString("countryCode", "xx");
        if (schema == 1) {
            String name = o.getString("name");
            String description = o.optString("description", "");
            String greeting = o.optString("greeting", "Hello!");
            bot.texts.put(EN, new Text(name, description));
            bot.texts.put(RU, new Text(name, description));
            bot.packs.put(EN, defaults(greeting, false));
            bot.packs.put(RU, defaults(greeting, true));
        } else {
            JSONObject locales = o.getJSONObject("locales");
            for (Iterator<String> it = locales.keys(); it.hasNext(); ) {
                String locale = it.next();
                JSONObject row = locales.getJSONObject(locale);
                bot.texts.put(locale, new Text(row.getString("name"), row.optString("description", "")));
            }
            JSONObject dialogue = o.getJSONObject("dialogue");
            for (Iterator<String> it = dialogue.keys(); it.hasNext(); ) {
                String locale = it.next();
                bot.packs.put(locale, parseDialogue(dialogue.getJSONObject(locale)));
            }
            if (bot.texts.isEmpty()) throw new IOException("locales");
            if (!bot.texts.containsKey(EN)) {
                Text first = bot.text(EN);
                bot.texts.put(EN, new Text(first.name, first.description));
            }
            if (!bot.texts.containsKey(RU)) {
                Text first = bot.text(RU);
                bot.texts.put(RU, new Text(first.name, first.description));
            }
            for (String locale : bot.texts.keySet())
                if (!bot.packs.containsKey(locale) || bot.packs.get(locale).isEmpty())
                    bot.packs.put(locale, defaults("Hello!", RU.equals(locale)));
            String forced = o.optString("playLocale", "");
            if (bot.texts.containsKey(forced)) bot.playLocale = forced;
        }
        return bot;
    }

    private static void loadAvatar(File dir, Bot bot) throws IOException {
        File png = new File(dir, "avatar.png");
        if (png.isFile()) {
            bot.png = read(png, 2 * 1024 * 1024);
            if (!AddBot.isPng(bot.png)) bot.png = null;
        }
        if (bot.png == null) {
            bot.art = placeholder(bot.name());
            bot.png = png(bot.art);
        } else {
            bot.art = BitmapFactory.decodeByteArray(bot.png, 0, bot.png.length);
            if (bot.art == null) {
                bot.art = placeholder(bot.name());
                bot.png = png(bot.art);
            }
        }
    }

    static Bot create(
            Context c, String name, int rating, String greeting, String description, Bitmap avatar)
            throws IOException {
        String clean = name == null ? "" : name.trim();
        if (clean.isEmpty() || clean.length() > 40) throw new IOException("name");
        for (int i = 0; i < clean.length(); i++) {
            char ch = clean.charAt(i);
            if (Character.isISOControl(ch)) throw new IOException("name");
        }
        if (rating < MIN_RATING || rating > MAX_RATING) throw new IOException("rating");
        String hello = greeting == null ? "" : greeting.trim();
        boolean localizeGreeting = hello.isEmpty();
        if (localizeGreeting) hello = "Hello!";
        if (hello.length() > 300) throw new IOException("greeting");
        String about = description == null ? "" : description.trim();
        if (about.length() > 300) throw new IOException("description");
        List<Bot> existing = list(c);
        if (existing.size() >= MAX_BOTS) throw new IOException("too many bots");

        String uuid = UUID.randomUUID().toString();
        String slug = slugify(clean, uuid);
        int order = 0;
        for (Bot bot : existing) order = Math.max(order, bot.order);

        Bot bot =
                new Bot(
                        slug,
                        uuid,
                        order + 1,
                        rating,
                        BotProfile.PERSONALITY_DEFAULT,
                        true);
        bot.texts.put(EN, new Text(clean, about));
        bot.texts.put(RU, new Text("", about));
        bot.packs.put(EN, defaults(hello, false));
        bot.packs.put(RU, defaults(localizeGreeting ? "Привет!" : hello, true));
        bot.art = avatar == null ? placeholder(clean) : square(avatar);
        bot.png = png(bot.art);
        save(bot, new File(root(c), slug));
        return bot;
    }

    static void save(Context c, Bot bot) throws IOException {
        save(bot, new File(root(c), bot.slug));
    }

    // Reload under the same lock as selectBook. The form does not own dialogue,
    // extra locales, enablement or book choices, which may have changed separately.
    static synchronized Bot saveEditor(Context c, String slug, BotFormValidator.Values values,
            Bitmap avatar, byte[] png) throws IOException {
        Bot updated = find(c, slug);
        if (updated == null) throw new IOException("bot not found");
        updated.texts.put(EN, new Text(values.name, values.aboutEn));
        updated.texts.put(RU, new Text(values.ruName, values.aboutRu));
        updated.rating = values.rating;
        updated.skillOverride = values.skill;
        updated.style = values.style;
        updated.adapt = values.adapt;
        updated.fenAsWhite = values.white;
        updated.fenAsBlack = values.black;
        updated.ratingText = values.label;
        updated.countryCode = values.country;
        if (avatar != null) {
            if (png == null) throw new IOException("missing avatar data");
            updated.art = avatar;
            updated.png = png;
        }
        save(updated, new File(root(c), slug), avatar != null);
        return updated;
    }

    static synchronized void selectBook(Context c, String slug, String book) throws IOException {
        Bot saved = find(c, slug);
        if (saved == null) throw new IOException("bot not found");
        if (OpeningBooks.isCustom(book) && !OpeningBooks.present(c, book))
            throw new IOException("opening book not found");
        saved.book = book;
        save(saved, new File(root(c), saved.slug), false);
    }

    private static void save(Bot bot, File dir) throws IOException {
        save(bot, dir, true);
    }

    private static synchronized void save(Bot bot, File dir, boolean saveImage) throws IOException {
        // A stale editor must not restore a reference to a book removed in the meantime.
        if (OpeningBooks.isCustom(bot.book)
                && !OpeningBooks.presentIn(dir.getParentFile().getParentFile(), bot.book))
            throw new IOException("opening book not found");
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("storage");
        new BotProfileFiles(dir).save(encodeBot(bot), saveImage ? bot.png : null);
    }

    private static byte[] encodeBot(Bot bot) throws IOException {
        JSONObject o = new JSONObject();
        try {
            o.put("schema", 2);
            o.put("slug", bot.slug);
            o.put("uuid", bot.uuid);
            o.put("rating", bot.rating);
            o.put("order", bot.order);
            o.put("style", bot.style);
            if (bot.skillOverride > 0) o.put("skillOverride", bot.skillOverride);
            if (bot.adapt) o.put("adapt", true);
            if (!BotProfile.DEFAULT_BOOK.equals(bot.book)) o.put("book", bot.book);
            if (!bot.fenAsWhite.isEmpty()) o.put("fenAsWhite", bot.fenAsWhite);
            if (!bot.fenAsBlack.isEmpty()) o.put("fenAsBlack", bot.fenAsBlack);
            if (!bot.ratingText.isEmpty()) o.put("ratingText", bot.ratingText);
            if (!"xx".equals(bot.countryCode)) o.put("countryCode", bot.countryCode);
            if (!bot.playLocale.isEmpty()) o.put("playLocale", bot.playLocale);
            o.put("enabled", bot.enabled);
            JSONObject locales = new JSONObject();
            for (Map.Entry<String, Text> entry : bot.texts.entrySet()) {
                JSONObject row = new JSONObject();
                row.put("name", entry.getValue().name);
                row.put("description", entry.getValue().description);
                locales.put(entry.getKey(), row);
            }
            o.put("locales", locales);
            JSONObject dialogue = new JSONObject();
            for (Map.Entry<String, Dialogue> entry : bot.packs.entrySet())
                dialogue.put(entry.getKey(), encodeDialogue(entry.getValue()));
            o.put("dialogue", dialogue);
        } catch (Exception e) {
            throw new IOException("spec", e);
        }
        byte[] spec = o.toString().getBytes(StandardCharsets.UTF_8);
        if (spec.length > MAX_SPEC_BYTES) throw new IOException("spec size");
        return spec;
    }

    static void exportBot(Context c, String slug, java.io.OutputStream destination) throws IOException {
        Bot bot = find(c, slug);
        if (bot == null) throw new IOException("bot not found");
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put(BotArchive.SPEC, encodeBot(bot));
        files.put(BotArchive.AVATAR, bot.png);
        if (OpeningBooks.isCustom(bot.book)) {
            files.put(BotArchive.BOOK, OpeningBooks.readBook(c, bot.book));
            files.put(BotArchive.BOOK_NAME, OpeningBooks.name(c, bot.book).getBytes(StandardCharsets.UTF_8));
            OpeningBooks.Source source = OpeningBooks.source(c, bot.book);
            if (source != null) files.put(BotArchive.SOURCE, OpeningBooks.sourceBytes(source));
        }
        BotArchive.write(destination, files);
    }

    static synchronized Bot importBot(Context c, InputStream file) throws IOException {
        Map<String, byte[]> files = BotArchive.read(file);
        List<Bot> existing = list(c);
        if (existing.size() >= MAX_BOTS) throw new IOException("bot limit reached");
        try {
            String document = StandardCharsets.UTF_8.newDecoder()
                    .decode(java.nio.ByteBuffer.wrap(files.get(BotArchive.SPEC))).toString();
            JSONObject config = new JSONObject(document);
            if (config.optInt("schema") != 2) throw new IOException("unsupported bot profile version");
            JSONObject locales = config.getJSONObject("locales");
            JSONObject dialogue = config.getJSONObject("dialogue");
            if (locales.length() > MAX_LOCALES || !locales.has(EN) || !locales.has(RU)
                    || dialogue.length() != locales.length()) throw new IOException("invalid bot languages");
            for (Iterator<String> it = locales.keys(); it.hasNext();) {
                String locale = it.next();
                if (!locale.equals(localeCode(locale)) || !dialogue.has(locale)
                        || locales.getJSONObject(locale).getString("name").length() > 40)
                    throw new IOException("invalid bot language or name");
                JSONObject data = dialogue.getJSONObject(locale);
                if (data.getJSONObject("lines").length() == 0)
                    throw new IOException("empty dialogue pack");
            }
            String name = locales.getJSONObject(EN).getString("name");
            if (name.length() > 40 || name.trim().isEmpty()) throw new IOException("invalid bot name");
            String book = config.optString("book", BotProfile.DEFAULT_BOOK);
            boolean customBook = OpeningBooks.isCustom(book);
            if (customBook != files.containsKey(BotArchive.BOOK)
                    || (!customBook && !java.util.Arrays.asList(BotProfile.bundledBooks()).contains(book)))
                throw new IOException("invalid opening book reference");
            String uuid = UUID.randomUUID().toString();
            String slug = slugify(name, uuid);
            int order = 0;
            for (Bot bot : existing) order = Math.max(order, bot.order);
            config.put("uuid", uuid);
            config.put("slug", slug);
            config.put("order", order + 1);
            // Importing never changes what is selected for the next patch.
            config.put("enabled", false);
            Bot bot = parseBot(config, slug);
            if (bot.rating < MIN_RATING || bot.rating > MAX_RATING
                    || !java.util.Arrays.stream(STYLES).anyMatch(value -> value == bot.style))
                throw new IOException("invalid rating or style");
            bot.fenAsWhite = BotProfile.normalizeStartFen(bot.fenAsWhite);
            bot.fenAsBlack = BotProfile.normalizeStartFen(bot.fenAsBlack);
            for (Dialogue pack : bot.packs.values())
                if (!pack.actions().isEmpty()) throw new IOException("only text replies are supported");
            try (InputStream events = c.getAssets().open("events.tsv")) {
                botSpec(bot).validate(EventCatalog.parse(events));
            }
            byte[] picture = files.get(BotArchive.AVATAR);
            BitmapFactory.Options size = new BitmapFactory.Options();
            size.inJustDecodeBounds = true;
            if (!AddBot.isPng(picture)) throw new IOException("invalid avatar");
            BitmapFactory.decodeByteArray(picture, 0, picture.length, size);
            if (size.outWidth < 1 || size.outWidth > SIZE || size.outHeight < 1 || size.outHeight > SIZE)
                throw new IOException("invalid avatar dimensions");
            bot.art = BitmapFactory.decodeByteArray(picture, 0, picture.length);
            if (bot.art == null) throw new IOException("invalid avatar");
            bot.png = picture;

            File root = root(c);
            if (!root.isDirectory() && !root.mkdirs()) throw new IOException("storage");
            File dir = new File(root, slug);
            if (dir.exists()) throw new IOException("bot already exists");
            File stage = new File(root, ".import-" + uuid);
            if (!stage.mkdir()) throw new IOException("import staging");
            try {
                if (customBook) {
                    String title = StandardCharsets.UTF_8.newDecoder()
                            .decode(java.nio.ByteBuffer.wrap(files.get(BotArchive.BOOK_NAME))).toString();
                    byte[] bin = files.get(BotArchive.BOOK), sourceBytes = files.get(BotArchive.SOURCE);
                    OpeningBooks.Source source = sourceBytes == null ? null : OpeningBooks.parseSource(sourceBytes);
                    if (source != null && !java.util.Arrays.equals(bin,
                            OpeningBook.fromPgn(source.pgn, source.side, source.plies, source.uniform)))
                        throw new IOException("opening book and source do not match");
                    // importBot holds CustomBots.class. Keep the same bots -> books lock
                    // order as deleteUnused so no concurrent save can adopt this new book.
                    synchronized (OpeningBooks.class) {
                        OpeningBooks.Entry importedBook = OpeningBooks.save(c, title, bin, source);
                        bot.book = importedBook.id;
                        try {
                            publishImport(bot, stage, dir);
                        } catch (IOException | RuntimeException failure) {
                            if (importedBook.created) {
                                try { OpeningBooks.deleteUnused(c, importedBook.id); }
                                catch (IOException | RuntimeException rollback) { failure.addSuppressed(rollback); }
                            }
                            throw failure;
                        }
                    }
                } else {
                    publishImport(bot, stage, dir);
                }
            } finally {
                if (stage.isDirectory()) {
                    for (String part : new String[] {"spec.json", "avatar.png", "spec.json.tmp", "avatar.png.tmp",
                            ".spec.next", ".avatar.next", ".avatar.previous", ".avatar.absent"})
                        new File(stage, part).delete();
                    stage.delete();
                }
            }
            return bot;
        } catch (IOException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IOException("invalid bot profile", ex);
        }
    }

    private static void publishImport(Bot bot, File stage, File dir) throws IOException {
        save(bot, stage);
        if (dir.exists() || !stage.renameTo(dir)) throw new IOException("could not finish importing");
    }

    // Unlike list(), do not silently skip disabled bots or a spec with a broken avatar.
    // Fail closed on unreadable profiles, since their references cannot be ruled out.
    static synchronized java.util.Set<String> usedBooks(Context c) throws IOException {
        java.util.Set<String> used = new java.util.HashSet<>();
        File directory = root(c);
        if (!directory.exists()) return used;
        File[] dirs = ProfileStorage.profileDirectories(directory);
        if (dirs == null) throw new IOException("cannot list bot profiles");
        for (File dir : dirs) {
            byte[] data = read(new File(dir, "spec.json"), MAX_SPEC_BYTES);
            try {
                JSONObject spec = new JSONObject(StandardCharsets.UTF_8.newDecoder()
                        .decode(java.nio.ByteBuffer.wrap(data)).toString());
                int schema = spec.getInt("schema");
                if (schema != 1 && schema != 2) throw new IOException("unknown bot schema");
                if (spec.has("book")) used.add(spec.getString("book"));
            } catch (org.json.JSONException ex) {
                throw new IOException("cannot read bot profile", ex);
            }
        }
        return used;
    }

    static synchronized void delete(Context c, String slug) throws IOException {
        File dir = new File(root(c), slug);
        if (!dir.isDirectory() || !slug.equals(dir.getName())) throw new IOException("bot");
        File[] files = dir.listFiles();
        if (files != null)
            for (File f : files) if (!f.delete()) throw new IOException("delete");
        if (!dir.delete()) throw new IOException("delete");
    }

    /** Generated files plus the overlay slot table that points at them. */
    static final class Build {
        final Map<String, byte[]> files;
        final byte[] slots;

        Build(Map<String, byte[]> files, byte[] slots) {
            this.files = files;
            this.slots = slots;
        }
    }

    /** Files the build adds to the patched APK, keyed by APK entry name. */
    static Build assets(Context c, List<Bot> bots, EventCatalog catalog) throws IOException {
        Map<String, byte[]> out = new LinkedHashMap<>();
        StringBuilder slots = new StringBuilder("BOTSLOT1\t280171\n");
        long bookBytes = 0;
        for (Bot bot : bots) {
            BotSpec spec = botSpec(bot);
            if (OpeningBooks.isCustom(bot.book)) {
                String asset = "assets/" + bot.book + ".bin";
                if (!out.containsKey(asset)) {
                    byte[] data = OpeningBooks.readBook(c, bot.book);
                    bookBytes += data.length;
                    if (bookBytes > 24L * 1024 * 1024) throw new IOException("custom books exceed 24 MiB");
                    out.put(asset, data);
                }
            }
            Map<String, byte[]> files = new AddBot(spec, catalog, bot.png).applyForGame(bot.playLocale);
            for (Map.Entry<String, byte[]> e : files.entrySet())
                if (out.put(e.getKey(), e.getValue()) != null)
                    throw new IOException("duplicate " + e.getKey());
            slots.append(bot.name())
                    .append('\t')
                    .append(spec.base.username)
                    .append('\t')
                    .append(bot.uuid)
                    .append('\t')
                    .append(bot.slug);
            for (String path :
                    new String[] {
                        spec.profilePath(EN),
                        spec.profilePath(RU),
                        spec.packPath(EN),
                        spec.packPath(RU)
                    }) {
                byte[] body = files.get(path);
                if (body == null) throw new IOException("missing " + path);
                slots.append('\t').append(sha(body));
            }
            slots.append('\n');
        }
        return new Build(out, slots.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static BotSpec botSpec(Bot bot) {
        BotSpec spec =
                BotSpec.create(
                        bot.slug,
                        bot.text(EN).name,
                        bot.text(EN).description,
                        bot.rating);
        spec.uuid = bot.uuid;
        spec.sortOrder = 10100 + bot.order;
        spec.base.personality = bot.style;
        if (bot.skillOverride > 0) spec.base.skillLevel = bot.skillOverride;
        spec.base.adapt = bot.adapt;
        spec.base.book = bot.book;
        if (OpeningBooks.isCustom(bot.book)) spec.base.bookFallback = BotProfile.DEFAULT_BOOK;
        spec.base.fenAsWhite = bot.fenAsWhite;
        spec.base.fenAsBlack = bot.fenAsBlack;
        spec.base.ratingText = bot.ratingText;
        spec.base.countryCode = bot.countryCode;
        for (Map.Entry<String, Text> entry : bot.texts.entrySet())
            spec.put(
                    entry.getKey(),
                    entry.getValue().name.isEmpty() ? bot.name() : entry.getValue().name,
                    entry.getValue().description,
                    bot.packs.get(entry.getKey()));
        return spec;
    }

    private static String sha(byte[] data) throws IOException {
        byte[] digest;
        try {
            digest = MessageDigest.getInstance("SHA-256").digest(data);
        } catch (NoSuchAlgorithmException e) {
            throw new IOException("sha", e);
        }
        StringBuilder out = new StringBuilder(64);
        for (byte b : digest) {
            int value = b & 255;
            out.append(Character.forDigit(value >>> 4, 16));
            out.append(Character.forDigit(value & 15, 16));
        }
        return out.toString();
    }

    static Dialogue defaults(String greeting, boolean ru) {
        Dialogue d = new Dialogue();
        /*
         * Stock packs always address a concrete variant ("...-1"), and the
         * greeting lives on "starts". A trigger's plyLimit is a maximum ply,
         * so it must be omitted here.
         */
        d.setLine("computer", "starts", 1, greeting);
        d.setTrigger("starts", null, 0);
        d.setLine("player", "starts", 1, ru ? "Удачи!" : "Good luck!");
        d.setLine("computer", "idle_banter", 1, ru ? "Не спеши." : "Take your time.");
        d.setLine("computer", "captures", 1, ru ? "Съел." : "Took it.");
        d.setLine("computer", "castles", 1, ru ? "Рокировочка." : "Castling.");
        d.setLine("computer", "gives_check", 1, ru ? "Шах!" : "Check!");
        d.setLine("computer", "win_by_checkmate", 1, ru ? "Мат." : "Mate.");
        d.setLine("computer", "draws", 1, ru ? "Ничья." : "A draw.");
        d.setLine("computer", "opponent_resignation", 1, ru ? "Сдался? Ладно." : "Resigned? Fine.");
        return d;
    }

    private static JSONObject encodeDialogue(Dialogue dialogue) throws Exception {
        JSONObject out = new JSONObject();
        JSONObject lines = new JSONObject();
        for (Map.Entry<String, String> entry : dialogue.lines().entrySet())
            lines.put(entry.getKey(), entry.getValue());
        out.put("lines", lines);
        JSONObject triggers = new JSONObject();
        for (Map.Entry<String, Dialogue.Trigger> entry : dialogue.triggers().entrySet()) {
            JSONObject row = new JSONObject();
            if (entry.getValue().plyLimit != null)
                row.put("plyLimit", entry.getValue().plyLimit);
            if (entry.getValue().tier != null) row.put("tier", entry.getValue().tier);
            triggers.put(entry.getKey(), row);
        }
        out.put("triggers", triggers);
        JSONObject actions = new JSONObject();
        for (Map.Entry<String, List<Dialogue.Action>> entry : dialogue.actions().entrySet()) {
            JSONArray list = new JSONArray();
            for (Dialogue.Action action : entry.getValue()) {
                JSONObject row = new JSONObject();
                row.put("name", action.name);
                if (action.argument != null) row.put("argument", action.argument);
                list.put(row);
            }
            actions.put(entry.getKey(), list);
        }
        out.put("actions", actions);
        return out;
    }

    private static Dialogue parseDialogue(JSONObject o) throws Exception {
        Dialogue out = new Dialogue();
        JSONObject lines = o.optJSONObject("lines");
        if (lines != null)
            for (Iterator<String> it = lines.keys(); it.hasNext(); ) {
                String key = it.next();
                out.put(key, lines.getString(key));
            }
        JSONObject triggers = o.optJSONObject("triggers");
        if (triggers != null)
            for (Iterator<String> it = triggers.keys(); it.hasNext(); ) {
                String event = it.next();
                JSONObject row = triggers.getJSONObject(event);
                Integer ply = row.has("plyLimit") ? row.getInt("plyLimit") : null;
                Integer tier = row.has("tier") ? row.getInt("tier") : null;
                out.setTrigger(event, ply, tier);
            }
        JSONObject actions = o.optJSONObject("actions");
        if (actions != null)
            for (Iterator<String> it = actions.keys(); it.hasNext(); ) {
                String key = it.next();
                JSONArray list = actions.getJSONArray(key);
                for (int i = 0; i < list.length(); i++) {
                    JSONObject row = list.getJSONObject(i);
                    out.setAction(
                            key,
                            row.getString("name"),
                            row.has("argument") && !row.isNull("argument")
                                    ? row.getString("argument")
                                    : null);
                }
            }
        return out;
    }

    static Bitmap decodeAvatar(Context c, Uri uri) {
        try (InputStream in = c.getContentResolver().openInputStream(uri)) {
            if (in == null) return null;
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            for (int n; (n = in.read(buffer)) != -1; ) {
                if (n == 0 || bytes.size() > 16 * 1024 * 1024 - n) throw new IOException("size");
                bytes.write(buffer, 0, n);
            }
            byte[] data = bytes.toByteArray();
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(data, 0, data.length, bounds);
            int sample = 1;
            while (bounds.outWidth / (sample * 2) >= SIZE
                    && bounds.outHeight / (sample * 2) >= SIZE) sample *= 2;
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = sample;
            return BitmapFactory.decodeByteArray(data, 0, data.length, options);
        } catch (Exception | OutOfMemoryError ex) {
            return null;
        }
    }

    static String slugify(String name, String uuid) {
        String base =
                name.toLowerCase(Locale.ROOT)
                        .replaceAll("[^a-z0-9]+", "-")
                        .replaceAll("^-+|-+$", "");
        if (base.isEmpty()) base = "bot";
        if (base.length() > 24) base = base.substring(0, 24).replaceAll("-+$", "");
        return "custom-" + base + "-" + uuid.substring(0, 4);
    }

    static Bitmap square(Bitmap source) {
        int side = Math.min(source.getWidth(), source.getHeight());
        Bitmap out = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        int left = (source.getWidth() - side) / 2, top = (source.getHeight() - side) / 2;
        canvas.drawBitmap(
                source,
                new Rect(left, top, left + side, top + side),
                new Rect(0, 0, SIZE, SIZE),
                paint);
        return out;
    }

    static Bitmap placeholder(String name) {
        Bitmap out = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(0xff6750a4);
        canvas.drawCircle(SIZE / 2f, SIZE / 2f, SIZE / 2f, paint);
        paint.setColor(Color.WHITE);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.create("sans-serif-medium", 0));
        paint.setTextSize(SIZE * .58f);
        String trimmed = name == null ? "" : name.trim();
        String letter =
                trimmed.isEmpty()
                        ? "?"
                        : new String(Character.toChars(trimmed.codePointAt(0)))
                                .toUpperCase(Locale.ROOT);
        Paint.FontMetrics metrics = paint.getFontMetrics();
        canvas.drawText(letter, SIZE / 2f, SIZE / 2f - (metrics.ascent + metrics.descent) / 2, paint);
        return out;
    }

    static byte[] png(Bitmap bitmap) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) throw new IOException("png");
        return out.toByteArray();
    }

    private static byte[] read(File file, int max) throws IOException {
        try (FileInputStream in = new FileInputStream(file)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            for (int n; (n = in.read(buffer)) != -1; ) {
                if (n == 0 || out.size() > max - n) throw new IOException("size");
                out.write(buffer, 0, n);
            }
            return out.toByteArray();
        }
    }
}
