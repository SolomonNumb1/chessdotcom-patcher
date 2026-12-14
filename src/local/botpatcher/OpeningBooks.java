package local.botpatcher;

import android.content.Context;
import android.util.AtomicFile;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import local.botpatcher.core.OpeningBook;
import local.botpatcher.preview.R;

/** A private, shared book library for local opponents. No network or app permissions. */
final class OpeningBooks {
    static final class Entry {
        final String id, name;
        final boolean created;
        Entry(String id, String name) { this(id, name, false); }
        private Entry(String id, String name, boolean created) {
            this.id = id; this.name = name; this.created = created;
        }
    }

    static final class Source {
        final String pgn;
        final int side, plies;
        final boolean uniform;
        Source(String pgn, int side, int plies, boolean uniform) {
            this.pgn = pgn; this.side = side; this.plies = plies; this.uniform = uniform;
        }
    }

    private OpeningBooks() {}

    static boolean isCustom(String id) { return id != null && id.matches("localbook-[0-9a-f]{32}"); }

    private static File root(Context c) { return new File(c.getFilesDir(), "local-opening-books"); }

    static boolean present(Context c, String id) {
        return presentIn(c.getFilesDir(), id);
    }

    static boolean presentIn(File filesDir, String id) {
        return isCustom(id) && new File(new File(filesDir, "local-opening-books"), id + ".bin").isFile();
    }

    static List<Entry> unused(Context c) throws IOException {
        synchronized (CustomBots.class) {
            java.util.Set<String> used = CustomBots.usedBooks(c);
            List<Entry> free = list(c);
            free.removeIf(entry -> used.contains(entry.id));
            return free;
        }
    }

    /** Recheck after confirmation. Same lock order as bot import: bots, then books. */
    static void deleteUnused(Context c, String id) throws IOException {
        synchronized (CustomBots.class) {
            synchronized (OpeningBooks.class) {
                if (!present(c, id) || CustomBots.usedBooks(c).contains(id))
                    throw new IOException("opening book unavailable or in use");
                File dir = root(c);
                File binary = new File(dir, id + ".bin");
                if (!binary.delete()) throw new IOException("could not delete book");
                for (String ext : new String[]{".bin", ".name", ".pgn-source"}) {
                    File file = new File(dir, id + ext);
                    new AtomicFile(file).delete();
                    if (file.exists()) throw new IOException("could not clear book metadata");
                }
            }
        }
    }

    static List<Entry> list(Context c) {
        List<Entry> entries = new ArrayList<>();
        File[] files = root(c).listFiles();
        if (files == null) return entries;
        for (File file : files) {
            String name = file.getName();
            if (!name.endsWith(".bin")) continue;
            String id = name.substring(0, name.length() - 4);
            if (!isCustom(id) || !file.isFile()) continue;
            entries.add(new Entry(id, name(c, id)));
        }
        entries.sort(Comparator.comparing(e -> e.name, String.CASE_INSENSITIVE_ORDER));
        return entries;
    }

    static String name(Context c, String id) {
        if (!isCustom(id)) return "";
        File file = new File(root(c), id + ".name");
        try (InputStream in = new FileInputStream(file)) {
            String title = new String(read(in, 256), StandardCharsets.UTF_8).trim();
            if (!title.isEmpty()) return title;
        } catch (IOException ignored) {}
        return id.substring(0, 18);
    }

    static Source source(Context c, String id) {
        if (!isCustom(id)) return null;
        File file = new File(root(c), id + ".pgn-source");
        try (InputStream in = new FileInputStream(file)) {
            return parseSource(read(in, 4 * OpeningBook.MAX_PGN + 64));
        } catch (IOException ignored) {
            return null;
        }
    }

    static Source parseSource(byte[] bytes) throws IOException {
        String content = StandardCharsets.UTF_8.newDecoder()
                .decode(java.nio.ByteBuffer.wrap(bytes)).toString();
        int separator = content.indexOf('\n');
        if (separator <= 0) throw new IOException("invalid opening source");
        String[] options = content.substring(0, separator).split(" ");
        if (options.length != 3 || (!"true".equals(options[2]) && !"false".equals(options[2])))
            throw new IOException("invalid opening options");
        try {
            int side = Integer.parseInt(options[0]), plies = Integer.parseInt(options[1]);
            if (side < 0 || side > 2 || plies < 1 || plies > 200)
                throw new IOException("invalid opening options");
            return new Source(content.substring(separator + 1), side, plies, Boolean.parseBoolean(options[2]));
        } catch (NumberFormatException ex) {
            throw new IOException("invalid opening options", ex);
        }
    }

    static synchronized Entry save(Context c, String title, byte[] bytes, Source source) throws IOException {
        title = title.trim();
        if (title.isEmpty() || title.length() > 60 || title.chars().anyMatch(Character::isISOControl))
            throw new IOException("invalid book name");
        OpeningBook.records(bytes);
        String id = "localbook-" + hash(bytes, source, title);
        File dir = root(c);
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("opening book directory");
        File sourceFile = new File(dir, id + ".pgn-source");
        if (present(c, id)) {
            if (source != null && !sourceFile.isFile()) writeSource(sourceFile, source);
            return new Entry(id, name(c, id));
        }
        if (list(c).size() >= 32) throw new IOException(c.getString(R.string.book_library_full));
        write(new File(dir, id + ".name"), title.getBytes(StandardCharsets.UTF_8));
        if (source != null) writeSource(sourceFile, source);
        write(new File(dir, id + ".bin"), bytes);
        return new Entry(id, title, true);
    }

    private static void writeSource(File file, Source source) throws IOException {
        write(file, sourceBytes(source));
    }

    static byte[] sourceBytes(Source source) {
        String text = source.side + " " + source.plies + " " + source.uniform + "\n" + source.pgn;
        return text.getBytes(StandardCharsets.UTF_8);
    }

    static byte[] readBook(Context c, String id) throws IOException {
        if (!isCustom(id)) throw new IOException("invalid book ID");
        try (InputStream in = new FileInputStream(new File(root(c), id + ".bin"))) {
            byte[] data = read(in, OpeningBook.MAX_BYTES);
            if (!id.equals("localbook-" + hash(data, null, null))) {
                Source authoring = source(c, id);
                if (authoring == null || !id.equals("localbook-" + hash(data, authoring, name(c, id))))
                    throw new IOException("opening book checksum");
            }
            OpeningBook.records(data);
            return data;
        }
    }

    static byte[] read(InputStream source, int max) throws IOException {
        if (source == null) throw new IOException("could not open document");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        byte[] chunk = new byte[8192];
        for (int n; (n = source.read(chunk)) != -1; ) {
            if (n > max - bytes.size()) throw new IOException("file is too large");
            bytes.write(chunk, 0, n);
        }
        return bytes.toByteArray();
    }

    private static String hash(byte[] bytes, Source source, String title) throws IOException {
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            sha.update(bytes);
            if (source != null) {
                sha.update((byte) 0);
                sha.update((source.side + " " + source.plies + " " + source.uniform + "\n")
                        .getBytes(StandardCharsets.UTF_8));
                sha.update(title.getBytes(StandardCharsets.UTF_8));
                sha.update((byte) 0);
                sha.update(source.pgn.getBytes(StandardCharsets.UTF_8));
            }
            byte[] digest = sha.digest();
            StringBuilder id = new StringBuilder(32);
            for (int i = 0; i < 16; i++) {
                id.append(Character.forDigit((digest[i] >> 4) & 15, 16));
                id.append(Character.forDigit(digest[i] & 15, 16));
            }
            return id.toString();
        } catch (NoSuchAlgorithmException ex) { throw new IOException(ex); }
    }

    private static void write(File file, byte[] data) throws IOException {
        AtomicFile atomic = new AtomicFile(file);
        FileOutputStream out = atomic.startWrite();
        try {
            out.write(data);
            atomic.finishWrite(out);
        } catch (IOException ex) {
            atomic.failWrite(out);
            throw ex;
        }
    }
}
