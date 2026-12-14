package local.botpatcher.core;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

public final class OpeningBookTest {
    private static final long INITIAL = 0x463b96181691fc9cL;
    static final String PGN =
            "[Event \"Book test\"]\n"
            + "1.e4 e5 (1... c5 2. Nf3 (2. c3)) 2. Nf3 Nc6 3. Bb5 a6 "
            + "4. Ba4 Nf6 5. O-O Be7 6. Re1 b5 7. Bb3 O-O *\n\n"
            + "1. e4 d5 2. exd5 Qxd5 *\n\n"
            + "[FEN \"4k3/P7/8/3pP3/8/8/8/4K3 w - d6 0 1\"]\n"
            + "1. exd6 (1. a8=N) *\n";
    public static void main(String[] args) throws Exception {
        byte[] all = OpeningBook.fromPgn(PGN, OpeningBook.BOTH, 24, false);
        check(OpeningBook.records(all) > 15, "variants, both sides and FEN");
        check(initial(all).get(796) == 2, "same move increases weight");
        String header = "[Event \"Blitz [3+2] \\\"cup\\\" \\\\ [final]\"]\n";
        check(java.util.Arrays.equals(all, OpeningBook.fromPgn(header + PGN, OpeningBook.BOTH, 24, false)),
                "quoted brackets, quotes and backslashes must not terminate tag");
        rejects(() -> OpeningBook.fromPgn("[Event \"unfinished ]\n1. e4 *", 0, 12, false));
        rejects(() -> OpeningBook.fromPgn("[FEN \"4k3/8/8/8/8/8/8/4K3 w KQ - 0 1\"]\n1. Kd1 *", 0, 12, false));
        rejects(() -> OpeningBook.fromPgn("[FEN \"8/8/8/8/8/8/5k2/4K3 w - - 0 1\"]\n1. Kd1 *", 0, 12, false));
        byte[] white = OpeningBook.fromPgn(PGN, OpeningBook.WHITE, 2, true);
        check(OpeningBook.records(white) == 3, "color and depth");
        check(initial(white).get(796) == 1, "uniform");
        byte[] black = OpeningBook.fromPgn(PGN, OpeningBook.BLACK, 2, false);
        check(initial(black).isEmpty(), "black-only excludes first white move");
        try {
            OpeningBook.fromPgn("\ufeff% ignored long comment\r\n1. e4 e5\r2. e6 *", 0, 12, false);
            throw new AssertionError("invalid PGN after escape line");
        } catch (IOException expected) {
            check(expected.getMessage().contains("line 3:"), "error line after escape line");
        }
        rejects(() -> OpeningBook.fromPgn("1. e4# e5 *", 0, 12, false));
        rejects(() -> OpeningBook.fromPgn("1. e4+!? e5 *", 0, 12, false));
        rejects(() -> OpeningBook.fromPgn("1. e4 d5 2. Bb5# *", 0, 12, false));
        check(OpeningBook.records(OpeningBook.fromPgn("1. e4 d5 2. Bb5+! c6 *", 0, 12, false)) == 4,
                "legal check and its block");
        check(OpeningBook.records(OpeningBook.fromPgn("% escape line\n1. f3 e5 2. g4 Qh4#! 0-1", 0, 12, false)) == 4,
                "valid mate");
        rejects(() -> OpeningBook.fromPgn("[FEN \"4k3/8/8/4P3/8/8/8/4K3 w - d6 0 1\"]\n1. e6 *", 0, 12, false));
        rejects(() -> OpeningBook.fromPgn("1. e5 *", OpeningBook.BOTH, 12, false));
        rejects(() -> OpeningBook.fromPgn("1. e4 (1. d4", OpeningBook.BOTH, 12, false));
        rejects(() -> OpeningBook.fromPgn("1. e4 *", OpeningBook.BLACK, 12, false));
        rejects(() -> OpeningBook.records(new byte[15]));
        if (args.length == 1) {
            Files.write(Paths.get(args[0], "audit.pgn"), PGN.getBytes(StandardCharsets.UTF_8));
            Files.write(Paths.get(args[0], "audit.bin"), all);
        }
        System.out.println("OpeningBookTest OK");
    }
    private static Map<Integer,Integer> initial(byte[] bytes) {
        Map<Integer,Integer> out = new HashMap<>();
        ByteBuffer b = ByteBuffer.wrap(bytes);
        while (b.hasRemaining()) {
            long key = b.getLong();
            int move = b.getShort() & 65535, weight = b.getShort() & 65535;
            b.getInt();
            if (key == INITIAL) out.put(move, weight);
        }
        return out;
    }
    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }
    @FunctionalInterface interface Action { void run() throws IOException; }
    private static void rejects(Action f) throws Exception {
        try {
            f.run();
            throw new AssertionError("invalid input accepted");
        } catch (IOException expected) {}
    }
}
