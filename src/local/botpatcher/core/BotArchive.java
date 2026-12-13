package local.botpatcher.core;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/** Versioned, data-only archive. Member names are fixed and are never extracted to paths. */
public final class BotArchive {
    public static final String SPEC = "bot.json", AVATAR = "avatar.png",
            BOOK = "opening.bin", BOOK_NAME = "opening-name.txt", SOURCE = "opening-source.pgn";
    private static final String MARKER = "format.txt";
    private static final byte[] VERSION = "CHESSBOT 1\n".getBytes(StandardCharsets.US_ASCII);
    private BotArchive() {}

    private static int limit(String name) throws IOException {
        switch (name) {
            case MARKER: return 64;
            case SPEC:
            case AVATAR: return 2 * 1024 * 1024;
            case BOOK: return OpeningBook.MAX_BYTES;
            case BOOK_NAME: return 256;
            case SOURCE: return 4 * OpeningBook.MAX_PGN + 64;
            default: throw new IOException("unexpected member in bot archive");
        }
    }

    private static void validate(Map<String, byte[]> files) throws IOException {
        for (Map.Entry<String, byte[]> file : files.entrySet()) {
            int max = limit(file.getKey());
            if (file.getValue() == null || file.getValue().length == 0 || file.getValue().length > max)
                throw new IOException("invalid bot archive member");
        }
        if (!files.containsKey(SPEC) || !files.containsKey(AVATAR))
            throw new IOException("archive has no bot or avatar");
        if (files.containsKey(BOOK) != files.containsKey(BOOK_NAME)
                || (files.containsKey(SOURCE) && !files.containsKey(BOOK)))
            throw new IOException("incomplete opening book in archive");
        if (files.containsKey(BOOK)) OpeningBook.records(files.get(BOOK));
    }

    public static void write(OutputStream destination, Map<String, byte[]> files) throws IOException {
        if (destination == null || files.containsKey(MARKER)) throw new IOException("invalid archive destination");
        validate(files);
        try (ZipOutputStream zip = new ZipOutputStream(destination)) {
            writeEntry(zip, MARKER, VERSION);
            for (Map.Entry<String, byte[]> file : files.entrySet())
                writeEntry(zip, file.getKey(), file.getValue());
        }
    }

    private static void writeEntry(ZipOutputStream zip, String name, byte[] bytes) throws IOException {
        ZipEntry entry = new ZipEntry(name);
        entry.setTime(0L);
        zip.putNextEntry(entry);
        zip.write(bytes);
        zip.closeEntry();
    }

    public static Map<String, byte[]> read(InputStream source) throws IOException {
        if (source == null) throw new IOException("could not open bot file");
        Map<String, byte[]> files = new LinkedHashMap<>();
        try (ZipInputStream zip = new ZipInputStream(source)) {
            byte[] buffer = new byte[8192];
            for (ZipEntry entry; (entry = zip.getNextEntry()) != null; ) {
                String name = entry.getName();
                int max = limit(name);
                if (entry.isDirectory() || files.containsKey(name) || entry.getSize() > max)
                    throw new IOException("invalid bot archive member");
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                for (int n; (n = zip.read(buffer)) != -1; ) {
                    if (n > max - out.size()) throw new IOException("bot archive member too large");
                    out.write(buffer, 0, n);
                }
                files.put(name, out.toByteArray());
                zip.closeEntry();
            }
        }
        if (!Arrays.equals(VERSION, files.remove(MARKER))) throw new IOException("unknown bot archive version");
        validate(files);
        return files;
    }
}
