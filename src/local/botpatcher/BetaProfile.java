package local.botpatcher;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

final class BetaProfile {
    static final long VERSION = 280179;
    static final String ASSET = "profile-280179.zip";
    private static final String[] STOCK = {
        "7748bea89f6fa9facfd7eef144d5d3636305ecebaa6da7eee0d4ca76cf153224",
        "577bb2f95592d32edd210dcb5646ca2c6cd3c81beeff690b57bc9b31ba41d1d8",
        "1ffded589a4881c6dab75be68658f5e0274596d83b80013b05a7fe91deb30a96"
    };
    private static final long FILE_LIMIT = 250_000_000L;
    private static final int DEX_LIMIT = 32_000_000;
    private static final long PAYLOAD_LIMIT = 80_000_000L;
    private static final Pattern DEX_NAME = Pattern.compile("classes(?:[2-9]|1[0-8])?[.]dex");
    private static final Pattern SHA = Pattern.compile("[a-f0-9]{64}");

    private BetaProfile() {}

    static boolean matches(long version, File[] files) throws Exception {
        if (version != VERSION || files.length != STOCK.length) return false;
        for (int i = 0; i < STOCK.length; i++) {
            File f = files[i];
            if (!f.isFile() || f.length() <= 0 || f.length() > FILE_LIMIT
                    || !STOCK[i].equals(ApkRepacker.digest(f))) return false;
        }
        return true;
    }

    private static byte[] read(InputStream is, int limit) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        byte[] chunk = new byte[32768];
        for (int n; (n = is.read(chunk)) != -1; ) {
            if (n <= 0 || n > limit - bytes.size()) throw invalid();
            bytes.write(chunk, 0, n);
        }
        return bytes.toByteArray();
    }

    private static IOException invalid() {
        return new IOException("invalid exact beta profile");
    }

    static Map<String, byte[]> replacements(InputStream stream) throws Exception {
        return replacements(stream, null, null);
    }

    interface Slot9 {
        byte[] rebuild(File stock, int expectedSize, String expectedSha) throws Exception;
    }

    static Map<String, byte[]> replacements(InputStream stream, File verifiedBase) throws Exception {
        return replacements(stream, verifiedBase, null);
    }

    /** The caller must first verify the vendor and the exact or equivalent stock profile. */
    static Map<String, byte[]> replacements(InputStream stream, File verifiedBase, Slot9 slot9)
            throws Exception {
        try (ZipInputStream zip = new ZipInputStream(stream)) {
            ZipEntry first = zip.getNextEntry();
            if (first == null || first.isDirectory() || !first.getName().equals("profile.tsv"))
                throw invalid();
            String[] lines = new String(read(zip, 5000), StandardCharsets.US_ASCII).split("\n", -1);
            String target = "\t" + VERSION + "\t" + STOCK[0];
            boolean rebuild9 = lines[0].equals("BETADEX4" + target);
            boolean rebuild4 = rebuild9 || lines[0].equals("BETADEX3" + target);
            boolean rebuild = rebuild4 || lines[0].equals("BETADEX2" + target);
            if (lines.length < 4 || lines.length > 20 || !lines[lines.length - 1].isEmpty())
                throw invalid();
            if (rebuild) {
                // Compact profiles omit the first one or two payloads, never their manifest rows.
                if (verifiedBase == null || (rebuild9 && slot9 == null) || lines.length != 5
                        || !lines[1].equals(BetaDexRecipe.NAME + "\t" + BetaDexRecipe.SIZE
                                + "\t" + BetaDexRecipe.SHA)
                        || !lines[2].startsWith("classes4.dex\t")
                        || !lines[3].startsWith("classes9.dex\t")) throw invalid();
                if (rebuild4 && !lines[2].equals(BetaSlot4Recipe.NAME + "\t"
                        + BetaSlot4Recipe.SIZE + "\t" + BetaSlot4Recipe.SHA)) throw invalid();
            } else if (!lines[0].equals("BETADEX1" + target)) throw invalid();
            zip.closeEntry();
            if (rebuild9 && zip.getNextEntry() != null) throw invalid();
            Map<String, byte[]> loaded = new LinkedHashMap<>();
            long total = 0;
            for (int i = 1; i < lines.length - 1; i++) {
                String[] row = lines[i].split("\t", -1);
                if (row.length != 3 || !DEX_NAME.matcher(row[0]).matches()
                        || !row[1].matches("[1-9][0-9]{0,7}") || !SHA.matcher(row[2]).matches()
                        || loaded.containsKey(row[0])) throw invalid();
                int size = Integer.parseInt(row[1]);
                if (size < 112 || size > DEX_LIMIT || size > PAYLOAD_LIMIT - total) throw invalid();
                total += size;
                byte[] file;
                if (rebuild && i == 1) {
                    // Reconstruct before loading the remaining DEX to bound peak heap use.
                    file = BetaDexRecipe.rebuild(verifiedBase);
                } else if (rebuild4 && i == 2) {
                    file = BetaSlot4Recipe.rebuild(verifiedBase);
                } else if (rebuild9 && i == 3) {
                    if (size > 3_000_000) throw invalid();
                    file = slot9.rebuild(verifiedBase, size, row[2]);
                } else {
                    ZipEntry member = zip.getNextEntry();
                    if (member == null || member.isDirectory() || !member.getName().equals(row[0]))
                        throw invalid();
                    file = read(zip, size);
                    zip.closeEntry();
                }
                if (file.length != size || file[0] != 'd' || file[1] != 'e' || file[2] != 'x'
                        || file[3] != '\n' || file[7] != 0
                        || !row[2].equals(ApkRepacker.digest(file))) throw invalid();
                loaded.put(row[0], file);
            }
            if (zip.getNextEntry() != null || !loaded.containsKey("classes4.dex")
                    || !loaded.containsKey("classes9.dex")) throw invalid();
            return loaded;
        }
    }
}
