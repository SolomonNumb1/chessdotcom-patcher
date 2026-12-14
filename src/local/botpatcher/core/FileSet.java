package local.botpatcher.core;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Entry order follows the payload, then additions in operation order. A replacement keeps
 * its slot. File content is shared, so operations must replace byte arrays, not mutate them.
 */
public final class FileSet {
    private final LinkedHashMap<String, byte[]> files = new LinkedHashMap<>();

    public FileSet() {}

    public FileSet(Map<String, byte[]> source) {
        for (Map.Entry<String, byte[]> entry : source.entrySet())
            files.put(path(entry.getKey()), entry.getValue());
    }

    public boolean has(String path) {
        return files.containsKey(path(path));
    }

    public byte[] get(String path) {
        return files.get(path(path));
    }

    public void put(String path, byte[] data) {
        if (data == null) throw new IllegalArgumentException("data");
        files.put(path(path), data);
    }

    public byte[] remove(String path) {
        return files.remove(path(path));
    }

    public int size() {
        return files.size();
    }

    public Map<String, byte[]> files() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(files));
    }

    public FileSet copy() {
        return new FileSet(files);
    }

    static String path(String value) {
        if (value == null || value.isEmpty() || value.length() > 512)
            throw new IllegalArgumentException("path");
        if (value.startsWith("/") || value.startsWith("\\") || value.contains("\\"))
            throw new IllegalArgumentException("path");
        if (value.endsWith("/")) throw new IllegalArgumentException("path");
        for (String part : value.split("/", -1)) {
            if (part.isEmpty() || ".".equals(part) || "..".equals(part))
                throw new IllegalArgumentException("path");
            for (int i = 0; i < part.length(); i++) {
                char c = part.charAt(i);
                if (Character.isISOControl(c)) throw new IllegalArgumentException("path");
            }
        }
        return value;
    }
}
