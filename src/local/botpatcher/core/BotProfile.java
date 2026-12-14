package local.botpatcher.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * Data-only description of a bot, encoded as the game's {@code BotPersonality}
 * protobuf ({@code res/.../<locale>.pb}).
 *
 * <p>Field numbers follow the Wire schema extracted from the app; only the
 * fields the local bot booleans actually use are written. Everything else is
 * optional and omitted, which is what the stock retired profiles do too.
 */
public final class BotProfile {
    public static final String CLASSIFICATION = "local-recreation";
    public static final int PERSONALITY_DEFAULT = 1;
    public static final int PERSONALITY_BEGINNER = 2;
    public static final int PERSONALITY_AGGRESSIVE = 3;
    public static final int PERSONALITY_POSITIONAL = 4;
    public static final int PERSONALITY_DEFENSIVE = 5;
    public static final int PERSONALITY_ENDGAME = 6;
    public static final int PERSONALITY_HUMAN = 7;
    public static final int PERSONALITY_ACTIVE = 10;
    public static final int PERSONALITY_NEW_TO_CHESS = 11;
    public static final int PERSONALITY_UNLEASHED = 12;
    public static final int MAX_LEVEL = 25;
    public static final String DEFAULT_BOOK = "balanced";
    private static final String[] BUNDLED_BOOKS = {
        DEFAULT_BOOK, "aggressive", "beginner", "classical", "f-pawner", "fischer", "gambit",
        "indian", "nakamura", "offbeat", "positional", "quick_queen", "rensch", "winger"
    };

    /** Book IDs verified against the assets of Android build 280171. */
    public static String[] bundledBooks() {
        return BUNDLED_BOOKS.clone();
    }

    /** Empty leaves the default start. Otherwise check the standard FEN structure. */
    public static String normalizeStartFen(String raw) {
        String fen = raw == null ? "" : raw.trim().replaceAll("\\s+", " ");
        if (fen.isEmpty()) return "";
        String[] parts = fen.split(" ");
        if (fen.length() > 128 || parts.length != 6 || !parts[1].matches("[wb]")
                || !parts[2].matches("-|(?=.+)K?Q?k?q?")
                || !parts[3].matches("-|[a-h][36]")
                || !parts[4].matches("[0-9]{1,6}") || !parts[5].matches("[1-9][0-9]{0,5}"))
            throw new IllegalArgumentException("FEN");
        if (!parts[3].equals("-")
                && parts[3].charAt(1) != (parts[1].equals("w") ? '6' : '3'))
            throw new IllegalArgumentException("FEN en passant");
        String[] ranks = parts[0].split("/", -1);
        if (ranks.length != 8) throw new IllegalArgumentException("FEN ranks");
        int white = -1, black = -1;
        char[] board = new char[64]; // a8 ... h1, in FEN order
        for (int rank = 0; rank < ranks.length; rank++) {
            int width = 0;
            boolean digit = false;
            for (int i = 0; i < ranks[rank].length(); i++) {
                char c = ranks[rank].charAt(i);
                if (c >= '1' && c <= '8') {
                    if (digit) throw new IllegalArgumentException("FEN empty squares");
                    width += c - '0';
                    digit = true;
                } else {
                    digit = false;
                    if ("prnbqkPRNBQK".indexOf(c) < 0
                            || ((rank == 0 || rank == 7) && (c == 'P' || c == 'p')))
                        throw new IllegalArgumentException("FEN piece");
                    if (width >= 8) throw new IllegalArgumentException("FEN rank width");
                    int square = rank * 8 + width;
                    board[square] = c;
                    if (c == 'K') {
                        if (white >= 0) throw new IllegalArgumentException("FEN kings");
                        white = square;
                    }
                    if (c == 'k') {
                        if (black >= 0) throw new IllegalArgumentException("FEN kings");
                        black = square;
                    }
                    width++;
                }
            }
            if (width != 8) throw new IllegalArgumentException("FEN rank width");
        }
        if (white < 0 || black < 0) throw new IllegalArgumentException("FEN kings");
        if (Math.abs(white / 8 - black / 8) <= 1 && Math.abs(white % 8 - black % 8) <= 1)
            throw new IllegalArgumentException("FEN adjacent kings");
        if (!parts[3].equals("-")) {
            // FEN records the target of a double pawn move even if no capture is possible.
            boolean whiteToMove = parts[1].equals("w");
            int target = (whiteToMove ? 16 : 40) + parts[3].charAt(0) - 'a';
            int step = whiteToMove ? 8 : -8;
            if (board[target] != 0 || board[target - step] != 0
                    || board[target + step] != (whiteToMove ? 'p' : 'P'))
                throw new IllegalArgumentException("FEN en passant pawn");
        }
        // Rights survive temporary obstructions and check; only require the home pieces.
        String rights = parts[2];
        if ((rights.contains("K") && (white != 60 || board[63] != 'R'))
                || (rights.contains("Q") && (white != 60 || board[56] != 'R'))
                || (rights.contains("k") && (black != 4 || board[7] != 'r'))
                || (rights.contains("q") && (black != 4 || board[0] != 'r')))
            throw new IllegalArgumentException("FEN castling rights");
        return fen;
    }

    /** Observed rating/level pairs from the stock local profiles. */
    private static final int[][] LEVELS = {
        {1, 1}, {200, 1}, {300, 1}, {450, 3}, {500, 3}, {650, 4}, {700, 4},
        {850, 5}, {950, 6}, {1000, 7}, {1200, 8}, {1250, 8}, {1300, 9},
        {1350, 9}, {1500, 11}, {1700, 13}, {1750, 13}, {1800, 14},
        {2000, 16}, {2250, 18}, {2600, 21}, {2900, 25}
    };

    private static final Pattern UUID =
            Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
    private static final Pattern SLUG = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]{0,79}");
    private static final Pattern PNG = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]{0,80}[.]png");
    private static final Pattern SIMPLE = Pattern.compile("[a-z0-9][a-z0-9._-]{0,63}");

    public String uuid;
    public int sortOrder;
    public Boolean enabled;
    public String username;
    public String classification = CLASSIFICATION;
    public String name;
    public int userId;
    public boolean premium;
    public int skillLevel = 1;
    public boolean adapt;
    public int personality = PERSONALITY_DEFAULT;
    public String book = "balanced";
    public String countryCode = "xx";
    public String gender;
    public int rating;
    public String ratingText = "";
    public String description = "";
    public boolean v2;
    public String themeUuid = "";
    public String minimumCeeVersion;
    public boolean crownEarned;
    public String avatar;
    public String imageUrlOverride = "";
    public boolean canPlay = true;
    public String fenAsBlack = "";
    public String fenAsWhite = "";
    public String avatarWithoutBackground;
    public boolean hasCustomModal;
    public boolean customModalRequiresAccountActivation;
    public String bookFallback;
    public String botMoveConfigurationKey;
    public List<String> supportedLanguages = new ArrayList<>();

    public BotProfile() {}

    public BotProfile(String uuid, String username, String name, int rating) {
        this.uuid = uuid;
        this.username = username;
        this.name = name;
        this.rating = rating;
        this.skillLevel = levelForRating(rating);
    }

    public BotProfile copy() {
        BotProfile copy = new BotProfile();
        copy.uuid = uuid;
        copy.sortOrder = sortOrder;
        copy.enabled = enabled;
        copy.username = username;
        copy.classification = classification;
        copy.name = name;
        copy.userId = userId;
        copy.premium = premium;
        copy.skillLevel = skillLevel;
        copy.adapt = adapt;
        copy.personality = personality;
        copy.book = book;
        copy.countryCode = countryCode;
        copy.gender = gender;
        copy.rating = rating;
        copy.ratingText = ratingText;
        copy.description = description;
        copy.v2 = v2;
        copy.themeUuid = themeUuid;
        copy.minimumCeeVersion = minimumCeeVersion;
        copy.crownEarned = crownEarned;
        copy.avatar = avatar;
        copy.imageUrlOverride = imageUrlOverride;
        copy.canPlay = canPlay;
        copy.fenAsBlack = fenAsBlack;
        copy.fenAsWhite = fenAsWhite;
        copy.avatarWithoutBackground = avatarWithoutBackground;
        copy.hasCustomModal = hasCustomModal;
        copy.customModalRequiresAccountActivation = customModalRequiresAccountActivation;
        copy.bookFallback = bookFallback;
        copy.botMoveConfigurationKey = botMoveConfigurationKey;
        copy.supportedLanguages = new ArrayList<>(supportedLanguages);
        return copy;
    }

    /** Converts a PNG file name into the asset URL the game expects. */
    public static String avatarUrl(String file) {
        String name = fileName(file);
        return "file:///android_asset/bots_avatars/" + name;
    }

    public static int levelForRating(int rating) {
        if (rating <= LEVELS[0][0]) return LEVELS[0][1];
        for (int i = 1; i < LEVELS.length; i++) {
            if (rating <= LEVELS[i][0]) {
                int lowRating = LEVELS[i - 1][0];
                int lowLevel = LEVELS[i - 1][1];
                int highRating = LEVELS[i][0];
                int highLevel = LEVELS[i][1];
                long span = highRating - lowRating;
                long level = lowLevel + Math.round((rating - lowRating) * (double) (highLevel - lowLevel) / span);
                return Math.max(1, Math.min(MAX_LEVEL, (int) level));
            }
        }
        return MAX_LEVEL;
    }

    public byte[] encode() {
        validate();
        String image = avatarUrl(avatar);
        String plainAvatar =
                avatarWithoutBackground == null || avatarWithoutBackground.trim().isEmpty()
                        ? image
                        : avatarUrl(avatarWithoutBackground);
        ProtoWriter out = new ProtoWriter();
        out.string(1, uuid);
        out.integer(2, sortOrder);
        if (enabled != null) out.bool(3, enabled);
        out.string(4, username);
        out.string(5, classification);
        out.string(7, name);
        out.integer(8, userId);
        out.bool(10, premium);
        out.integer(11, skillLevel);
        out.bool(13, adapt);
        out.integer(15, personality);
        out.string(16, book);
        out.string(17, countryCode);
        out.string(18, gender);
        out.integer(19, rating);
        out.string(20, ratingText == null ? "" : ratingText);
        out.string(22, description == null ? "" : description);
        out.bool(26, v2);
        out.string(27, themeUuid == null ? "" : themeUuid);
        out.string(28, minimumCeeVersion);
        out.bool(29, crownEarned);
        out.string(30, image);
        out.string(31, imageUrlOverride == null ? "" : imageUrlOverride);
        for (String language : new TreeSet<>(supportedLanguages)) out.string(34, language);
        out.string(35, bookFallback);
        out.bool(36, canPlay);
        out.string(37, fenAsBlack == null ? "" : fenAsBlack);
        out.string(38, fenAsWhite == null ? "" : fenAsWhite);
        out.string(39, plainAvatar);
        out.bool(40, hasCustomModal);
        out.bool(41, customModalRequiresAccountActivation);
        out.string(43, botMoveConfigurationKey);
        return out.toByteArray();
    }

    public void validate() {
        if (uuid == null || !UUID.matcher(uuid).matches()) throw new IllegalArgumentException("uuid");
        if (sortOrder < 0) throw new IllegalArgumentException("sortOrder");
        if (username == null || !SLUG.matcher(username).matches()) throw new IllegalArgumentException("username");
        if (classification == null || !SIMPLE.matcher(classification).matches())
            throw new IllegalArgumentException("classification");
        text("name", name, 120, false);
        optionalText("description", description, 600, true);
        if (rating < 1 || rating > 4000) throw new IllegalArgumentException("rating");
        if (skillLevel < 1 || skillLevel > MAX_LEVEL) throw new IllegalArgumentException("skillLevel");
        if (personality < 0 || personality > PERSONALITY_UNLEASHED)
            throw new IllegalArgumentException("personality");
        if (book == null || !SIMPLE.matcher(book).matches()) throw new IllegalArgumentException("book");
        if (countryCode == null || !SIMPLE.matcher(countryCode).matches())
            throw new IllegalArgumentException("countryCode");
        optionalText("gender", gender, 32, false);
        optionalText("ratingText", ratingText, 40, false);
        optionalText("themeUuid", themeUuid, 64, false);
        optionalText("minimumCeeVersion", minimumCeeVersion, 32, false);
        optionalText("imageUrlOverride", imageUrlOverride, 512, false);
        optionalText("fenAsBlack", fenAsBlack, 128, false);
        optionalText("fenAsWhite", fenAsWhite, 128, false);
        optionalText("bookFallback", bookFallback, 64, false);
        optionalText("botMoveConfigurationKey", botMoveConfigurationKey, 128, false);
        if (avatar == null || !PNG.matcher(fileName(avatar)).matches()) throw new IllegalArgumentException("avatar");
        for (String language : supportedLanguages) {
            if (language == null
                    || language.length() < 2
                    || language.length() > 16
                    || !language.toLowerCase(Locale.ROOT).matches("[a-z]{2,3}(?:[-_][a-z0-9]{2,8})?"))
                throw new IllegalArgumentException("language");
        }
    }

    static String fileName(String path) {
        String value = path == null ? "" : path.trim();
        int slash = Math.max(value.lastIndexOf('/'), value.lastIndexOf('\\'));
        if (slash >= 0) value = value.substring(slash + 1);
        return value;
    }

    private static void text(String field, String value, int max, boolean multiline) {
        if (value == null || value.trim().isEmpty() || value.length() > max)
            throw new IllegalArgumentException(field);
        checkCharacters(field, value, multiline);
    }

    private static void optionalText(String field, String value, int max, boolean multiline) {
        if (value == null || value.isEmpty()) return;
        if (value.length() > max) throw new IllegalArgumentException(field);
        checkCharacters(field, value, multiline);
    }

    private static void checkCharacters(String field, String value, boolean multiline) {
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            boolean ok = multiline && (c == '\n' || c == '\r' || c == '\t');
            if (Character.isISOControl(c) && !ok) throw new IllegalArgumentException(field);
            if (c == 0x202a || c == 0x202b || c == 0x202c || c == 0x202d || c == 0x202e)
                throw new IllegalArgumentException(field);
            if (c >= 0x2066 && c <= 0x2069) throw new IllegalArgumentException(field);
        }
    }
}
