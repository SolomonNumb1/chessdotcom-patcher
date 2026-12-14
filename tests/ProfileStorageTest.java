package local.botpatcher;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class ProfileStorageTest {
    private static void check(byte[] expected, Path file) throws IOException {
        if (!Arrays.equals(expected, Files.readAllBytes(file))) throw new AssertionError(file);
    }

    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("import-profiles-");
        Path stage = dir.resolve(".import-" + UUID.randomUUID());
        Path legacy = dir.resolve("custom-legacy-a012");
        Path other = dir.resolve(".import-unrecognized");
        Path blob = dir.resolve("test.wav");
        Path link = dir.resolve("link.wav");
        Path stagedSpec = stage.resolve("spec.json");
        try {
            Files.createDirectory(stage);
            Files.createDirectory(legacy);
            Files.createDirectory(other);
            for (int i = 0; i < 2; i++) {
                if (i == 1) Files.write(stagedSpec, new byte[]{1});
                File[] dirs = ProfileStorage.profileDirectories(dir.toFile());
                Set<File> expected = new HashSet<>(Arrays.asList(legacy.toFile(), other.toFile()));
                if (dirs == null || !expected.equals(new HashSet<>(Arrays.asList(dirs))))
                    throw new AssertionError("only recognized import staging should be hidden");
                if (!Files.isDirectory(stage)) throw new AssertionError("staging was removed");
            }
            byte[] audio = new byte[33001];
            audio[0] = 8;
            audio[20000] = 45;
            audio[audio.length - 1] = 22;
            ProfileStorage.storeMedia(blob.toFile(), audio);
            check(audio, blob);
            Files.setLastModifiedTime(blob, FileTime.fromMillis(1000000000000L));
            FileTime time = Files.getLastModifiedTime(blob);
            ProfileStorage.storeMedia(blob.toFile(), audio);
            if (!Files.getLastModifiedTime(blob).equals(time)) throw new AssertionError("valid blob rewritten");
            for (int length : new int[]{0, audio.length - 1, audio.length, audio.length + 1}) {
                byte[] damaged = Arrays.copyOf(audio, length);
                if (length == audio.length) damaged[20000] ^= 1;
                Files.write(blob, damaged);
                ProfileStorage.storeMedia(blob.toFile(), audio);
                check(audio, blob);
            }
            try {
                ProfileStorage.storeMedia(legacy.toFile(), audio);
                throw new AssertionError("non-file replaced");
            } catch (IOException expected) {
                if (!Files.isDirectory(legacy)) throw new AssertionError("directory removed");
            }
            try {
                Files.createSymbolicLink(link, blob);
            } catch (IOException | UnsupportedOperationException | SecurityException unavailable) {
                // Some test hosts cannot create symlinks.
            }
            if (Files.isSymbolicLink(link)) {
                try {
                    ProfileStorage.storeMedia(link.toFile(), new byte[]{99});
                    throw new AssertionError("symlink accepted");
                } catch (IOException expected) {
                    check(audio, blob);
                    if (!Files.isSymbolicLink(link)) throw new AssertionError("link replaced");
                }
            }
        } finally {
            for (Path path : Arrays.asList(link, blob, stagedSpec, stage, legacy, other, dir))
                Files.deleteIfExists(path);
        }
        System.out.println("ProfileStorageTest passed: interrupted imports, media reuse and repair.");
    }
}
