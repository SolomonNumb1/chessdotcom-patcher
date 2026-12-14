package local.botpatcher;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.regex.Pattern;

/** Shared file operations for locally imported profiles. No Android dependencies. */
final class ProfileStorage {
    private static final Pattern IMPORT = Pattern.compile(
            "[.]import-[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}");

    private ProfileStorage() {}

    // Import staging belongs to the writer until the directory rename. Never delete it
    // here, even if a process died in the middle. Live profile slugs start with "custom-".
    static File[] profileDirectories(File root) {
        return root.listFiles(file -> file.isDirectory() && !IMPORT.matcher(file.getName()).matches());
    }

    // The caller derives dest from the SHA-256 of content. Compare all bytes before
    // reusing existing media. An I/O error is not evidence that a file is corrupt.
    static synchronized void storeMedia(File dest, byte[] content) throws IOException {
        Path path = dest.toPath();
        if (!Files.notExists(path, LinkOption.NOFOLLOW_LINKS)) {
            BasicFileAttributes attrs = Files.readAttributes(
                    path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
            if (!attrs.isRegularFile()) throw new IOException("invalid coach media entry");
            if (attrs.size() == content.length && sameBytes(path, content)) return;
        }
        Path tmp = Files.createTempFile(path.getParent(), "coach-media-", ".tmp");
        try {
            try (FileOutputStream stream = new FileOutputStream(tmp.toFile())) {
                stream.write(content);
                stream.getFD().sync();
            }
            Files.move(tmp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    private static boolean sameBytes(Path path, byte[] content) throws IOException {
        try (InputStream input = Files.newInputStream(path)) {
            byte[] buffer = new byte[16384];
            int offset = 0;
            for (int n; (n = input.read(buffer)) != -1; ) {
                if (n == 0) throw new IOException("could not read coach media");
                if (n > content.length - offset) return false;
                for (int i = 0; i < n; i++)
                    if (buffer[i] != content[offset++]) return false;
            }
            return offset == content.length;
        }
    }
}
