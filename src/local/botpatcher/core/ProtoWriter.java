package local.botpatcher.core;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

/** Minimal protobuf writer: just the wire types used by BotPersonality. */
final class ProtoWriter {
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();

    void string(int tag, String value) {
        if (value == null) return;
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        key(tag, 2);
        varint(bytes.length);
        out.write(bytes, 0, bytes.length);
    }

    void integer(int tag, int value) {
        key(tag, 0);
        varint(value);
    }

    void bool(int tag, boolean value) {
        key(tag, 0);
        varint(value ? 1 : 0);
    }

    void message(int tag, byte[] value) {
        if (value == null) return;
        key(tag, 2);
        varint(value.length);
        out.write(value, 0, value.length);
    }

    byte[] toByteArray() {
        return out.toByteArray();
    }

    private void key(int tag, int wire) {
        if (tag <= 0) throw new IllegalArgumentException("tag");
        varint((tag << 3) | wire);
    }

    private void varint(int value) {
        long remaining = value & 0xFFFFFFFFL;
        while (remaining >= 0x80) {
            out.write((int) (remaining & 0x7F) | 0x80);
            remaining >>>= 7;
        }
        out.write((int) remaining);
    }
}
