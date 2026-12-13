package local.botpatcher.core;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Minimal game snapshot the conditional rules need. */
public final class GameState {
    /** Half-move counter: 0 before the first move, 1 after white's first move. */
    public int ply;
    /** Bot material minus opponent material, in pawns. */
    public int material;
    /** opening / middlegame / endgame. */
    public String phase = Condition.OPENING;

    private final Set<String> fired = new HashSet<>();
    private final Map<String, Integer> lastFired = new HashMap<>();

    public boolean hasFired(String rule) {
        return fired.contains(rule);
    }

    public Integer lastFired(String rule) {
        return lastFired.get(rule);
    }

    void markFired(String rule) {
        fired.add(rule);
        lastFired.put(rule, ply);
    }
}
