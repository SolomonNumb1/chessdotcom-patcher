package local.botpatcher.core;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Materializes a {@link BotSpec} as game assets.
 *
 * <p>This is the whole {@code bot.add} operation: no DEX change, no code
 * patch, only files the game already knows how to read.
 */
public final class AddBot {
    private static final int MAX_AVATAR = 2 * 1024 * 1024;

    private final BotSpec spec;
    private final EventCatalog catalog;
    private final byte[] avatar;

    public AddBot(BotSpec spec, EventCatalog catalog, byte[] avatar) {
        this.spec = spec;
        this.catalog = catalog;
        this.avatar = avatar;
    }

    public Map<String, byte[]> apply() throws IOException {
        spec.validate(catalog);
        if (!isPng(avatar)) throw new IOException("avatar: not a png");
        if (avatar.length > MAX_AVATAR) throw new IOException("avatar: size");

        Map<String, byte[]> files = new LinkedHashMap<>();
        for (Map.Entry<String, byte[]> entry : spec.profiles().entrySet())
            files.put(spec.profilePath(entry.getKey()), entry.getValue());
        for (Map.Entry<String, byte[]> entry : spec.dialoguePacks().entrySet())
            files.put(spec.packPath(entry.getKey()), entry.getValue());
        files.put(spec.avatarPath(), avatar);
        return files;
    }

    /**
     * The current player has English/Russian game slots. A user-selected
     * dialogue language can fill both, without changing the saved locales.
     */
    public Map<String, byte[]> applyForGame(String locale) throws IOException {
        Map<String, byte[]> files = apply();
        if (locale == null || locale.isEmpty()) return files;
        byte[] profile = files.get(spec.profilePath(locale));
        byte[] pack = files.get(spec.packPath(locale));
        if (profile == null || pack == null) throw new IOException("missing locale " + locale);
        for (String slot : new String[] {"en", "ru"}) {
            files.put(spec.profilePath(slot), profile);
            files.put(spec.packPath(slot), pack);
        }
        return files;
    }

    public static boolean isPng(byte[] data) {
        if (data == null || data.length < 33) return false;
        byte[] signature = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
        for (int i = 0; i < signature.length; i++) if (data[i] != signature[i]) return false;
        int length = (data[8] & 0xFF) << 24 | (data[9] & 0xFF) << 16 | (data[10] & 0xFF) << 8 | (data[11] & 0xFF);
        return length == 13 && data[12] == 'I' && data[13] == 'H' && data[14] == 'D' && data[15] == 'R';
    }
}
