package local.botpatcher;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/** Simulated files left by a dead writer, tested by a fresh reader. */
public final class BotProfileFilesTest {
    private static final byte[] OLD = {1, 2}, NEW = {3, 4};
    private static final byte[] FIRST = {5, 6}, SECOND = {7, 8};

    private static void expect(Path path, byte[] contents) throws Exception {
        if (!Arrays.equals(Files.readAllBytes(path), contents)) throw new AssertionError(path);
    }

    private static void missing(Path path) {
        if (Files.exists(path)) throw new AssertionError(path);
    }

    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("editor-files-");
        Path spec = dir.resolve("spec.json"), pic = dir.resolve("avatar.png");
        Path staged = dir.resolve(".spec.next"), replacement = dir.resolve(".avatar.next");
        Path backup = dir.resolve(".avatar.previous"), absent = dir.resolve(".avatar.absent");
        try {
            // Existing legacy pair and a text-only edit.
            Files.write(spec, OLD);
            Files.write(pic, FIRST);
            BotProfileFiles files = new BotProfileFiles(dir.toFile());
            files.recover();
            expect(spec, OLD);
            expect(pic, FIRST);
            files.save(NEW, null);
            expect(spec, NEW);
            expect(pic, FIRST);

            // Process termination before swap, between both avatar renames,
            // or after the swap but before the final spec rename.
            for (int step = 0; step < 3; step++) {
                Files.write(staged, OLD);
                Files.write(replacement, SECOND);
                if (step > 0) Files.move(pic, backup);
                if (step > 1) Files.move(replacement, pic);
                new BotProfileFiles(dir.toFile()).recover();
                new BotProfileFiles(dir.toFile()).recover();
                expect(spec, NEW);
                expect(pic, FIRST);
                missing(staged);
                missing(backup);
            }

            // After commit a leftover backup must never win, even on a new edit.
            Files.move(pic, backup);
            Files.write(pic, SECOND);
            Files.write(spec, OLD);
            new BotProfileFiles(dir.toFile()).recover();
            expect(pic, SECOND);
            expect(spec, OLD);
            files.save(NEW, null);
            expect(spec, NEW);
            expect(pic, SECOND);
            missing(backup);

            // Simulate interrupted first avatar for a profile without one.
            Files.createFile(absent);
            Files.write(staged, OLD);
            new BotProfileFiles(dir.toFile()).recover();
            missing(pic);
            missing(absent);
            expect(spec, NEW);
            files.save(OLD, FIRST);
            expect(spec, OLD);
            expect(pic, FIRST);
            files.save(NEW, SECOND);
            expect(spec, NEW);
            expect(pic, SECOND);

            // A staging conflict must not remove either live file.
            Files.createDirectory(replacement);
            try {
                files.save(OLD, FIRST);
                throw new AssertionError("invalid staging entry accepted");
            } catch (IOException expected) {
                expect(spec, NEW);
                expect(pic, SECOND);
            }
            Files.delete(replacement);
            // An ambiguous recovery must fail closed, without touching live data.
            Files.write(staged, OLD);
            Files.write(backup, FIRST);
            Files.createFile(absent);
            try {
                files.recover();
                throw new AssertionError("conflicting markers accepted");
            } catch (IOException expected) {
                expect(spec, NEW);
                expect(pic, SECOND);
                expect(backup, FIRST);
            }
        } finally {
            for (Path testFile : Arrays.asList(staged, replacement, backup, absent, spec, pic, dir))
                Files.deleteIfExists(testFile);
        }
        System.out.println("BotProfileFilesTest passed");
    }
}
