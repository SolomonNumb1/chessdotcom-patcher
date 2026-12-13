package local.botpatcher.core;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Chess.com dialogue pack codec.
 *
 * <p>A {@code .bzp} file is standard base64 of a UTF-8 JSON document XOR-ed
 * with a fixed 14 byte key. The game treats the payload as an opaque blob, so
 * the same codec covers every bot and every language.
 */
public final class Bzp {
    private static final byte[] KEY = "cH3$sWh1$p3rER".getBytes(StandardCharsets.US_ASCII);
    private static final int MAX = 16 * 1024 * 1024;

    private Bzp() {}

    public static byte[] encode(String json) {
        byte[] plain = json.getBytes(StandardCharsets.UTF_8);
        byte[] raw = new byte[plain.length];
        for (int i = 0; i < plain.length; i++) raw[i] = (byte) (plain[i] ^ KEY[i % KEY.length]);
        return Base64.getEncoder().encode(raw);
    }

    public static String decode(byte[] bzp) throws IOException {
        if (bzp == null || bzp.length == 0 || bzp.length > MAX)
            throw new IOException("bzp: size");
        byte[] raw;
        try {
            raw = Base64.getDecoder().decode(trim(bzp));
        } catch (IllegalArgumentException e) {
            throw new IOException("bzp: base64", e);
        }
        if (raw.length == 0 || raw.length > MAX) throw new IOException("bzp: size");
        byte[] plain = new byte[raw.length];
        for (int i = 0; i < raw.length; i++) plain[i] = (byte) (raw[i] ^ KEY[i % KEY.length]);
        CharsetDecoder decoder =
                StandardCharsets.UTF_8
                        .newDecoder()
                        .onMalformedInput(CodingErrorAction.REPORT)
                        .onUnmappableCharacter(CodingErrorAction.REPORT);
        try {
            CharBuffer text = decoder.decode(ByteBuffer.wrap(plain));
            return text.toString();
        } catch (CharacterCodingException e) {
            throw new IOException("bzp: utf-8", e);
        }
    }

    private static byte[] trim(byte[] input) {
        int start = 0;
        int end = input.length;
        while (start < end && isSpace(input[start])) start++;
        while (end > start && isSpace(input[end - 1])) end--;
        if (start == 0 && end == input.length) return input;
        byte[] out = new byte[end - start];
        System.arraycopy(input, start, out, 0, out.length);
        return out;
    }

    private static boolean isSpace(byte value) {
        return value == ' ' || value == '\t' || value == '\r' || value == '\n';
    }
}
