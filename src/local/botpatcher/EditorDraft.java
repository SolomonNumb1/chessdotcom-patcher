package local.botpatcher;

import java.io.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** Large dialog state must not cross Binder. Use only a bounded, private cache. */
final class EditorDraft {
    private static final int MAX_CHARS = 600_000, MAX_FIELDS = 4096;
    private static final String DIR = "editor-drafts";
    private EditorDraft() {}

    static boolean inline(List<String> values) {
        long chars = values.size() * 8L;
        for (String value : values) chars += value.length();
        return chars <= 32_000;
    }

    private static boolean owned(String name) {
        return name != null && name.matches("draft-[0-9]{1,20}[.]bin");
    }

    static synchronized String write(File cache, List<String> values) throws IOException {
        if (values.size() > MAX_FIELDS) throw new IOException("draft rows");
        int left = MAX_CHARS;
        for (String value : values) {
            if (value.length() > left) throw new IOException("draft length");
            left -= value.length();
        }
        File dir = new File(cache, DIR);
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("draft directory");
        File[] old = dir.listFiles((d, name) -> owned(name));
        if (old == null) throw new IOException("draft directory");
        Arrays.sort(old, Comparator.comparingLong(File::lastModified));
        for (int i = 0; i < old.length - 3; i++)
            if (!old[i].delete()) throw new IOException("draft cache full");
        File file = File.createTempFile("draft-", ".bin", dir);
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(file)))) {
            out.writeInt(values.size());
            for (String value : values) {
                out.writeInt(value.length());
                out.writeChars(value);
            }
        } catch (IOException e) {
            file.delete();
            throw e;
        }
        return file.getName();
    }

    static synchronized ArrayList<String> read(File cache, String id) {
        if (!owned(id)) return null;
        File file = new File(new File(cache, DIR), id);
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(file)))) {
            int count = in.readInt(), left = MAX_CHARS;
            if (count < 0 || count > MAX_FIELDS) return null;
            ArrayList<String> result = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                int n = in.readInt();
                if (n < 0 || n > left) return null;
                left -= n;
                char[] chars = new char[n];
                for (int j = 0; j < n; j++) chars[j] = in.readChar();
                result.add(new String(chars));
            }
            return in.read() == -1 ? result : null;
        } catch (IOException e) {
            return null;
        }
    }

    static synchronized void discard(File cache, String id) {
        if (owned(id)) new File(new File(cache, DIR), id).delete();
    }
}
