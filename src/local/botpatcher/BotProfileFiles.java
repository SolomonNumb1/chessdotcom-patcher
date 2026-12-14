package local.botpatcher;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * Two-file transaction in a single private bot directory. The old spec stays
 * visible until the last atomic rename. All readers and writers use the same
 * CustomBots lock. No manifest or change to the format of either file.
 */
final class BotProfileFiles {
    private final File spec, avatar, nextSpec, nextAvatar, oldAvatar, noAvatar;

    BotProfileFiles(File dir) {
        spec = new File(dir, "spec.json");
        avatar = new File(dir, "avatar.png");
        nextSpec = new File(dir, ".spec.next");
        nextAvatar = new File(dir, ".avatar.next");
        oldAvatar = new File(dir, ".avatar.previous");
        noAvatar = new File(dir, ".avatar.absent");
    }

    private static void stage(File file, byte[] bytes) throws IOException {
        if (!file.createNewFile()) throw new IOException("staging conflict");
        try (FileOutputStream stream = new FileOutputStream(file)) {
            stream.write(bytes);
            stream.getFD().sync();
        }
    }

    private static void move(File from, File to) throws IOException {
        Files.move(from.toPath(), to.toPath(),
                StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    }

    private static boolean present(File file) throws IOException {
        if (file.isFile()) return true;
        if (Files.notExists(file.toPath())) return false;
        throw new IOException("invalid bot storage entry");
    }

    /**
     * A pending spec means the commit did not happen. Restore the original
     * avatar before removing the pending spec. A second interruption is safe.
     * With no pending spec the pair has committed, so never restore a backup.
     */
    void recover() throws IOException {
        if (!present(nextSpec)) return;
        boolean backup = present(oldAvatar), absent = present(noAvatar);
        if (backup && absent) throw new IOException("conflicting bot recovery markers");
        if (backup) move(oldAvatar, avatar);
        if (absent && present(avatar)) Files.delete(avatar.toPath());
        if (absent) Files.delete(noAvatar.toPath());
        Files.delete(nextSpec.toPath());
    }

    private void clean() throws IOException {
        for (File file : new File[] {oldAvatar, noAvatar, nextAvatar})
            if (present(file)) Files.delete(file.toPath());
    }

    void save(byte[] json, byte[] png) throws IOException {
        recover();
        clean(); // never carry markers across transactions
        present(spec);
        boolean replaceAvatar = png != null && present(avatar);
        try {
            stage(nextSpec, json);
            if (png != null) {
                stage(nextAvatar, png);
                if (replaceAvatar) move(avatar, oldAvatar);
                else stage(noAvatar, new byte[0]);
                move(nextAvatar, avatar);
            }
            move(nextSpec, spec); // commit point, also for text-only saves
        } catch (IOException failure) {
            try {
                recover();
                clean();
            } catch (IOException cleanup) {
                failure.addSuppressed(cleanup);
            }
            throw failure;
        }
        try {
            clean();
        } catch (IOException ignored) {
            // Already committed; a later writer will retry cleanup before staging.
        }
    }
}
