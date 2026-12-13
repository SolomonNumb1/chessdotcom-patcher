package local.botpatcher.core;

import java.io.IOException;

/** {@code asset.add}, {@code asset.replace} and {@code asset.remove}. */
public final class AssetOperation implements Operation {
    public enum Type {
        ADD,
        REPLACE,
        REMOVE
    }

    private final Type type;
    private final String path;
    private final byte[] data;
    private final boolean optional;

    private AssetOperation(Type type, String path, byte[] data, boolean optional) {
        this.type = type;
        this.path = FileSet.path(path);
        this.data = data;
        this.optional = optional;
    }

    public static AssetOperation add(String path, byte[] data) {
        return new AssetOperation(Type.ADD, path, data, false);
    }

    public static AssetOperation addIfAbsent(String path, byte[] data) {
        return new AssetOperation(Type.ADD, path, data, true);
    }

    public static AssetOperation replace(String path, byte[] data) {
        return new AssetOperation(Type.REPLACE, path, data, false);
    }

    public static AssetOperation replaceIfPresent(String path, byte[] data) {
        return new AssetOperation(Type.REPLACE, path, data, true);
    }

    public static AssetOperation remove(String path) {
        return new AssetOperation(Type.REMOVE, path, null, false);
    }

    public static AssetOperation removeIfPresent(String path) {
        return new AssetOperation(Type.REMOVE, path, null, true);
    }

    @Override
    public String name() {
        return "asset." + type.name().toLowerCase(java.util.Locale.ROOT) + ":" + path;
    }

    @Override
    public void apply(FileSet files) throws IOException {
        switch (type) {
            case ADD:
                if (files.has(path)) {
                    if (optional) return;
                    throw new IOException("asset exists: " + path);
                }
                files.put(path, data);
                break;
            case REPLACE:
                if (!files.has(path)) {
                    if (optional) return;
                    throw new IOException("asset missing: " + path);
                }
                files.put(path, data);
                break;
            case REMOVE:
                if (files.remove(path) == null) {
                    if (optional) return;
                    throw new IOException("asset missing: " + path);
                }
                break;
            default:
                throw new IllegalStateException(type.name());
        }
    }
}
