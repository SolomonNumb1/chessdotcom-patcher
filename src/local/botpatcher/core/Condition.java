package local.botpatcher.core;

import java.util.Locale;

/**
 * Optional filter attached to an official dialogue event.
 *
 * <p>The game only understands {@code plyLimit}/{@code tier} metadata, so
 * richer conditions (material, phase, cooldowns) are evaluated by the small
 * runtime hook that ships with the {@code bot.add} feature. A condition that
 * is not present never blocks a line.
 */
public final class Condition {
    public static final String OPENING = "opening";
    public static final String MIDDLEGAME = "middlegame";
    public static final String ENDGAME = "endgame";

    /** First and last ply (inclusive) where the line may fire. */
    public Integer minPly;

    public Integer maxPly;
    /** Bot material minus opponent material, in pawns. */
    public Integer minMaterial;

    public Integer maxMaterial;
    /** opening / middlegame / endgame; null means any phase. */
    public String phase;
    /** Fire at most once per game. */
    public boolean once;
    /** Minimum number of plies between two firings; null disables. */
    public Integer cooldown;

    public Condition() {}

    public boolean matches(GameState state) {
        if (minPly != null && state.ply < minPly) return false;
        if (maxPly != null && state.ply > maxPly) return false;
        if (minMaterial != null && state.material < minMaterial) return false;
        if (maxMaterial != null && state.material > maxMaterial) return false;
        return phase == null || phase.equalsIgnoreCase(state.phase);
    }

    public void validate() {
        if (minPly != null && minPly < 0) throw new IllegalArgumentException("minPly");
        if (maxPly != null && maxPly < 0) throw new IllegalArgumentException("maxPly");
        if (minPly != null && maxPly != null && minPly > maxPly)
            throw new IllegalArgumentException("ply range");
        if (minMaterial != null && maxMaterial != null && minMaterial > maxMaterial)
            throw new IllegalArgumentException("material range");
        if (cooldown != null && cooldown < 1) throw new IllegalArgumentException("cooldown");
        if (phase != null) {
            String value = phase.toLowerCase(Locale.ROOT);
            if (!OPENING.equals(value) && !MIDDLEGAME.equals(value) && !ENDGAME.equals(value))
                throw new IllegalArgumentException("phase");
        }
    }
}
