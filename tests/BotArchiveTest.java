package local.botpatcher.core;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class BotArchiveTest {
    public static void main(String[] args) throws Exception {
        Map<String, byte[]> copy = new LinkedHashMap<>();
        copy.put(BotArchive.SPEC, bytes("{\"locales\":{\"en\":{},\"ru\":{},\"es\":{}},\"dialogue\":{}}"));
        copy.put(BotArchive.AVATAR, new byte[] {1, 2, 3});
        copy.put(BotArchive.BOOK, OpeningBook.fromPgn("1. e4 e5 *", 0, 24, true));
        copy.put(BotArchive.BOOK_NAME, bytes("My book"));
        copy.put(BotArchive.SOURCE, bytes("0 24 true\n1. e4 e5 *"));
        ByteArrayOutputStream archive = new ByteArrayOutputStream();
        BotArchive.write(archive, copy);
        Map<String, byte[]> read = BotArchive.read(new ByteArrayInputStream(archive.toByteArray()));
        if (!copy.keySet().equals(read.keySet())) throw new AssertionError("round trip members");
        for (String key : copy.keySet())
            if (!Arrays.equals(copy.get(key), read.get(key))) throw new AssertionError("lost " + key);

        rejected(zip("format.txt", bytes("CHESSBOT 1\n"), "../avatar.png", new byte[] {1}));
        rejected(zip("format.txt", bytes("CHESSBOT 9\n"), "bot.json", bytes("{}"), "avatar.png", new byte[] {1}));
        rejected(zip("format.txt", bytes("CHESSBOT 1\n"), "bot.json", new byte[2 * 1024 * 1024 + 1],
                "avatar.png", new byte[] {1}));
        rejected(zip("format.txt", bytes("CHESSBOT 1\n"), "bot.json", bytes("{}"),
                "avatar.png", new byte[] {1}, "opening-source.pgn", bytes("0 24 true\n1. e4 *")));
        System.out.println("BotArchiveTest OK");
    }
    private static byte[] bytes(String s) { return s.getBytes(StandardCharsets.UTF_8); }
    private static byte[] zip(Object... pairs) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            for (int i = 0; i < pairs.length; i += 2) {
                zip.putNextEntry(new ZipEntry((String) pairs[i]));
                zip.write((byte[]) pairs[i + 1]);
                zip.closeEntry();
            }
        }
        return out.toByteArray();
    }
    private static void rejected(byte[] file) throws IOException {
        try {
            BotArchive.read(new ByteArrayInputStream(file));
            throw new AssertionError("invalid archive accepted");
        } catch (IOException expected) {}
    }
}
