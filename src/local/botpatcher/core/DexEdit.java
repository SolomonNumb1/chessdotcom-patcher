package local.botpatcher.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.Adler32;

/**
 * In-place replacement of equal-length strings inside a DEX file.
 *
 * <p>DEX stores every string as a length-prefixed byte run. Replacing a string
 * with another one of the <em>same byte length</em> keeps every offset valid,
 * so no re-assembly is needed: only the header checksum and signature have to
 * be recomputed. This is how the overlay slot table is pointed at a custom
 * bot without touching any code.
 */
public final class DexEdit {
    private static final int HEADER = 112;

    private DexEdit() {}

    public static byte[] replaceStrings(byte[] dex, Map<String, String> replacements)
            throws IOException {
        if (dex == null || dex.length < HEADER) throw new IOException("dex: size");
        if (dex[0] != 'd' || dex[1] != 'e' || dex[2] != 'x' || dex[3] != '\n')
            throw new IOException("dex: magic");
        if (readInt(dex, 32) != dex.length) throw new IOException("dex: length");
        if (replacements == null || replacements.isEmpty())
            throw new IOException("dex: nothing to replace");

        byte[] out = dex.clone();
        List<int[]> spans = new ArrayList<>();
        List<byte[]> values = new ArrayList<>();
        for (Map.Entry<String, String> entry : replacements.entrySet()) {
            String oldText = entry.getKey(), newText = entry.getValue();
            if (oldText == null || newText == null || oldText.isEmpty())
                throw new IOException("dex: string");
            byte[] from = oldText.getBytes(StandardCharsets.UTF_8);
            byte[] to = newText.getBytes(StandardCharsets.UTF_8);
            if (from.length != to.length) throw new IOException("dex: string length");
            int at = find(dex, from);
            if (at < 0 || find(dex, from, at + 1) >= 0) throw new IOException("dex: string count");
            int end = at + from.length;
            for (int[] span : spans)
                if (at < span[0] + span[1] && span[0] < end) throw new IOException("dex: overlap");
            for (byte[] existing : values)
                if (java.util.Arrays.equals(existing, to))
                    throw new IOException("dex: duplicate target");
            spans.add(new int[] {at, from.length});
            values.add(to);
        }
        for (int i = 0; i < spans.size(); i++)
            System.arraycopy(values.get(i), 0, out, spans.get(i)[0], values.get(i).length);
        fixHeader(out);
        return out;
    }

    /** Recomputes the SHA-1 signature and then the Adler-32 checksum of a DEX. */
    public static void fixHeader(byte[] dex) throws IOException {
        if (dex == null || dex.length < HEADER) throw new IOException("dex: size");
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-1");
            sha.update(dex, 32, dex.length - 32);
            System.arraycopy(sha.digest(), 0, dex, 12, 20);
        } catch (NoSuchAlgorithmException e) {
            throw new IOException("dex: sha-1", e);
        }
        Adler32 adler = new Adler32();
        adler.update(dex, 12, dex.length - 12);
        writeInt(dex, 8, (int) adler.getValue());
    }

    private static int find(byte[] data, byte[] needle) {
        return find(data, needle, 0);
    }

    private static int find(byte[] data, byte[] needle, int from) {
        outer:
        for (int i = Math.max(0, from); i <= data.length - needle.length; i++) {
            for (int j = 0; j < needle.length; j++)
                if (data[i + j] != needle[j]) continue outer;
            return i;
        }
        return -1;
    }

    static int readInt(byte[] data, int at) {
        return (data[at] & 0xFF)
                | (data[at + 1] & 0xFF) << 8
                | (data[at + 2] & 0xFF) << 16
                | (data[at + 3] & 0xFF) << 24;
    }

    private static void writeInt(byte[] data, int at, int value) {
        data[at] = (byte) value;
        data[at + 1] = (byte) (value >>> 8);
        data[at + 2] = (byte) (value >>> 16);
        data[at + 3] = (byte) (value >>> 24);
    }
}
