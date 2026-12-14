package local.botpatcher.core;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Local PGN-to-Polyglot converter and structural checker for imported books. */
public final class OpeningBook {
    public static final int MAX_BYTES = 4 * 1024 * 1024;
    public static final int MAX_PGN = 512 * 1024;
    public static final int BOTH = 0, WHITE = 1, BLACK = 2;
    private static final String START =
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";
    private static final Pattern TOKENS = Pattern.compile(
            "\\{[^}]*\\}|;[^\\r\\n]*|"
            // A ']' in a quoted tag value is data. Skip escaped quotes and backslashes.
            + "\\[(?:[^\"\\]\\r\\n]++|\"(?:[^\"\\\\\\r\\n]++|\\\\[^\\r\\n])*+\")*+\\]"
            + "|[()]|\\$\\d+|\\d+\\.{1,3}|[^\\s{};\\[\\]()$]+|[^\\s]");
    private static final Pattern FEN = Pattern.compile("\\[FEN\\s+\"([^\"\\r\\n]*)\"\\s*]", Pattern.CASE_INSENSITIVE);
    private static final Pattern SAN = Pattern.compile("([KQRBN]?)([a-h]?)([1-8]?)(x?)([a-h][1-8])(?:=?([QRBN]))?");
    private static final String PIECES = "pnbrqk";

    private OpeningBook() {}

    public static int records(byte[] bytes) throws IOException {
        if (bytes == null || bytes.length == 0 || bytes.length > MAX_BYTES || bytes.length % 16 != 0)
            throw new IOException("expected a nonempty Polyglot book (up to 4 MiB)");
        ByteBuffer in = ByteBuffer.wrap(bytes);
        long prev = 0;
        boolean positive = false;
        int n = 0;
        while (in.hasRemaining()) {
            long key = in.getLong();
            int move = in.getShort() & 65535;
            if (n++ != 0 && Long.compareUnsigned(key, prev) < 0)
                throw new IOException("Polyglot positions are out of order");
            int from = (move >>> 6) & 63, to = move & 63;
            if (from == to || move >>> 12 > 4) throw new IOException("invalid Polyglot move");
            positive |= (in.getShort() & 65535) != 0;
            in.getInt();
            prev = key;
        }
        if (!positive) throw new IOException("book contains no moves with positive weight");
        return n;
    }

    /** Repeated continuations raise their weight unless equal weights are selected. */
    public static byte[] fromPgn(String pgn, int side, int maxPlies, boolean uniform) throws IOException {
        if (pgn == null || pgn.length() > MAX_PGN || maxPlies < 1 || maxPlies > 200
                || side < BOTH || side > BLACK) throw new IOException("invalid PGN or book limits");
        TreeMap<Long, TreeMap<Integer, Integer>> entries = new TreeMap<>(Long::compareUnsigned);
        ArrayDeque<Frame> branches = new ArrayDeque<>();
        pgn = pgn.replace("\ufeff", "").replace("\r\n", "\n").replace('\r', '\n')
                .replaceAll("(?m)^%[^\\r\\n]*", "");
        Matcher words = TOKENS.matcher(pgn);
        Board gameStart = new Board(START), board = gameStart, before = null;
        int depth = 0, count = 0;
        while (words.find()) {
            String tok = words.group();
            char first = tok.charAt(0);
            if ((first == '{' && tok.endsWith("}")) || first == ';' || first == '$'
                    || tok.matches("\\d+\\.{1,3}") || tok.matches("[!?]+")) continue;
            if (first == '[' && tok.endsWith("]")) {
                if (!branches.isEmpty()) throw new IOException("PGN tag inside a variation");
                if (before != null) {
                    gameStart = new Board(START);
                    board = gameStart;
                    before = null;
                    depth = 0;
                }
                Matcher fen = FEN.matcher(tok);
                if (fen.matches()) {
                    try {
                        gameStart = new Board(BotProfile.normalizeStartFen(fen.group(1)));
                        board = gameStart;
                    } catch (IllegalArgumentException ex) {
                        throw new IOException("invalid PGN FEN", ex);
                    }
                }
                continue;
            }
            if (tok.equals("(")) {
                if (before == null || branches.size() >= 32)
                    throw new IOException("invalid or deeply nested PGN variation");
                branches.push(new Frame(board, before, depth));
                board = before;
                before = null;
                depth--;
                continue;
            }
            if (tok.equals(")")) {
                if (branches.isEmpty()) throw new IOException("unexpected PGN variation end");
                Frame state = branches.pop();
                board = state.board;
                before = state.before;
                depth = state.depth;
                continue;
            }
            if (tok.matches("1-0|0-1|1/2-1/2|\\*")) {
                if (branches.isEmpty()) {
                    gameStart = new Board(START);
                    board = gameStart;
                    before = null;
                    depth = 0;
                }
                continue;
            }
            if (tok.length() > 80) throw new IOException("invalid long PGN token");
            if ("e.p.".equalsIgnoreCase(tok)) continue;
            Move move;
            Board next;
            try {
                move = board.parse(tok);
                next = board.play(move);
                String annotated = tok.replaceFirst("[!?]+$", "");
                if (annotated.endsWith("+") || annotated.endsWith("#")) {
                    if (!next.inCheck(next.white))
                        throw new IllegalArgumentException("false check marker");
                    if (annotated.endsWith("#") && next.hasCheckEscape())
                        throw new IllegalArgumentException("false mate marker");
                }
            } catch (IllegalArgumentException ex) {
                int line = 1;
                for (int i = 0; i < words.start() && i < pgn.length(); i++) if (pgn.charAt(i) == '\n') line++;
                throw new IOException("PGN line " + line + ": " + tok, ex);
            }
            if (depth < maxPlies && (side == BOTH || board.white == (side == WHITE))) {
                long key = board.hash();
                TreeMap<Integer, Integer> moves = entries.computeIfAbsent(key, k -> new TreeMap<>());
                int mv = move.polyglot();
                if (!moves.containsKey(mv) && ++count > MAX_BYTES / 16)
                    throw new IOException("too many book entries");
                moves.put(mv, uniform ? 1 : Math.min(65535, moves.getOrDefault(mv, 0) + 1));
            }
            before = board;
            board = next;
            depth++;
        }
        if (!branches.isEmpty()) throw new IOException("unclosed PGN variation");
        if (count == 0) throw new IOException("no matching moves in PGN");
        ByteArrayOutputStream result = new ByteArrayOutputStream(count * 16);
        DataOutputStream out = new DataOutputStream(result);
        for (Map.Entry<Long, TreeMap<Integer, Integer>> position : entries.entrySet()) {
            for (Map.Entry<Integer, Integer> entry : position.getValue().entrySet()) {
                out.writeLong(position.getKey());
                out.writeShort(entry.getKey());
                out.writeShort(entry.getValue());
                out.writeInt(0);
            }
        }
        return result.toByteArray();
    }

    private static final class Frame {
        final Board board, before; final int depth;
        Frame(Board board, Board before, int depth) { this.board = board; this.before = before; this.depth = depth; }
    }

    private static final class Move {
        final int from, to;
        final char promotion;
        final boolean castle;
        Move(int from, int to, char promotion, boolean castle) {
            this.from = from; this.to = to; this.promotion = promotion; this.castle = castle;
        }
        int polyglot() {
            int target = castle ? (from & 56) + (to > from ? 7 : 0) : to;
            return from << 6 | target | (" NBRQ".indexOf(promotion) << 12);
        }
    }

    private static final class Board {
        final char[] squares;
        final boolean white;
        final int rights, ep;
        Board(char[] squares, boolean white, int rights, int ep) {
            this.squares = squares; this.white = white; this.rights = rights; this.ep = ep;
        }
        Board(String fen) {
            if (fen.isEmpty()) throw new IllegalArgumentException("empty FEN");
            String[] fields = fen.split(" ");
            String[] ranks = fields[0].split("/");
            squares = new char[64];
            for (int row = 0; row < 8; row++) {
                int f = 0;
                for (char c : ranks[7 - row].toCharArray()) {
                    if (c >= '1' && c <= '8') f += c - '0';
                    else squares[row * 8 + f++] = c;
                }
            }
            white = fields[1].equals("w");
            int flags = 0;
            for (int i = 0; i < 4; i++) if (fields[2].indexOf("KQkq".charAt(i)) >= 0) flags |= 1 << i;
            rights = flags;
            ep = fields[3].equals("-") ? -1 : square(fields[3]);
        }

        Move parse(String input) {
            String s = input.replaceAll("[+#?!]+$", "").replace('0', 'O');
            if (s.equals("O-O") || s.equals("O-O-O")) return castling(s.equals("O-O"));
            Matcher m = SAN.matcher(s);
            if (!m.matches()) throw new IllegalArgumentException("SAN");
            char piece = m.group(1).isEmpty() ? 'P' : m.group(1).charAt(0);
            char owned = white ? piece : Character.toLowerCase(piece);
            int to = square(m.group(5));
            char promotion = m.group(6) == null ? ' ' : m.group(6).charAt(0);
            boolean finalRank = to / 8 == (white ? 7 : 0);
            if ((promotion != ' ') != (piece == 'P' && finalRank))
                throw new IllegalArgumentException("promotion");
            boolean capture = !m.group(4).isEmpty();
            Move found = null;
            for (int from = 0; from < 64; from++) {
                if (squares[from] != owned || from == to) continue;
                if (!m.group(2).isEmpty() && from % 8 != m.group(2).charAt(0) - 'a') continue;
                if (!m.group(3).isEmpty() && from / 8 != m.group(3).charAt(0) - '1') continue;
                char target = squares[to];
                if (target != 0 && (white == Character.isUpperCase(target) || Character.toUpperCase(target) == 'K'))
                    continue;
                if (piece == 'P') {
                    int df = to % 8 - from % 8, dr = to / 8 - from / 8, step = white ? 1 : -1;
                    if (capture) {
                        if (Math.abs(df) != 1 || dr != step || (target == 0
                                && (to != ep || squares[to - 8 * step] != (white ? 'p' : 'P')))) continue;
                    } else if (target != 0 || df != 0 || (dr != step
                            && (dr != 2 * step || from / 8 != (white ? 1 : 6)
                            || squares[from + 8 * step] != 0))) continue;
                } else if (capture != (target != 0) || !reaches(from, to)) continue;
                Move candidate = new Move(from, to, promotion, false);
                if (play(candidate).inCheck(white)) continue;
                if (found != null) throw new IllegalArgumentException("ambiguous SAN");
                found = candidate;
            }
            if (found == null) throw new IllegalArgumentException("illegal move");
            return found;
        }

        Move castling(boolean kingSide) {
            int from = white ? 4 : 60, delta = kingSide ? 1 : -1;
            int bit = (white ? 0 : 2) + (kingSide ? 0 : 1);
            int rook = (from & 56) + (kingSide ? 7 : 0);
            if ((rights & 1 << bit) == 0 || squares[from] != (white ? 'K' : 'k')
                    || squares[rook] != (white ? 'R' : 'r') || inCheck(white))
                throw new IllegalArgumentException("castle");
            for (int i = from + delta; i != rook; i += delta)
                if (squares[i] != 0) throw new IllegalArgumentException("castle blocked");
            Move result = new Move(from, from + 2 * delta, ' ', true);
            if (play(new Move(from, from + delta, ' ', false)).inCheck(white) || play(result).inCheck(white))
                throw new IllegalArgumentException("castle through check");
            return result;
        }

        Board play(Move m) {
            char[] next = squares.clone();
            char piece = next[m.from];
            char type = Character.toLowerCase(piece);
            next[m.from] = 0;
            int newEp = -1;
            if (type == 'p') {
                if (m.to == ep && next[m.to] == 0 && m.to % 8 != m.from % 8) next[m.to + (white ? -8 : 8)] = 0;
                if (Math.abs(m.from - m.to) == 16) newEp = (m.from + m.to) / 2;
            }
            if (m.castle) {
                boolean kingSide = m.to > m.from;
                int rook = (m.from & 56) + (kingSide ? 7 : 0);
                next[m.to + (kingSide ? -1 : 1)] = next[rook];
                next[rook] = 0;
            }
            next[m.to] = m.promotion == ' ' ? piece
                    : white ? m.promotion : Character.toLowerCase(m.promotion);
            int flags = rights & ~((type == 'k' ? white ? 3 : 12 : 0)
                    | cornerFlag(m.from) | cornerFlag(m.to));
            return new Board(next, !white, flags, newEp);
        }

        // Only called while in check, so castling cannot be an escape. A pawn promotion
        // blocks the same squares for our king regardless of the promoted piece.
        boolean hasCheckEscape() {
            int step = white ? 1 : -1;
            for (int from = 0; from < 64; from++) {
                char piece = squares[from];
                if (piece == 0 || Character.isUpperCase(piece) != white) continue;
                for (int to = 0; to < 64; to++) {
                    char target = squares[to];
                    if (target != 0 && (Character.isUpperCase(target) == white
                            || Character.toUpperCase(target) == 'K')) continue;
                    if (Character.toUpperCase(piece) == 'P') {
                        int df = Math.abs(to % 8 - from % 8);
                        int dr = to / 8 - from / 8;
                        if (df == 0) {
                            if (target != 0 || (dr != step && (dr != step * 2
                                    || from / 8 != (white ? 1 : 6) || squares[from + 8 * step] != 0)))
                                continue;
                        } else if (df != 1 || dr != step || (target == 0 && to != ep)) continue;
                    } else if (!reaches(from, to)) continue;
                    if (!play(new Move(from, to, ' ', false)).inCheck(white)) return true;
                }
            }
            return false;
        }

        boolean inCheck(boolean who) {
            int king = -1;
            for (int i = 0; i < 64; i++) if (squares[i] == (who ? 'K' : 'k')) { king = i; break; }
            if (king == -1) return true;
            for (int i = 0; i < 64; i++)
                if (squares[i] != 0 && Character.isUpperCase(squares[i]) != who && reaches(i, king)) return true;
            return false;
        }

        boolean reaches(int from, int to) {
            int df = to % 8 - from % 8, dr = to / 8 - from / 8;
            int af = Math.abs(df), ar = Math.abs(dr);
            if (af == 0 && ar == 0) return false;
            char p = squares[from];
            switch (Character.toLowerCase(p)) {
                case 'p': return af == 1 && dr == (Character.isUpperCase(p) ? 1 : -1);
                case 'n': return af * ar == 2;
                case 'k': return af <= 1 && ar <= 1;
                case 'b': if (af != ar) return false; break;
                case 'r': if (af != 0 && ar != 0) return false; break;
                case 'q': if (af != ar && af != 0 && ar != 0) return false; break;
                default: return false;
            }
            int step = Integer.signum(df) + 8 * Integer.signum(dr);
            for (int i = from + step; i != to; i += step) if (squares[i] != 0) return false;
            return true;
        }

        long hash() {
            long h = 0;
            long[] key = PolyglotKeys.KEYS;
            for (int sq = 0; sq < 64; sq++) {
                char p = squares[sq];
                if (p != 0) {
                    int index = PIECES.indexOf(Character.toLowerCase(p)) * 2 + (Character.isUpperCase(p) ? 1 : 0);
                    h ^= key[64 * index + sq];
                }
            }
            for (int bit = 0; bit < 4; bit++) if ((rights & 1 << bit) != 0) h ^= key[768 + bit];
            if (ep >= 0) {
                int prev = ep + (white ? -8 : 8), file = ep % 8;
                char pawn = white ? 'P' : 'p';
                if (file > 0 && squares[prev - 1] == pawn || file < 7 && squares[prev + 1] == pawn)
                    h ^= key[772 + file];
            }
            return white ? h ^ key[780] : h;
        }
    }

    private static int square(String s) { return s.charAt(0) - 'a' + 8 * (s.charAt(1) - '1'); }
    private static int cornerFlag(int square) {
        switch(square) { case 0: return 2; case 7: return 1; case 56: return 8; case 63: return 4; default: return 0; }
    }
}
