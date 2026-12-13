package local.botpatcher.core;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.Adler32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;

/** Overlay slot table and equal-length DEX string patching. */
public final class DexEditTest {
    public static void main(String[] args) throws Exception {
        synthetic();
        realDex();
        slots();
        System.out.println("DexEditTest OK");
    }

    private static void synthetic() throws Exception {
        byte[] dex = new byte[160];
        System.arraycopy("dex\n035\0".getBytes(StandardCharsets.US_ASCII), 0, dex, 0, 8);
        writeInt(dex, 32, dex.length);
        System.arraycopy("ABCDEF".getBytes(StandardCharsets.US_ASCII), 0, dex, 40, 6);
        System.arraycopy("0123456789".getBytes(StandardCharsets.US_ASCII), 0, dex, 60, 10);
        DexEdit.fixHeader(dex);
        Map<String, String> changes = new LinkedHashMap<>();
        changes.put("ABCDEF", "uvwxyz");
        changes.put("0123456789", "9876543210");
        byte[] patched = DexEdit.replaceStrings(dex, changes);
        eq(dex.length, patched.length, "length");
        expect(patched, 40, "uvwxyz");
        expect(patched, 60, "9876543210");
        header(patched);

        try {
            DexEdit.replaceStrings(dex, single("ABCDEF", "short"));
            throw new AssertionError("unequal length accepted");
        } catch (IOException expected) {
        }
        try {
            DexEdit.replaceStrings(dex, single("AAAA", "BBBB"));
            throw new AssertionError("repeated string accepted");
        } catch (IOException expected) {
        }
        try {
            DexEdit.replaceStrings(dex, single("nope", "else"));
            throw new AssertionError("missing string accepted");
        } catch (IOException expected) {
        }
    }

    private static void realDex() throws Exception {
        File pack = new File("inputs/resource-pack.zip");
        if (!pack.isFile()) {
            System.out.println("DexEditTest: inputs missing, real dex skipped");
            return;
        }
        byte[] dex = payload(pack, "classes13.dex");
        List<SlotTable.Slot> slots;
        try (InputStream stream = new FileInputStream("assets/retired-slots.tsv")) {
            slots = SlotTable.parse(stream).slots();
        }
        eq(25, slots.size(), "slot count");
        SlotTable.Slot slot = slots.get(0);
        String a = repeat('0'), b = repeat('1'), c = repeat('2'), d = repeat('3');
        String uuid = "00000000-1111-2222-3333-444444444444";
        eq(64, slot.enBzp.length(), "bzp hash");
        Map<String, String> changes = new LinkedHashMap<>();
        changes.put(slot.enBzp, a);
        changes.put(slot.ruBzp, b);
        changes.put(slot.enPb, c);
        changes.put(slot.ruPb, d);
        changes.put(slot.uuid, uuid);
        byte[] patched = DexEdit.replaceStrings(dex, changes);
        eq(dex.length, patched.length, "dex size");
        header(patched);
        for (String value : new String[] {a, b, c, d, uuid})
            if (indexOf(patched, value.getBytes(StandardCharsets.US_ASCII)) < 0)
                throw new AssertionError("missing " + value);
        for (String value : new String[] {slot.enBzp, slot.ruBzp, slot.enPb, slot.ruPb, slot.uuid})
            if (indexOf(patched, value.getBytes(StandardCharsets.US_ASCII)) >= 0)
                throw new AssertionError("stale " + value);

        changes.clear();
        changes.put(slot.enBzp, a);
        changes.put(slot.ruBzp, a);
        try {
            DexEdit.replaceStrings(dex, changes);
            throw new AssertionError("duplicate target accepted");
        } catch (IOException expected) {
        }
    }

    private static void slots() throws Exception {
        try (InputStream stream = new FileInputStream("assets/retired-slots.tsv")) {
            SlotTable table = SlotTable.parse(stream);
            eq(25, table.size(), "table size");
            SlotTable.Slot first = table.slots().get(0);
            eq("duolingo-duo", first.folder, "folder");
            eq("local-retired-duolingo-duo-01", first.slug, "slug");
            eq("e866756b-4c4a-5a0b-b393-e405ee542c13", first.uuid, "uuid");
        }
        try (InputStream stream = new ByteArrayInputStream(
                "wrong\theader\n".getBytes(StandardCharsets.US_ASCII))) {
            SlotTable.parse(stream);
            throw new AssertionError("bad header accepted");
        } catch (IOException expected) {
        }
    }

    private static Map<String, String> single(String from, String to) {
        Map<String, String> out = new LinkedHashMap<>();
        out.put(from, to);
        return out;
    }

    private static String repeat(char ch) {
        char[] value = new char[64];
        Arrays.fill(value, ch);
        return new String(value);
    }

    private static void expect(byte[] data, int at, String text) {
        byte[] value = text.getBytes(StandardCharsets.US_ASCII);
        for (int i = 0; i < value.length; i++)
            if (data[at + i] != value[i]) throw new AssertionError("bytes at " + at);
    }

    private static void header(byte[] dex) throws Exception {
        Adler32 adler = new Adler32();
        adler.update(dex, 12, dex.length - 12);
        if ((int) adler.getValue() != DexEdit.readInt(dex, 8))
            throw new AssertionError("checksum");
        MessageDigest sha = MessageDigest.getInstance("SHA-1");
        sha.update(dex, 32, dex.length - 32);
        byte[] signature = sha.digest();
        for (int i = 0; i < 20; i++)
            if (signature[i] != dex[12 + i]) throw new AssertionError("signature");
    }

    private static byte[] payload(File pack, String name) throws Exception {
        try (ZipFile outer = new ZipFile(pack);
                InputStream raw = outer.getInputStream(outer.getEntry("patch-payload.zip"));
                ZipInputStream inner = new ZipInputStream(raw)) {
            for (ZipEntry entry; (entry = inner.getNextEntry()) != null; )
                if (name.equals(entry.getName())) {
                    ByteArrayOutputStream out = new ByteArrayOutputStream();
                    byte[] buffer = new byte[32768];
                    for (int n; (n = inner.read(buffer)) != -1; ) out.write(buffer, 0, n);
                    return out.toByteArray();
                }
        }
        throw new IOException("payload entry " + name);
    }

    private static int indexOf(byte[] data, byte[] needle) {
        outer:
        for (int i = 0; i <= data.length - needle.length; i++) {
            for (int j = 0; j < needle.length; j++)
                if (data[i + j] != needle[j]) continue outer;
            return i;
        }
        return -1;
    }

    private static void writeInt(byte[] data, int at, int value) {
        data[at] = (byte) value;
        data[at + 1] = (byte) (value >>> 8);
        data[at + 2] = (byte) (value >>> 16);
        data[at + 3] = (byte) (value >>> 24);
    }

    private static void eq(int expected, int actual, String what) {
        if (expected != actual) throw new AssertionError(what + ": " + actual);
    }

    private static void eq(String expected, String actual, String what) {
        if (!expected.equals(actual)) throw new AssertionError(what + ": " + actual);
    }
}
