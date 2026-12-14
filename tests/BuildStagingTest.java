package local.botpatcher;

import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.util.concurrent.*;
import java.util.stream.Stream;
import java.util.Comparator;

public final class BuildStagingTest {
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }
    private static Path file(Path root, String name) throws IOException {
        return Files.write(root.resolve(name), new byte[]{42});
    }
    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory("staging-recovery-");
        try {
            Path old = Files.createTempDirectory(root, "own-build-");
            for (String name : new String[]{"com.chess.apk", "config.arm64_v8a.apk",
                    "config.xxhdpi.apk", "unsigned-0.apk", "unsigned-1.apk", "unsigned-2.apk",
                    "speech-only-154.dex"}) file(old, name);
            Path input = Files.createDirectory(root.resolve("own-build-20"));
            file(input, "source.xapk");
            Path empty = Files.createDirectory(root.resolve("own-build-21"));
            Path unknown = Files.createDirectory(root.resolve("own-build-22"));
            Path userData = file(unknown, "my.chesscoach");
            Path sibling = file(unknown, "com.chess.apk");
            Path other = file(Files.createDirectory(root.resolve("own-build-other")), "com.chess.apk");
            Path nested = Files.createDirectories(root.resolve("own-build-23/com.chess.apk"));
            Path untouched = file(root, "source.xapk");
            Path linked = root.resolve("own-build-24");
            Path target = Files.createDirectory(root.resolve("profile"));
            Path original = file(target, "com.chess.apk");
            try {
                Files.createSymbolicLink(linked, target);
            } catch (UnsupportedOperationException | IOException | SecurityException unavailable) {
                System.out.println("Symlink creation unavailable; link case skipped.");
            }
            BuildStaging process = new BuildStaging();
            check(!process.started());
            process.recover(root.toFile());
            check(process.started() && !Files.exists(old) && !Files.exists(input) && !Files.exists(empty));
            for (Path protectedPath : new Path[]{userData, sibling, other, nested, untouched, original})
                check(Files.exists(protectedPath));
            Path active = Files.createTempDirectory(root, "own-build-");
            Path retained = file(active, "com.chess.apk");
            process.recover(root.toFile()); // rotation / second build in the same process
            check(Files.exists(retained));
            new BuildStaging().recover(root.toFile()); // next cold launch
            check(!Files.exists(active));

            CountDownLatch scanning = new CountDownLatch(1), resume = new CountDownLatch(1);
            File paused = new File(root.toString()) {
                @Override public File[] listFiles() {
                    scanning.countDown();
                    try { if (!resume.await(5, TimeUnit.SECONDS)) throw new AssertionError(); }
                    catch (InterruptedException e) { throw new AssertionError(e); }
                    return super.listFiles();
                }
            };
            BuildStaging cold = new BuildStaging();
            ExecutorService pool = Executors.newFixedThreadPool(2);
            try {
                Future<?> observer = pool.submit(() -> cold.recover(paused));
                check(scanning.await(5, TimeUnit.SECONDS));
                CountDownLatch entering = new CountDownLatch(1);
                Future<Path> builder = pool.submit(() -> {
                    entering.countDown();
                    cold.recover(root.toFile());
                    return file(Files.createTempDirectory(root, "own-build-"), "com.chess.apk");
                });
                check(entering.await(5, TimeUnit.SECONDS));
                try {
                    builder.get(100, TimeUnit.MILLISECONDS);
                    throw new AssertionError("build ran during recovery");
                } catch (TimeoutException expected) { }
                resume.countDown();
                observer.get(5, TimeUnit.SECONDS);
                check(Files.exists(builder.get(5, TimeUnit.SECONDS)));
            } finally {
                resume.countDown();
                pool.shutdownNow();
            }
            System.out.println("BuildStagingTest passed");
        } finally {
            try (Stream<Path> files = Files.walk(root)) {
                for (Path path : (Iterable<Path>)files.sorted(Comparator.reverseOrder())::iterator)
                    Files.deleteIfExists(path);
            }
        }
    }
}
