package local.retired;

import java.util.List;

import com.chess.chessboard.compengine.MoveConverterKt;
import com.chess.chessboard.history.g;
import com.chess.chessboard.variants.e;
import com.chess.chessboard.variants.standard.StandardPosition;
import com.chess.compengine.Personality;
import com.chess.features.versusbots.Bot;
import com.chess.features.versusbots.ChessEngineSettings;

public final class AngryDuo {
    private static final String USERNAME = "local-retired-duolingo-duo-01";
    private static final String STARTING_POSITION =
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - ";
    private static final int ANGRY_LEVEL = 17;
    private static final String[][] OPENINGS = {
        {"c2c4"},
        {"b2b4"},
        {"f2f4"},
        {"d2d4", "f7f5"},
        {"e2e4", "e7e6"},
        {"e2e4", "e7e5", "f1b5"},
        {"e2e4", "e7e5", "g1f3", "g8f6"},
        {"e2e4", "e7e5", "g1f3", "b8c6", "f1b5"},
        {"e2e4", "e7e5", "g1f3", "b8c6", "f1c4"}
    };

    private AngryDuo() {}

    public static ChessEngineSettings select(Bot bot, e position, ChessEngineSettings current) {
        if (!USERNAME.equals(bot.d()) || !(position instanceof StandardPosition)) {
            return current;
        }
        List<g> history = position.i();
        if (history.isEmpty() || !history.get(0).a.p().startsWith(STARTING_POSITION)) {
            return current;
        }

        String[] played = new String[Math.min(5, history.size())];
        for (int i = 0; i < played.length; i++) {
            played[i] = MoveConverterKt.a(history.get(i));
        }
        for (String[] opening : OPENINGS) {
            if (startsWith(played, opening)) {
                Integer level = current.b == null ? null : Integer.valueOf(ANGRY_LEVEL);
                return new ChessEngineSettings(ANGRY_LEVEL, current.g, Personality.AGGRESSIVE,
                        level, current.d, current.e, current.f);
            }
        }
        return current;
    }

    private static boolean startsWith(String[] moves, String[] opening) {
        if (moves.length < opening.length) {
            return false;
        }
        for (int i = 0; i < opening.length; i++) {
            if (!opening[i].equals(moves[i])) {
                return false;
            }
        }
        return true;
    }
}
