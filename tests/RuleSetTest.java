package local.botpatcher.core;

import java.util.Arrays;
import java.util.Random;

public final class RuleSetTest {
    public static void main(String[] args) {
        GameState state = new GameState();
        state.ply = 3;
        state.material = 2;
        state.phase = Condition.MIDDLEGAME;

        Condition once = new Condition();
        once.minPly = 4;
        once.maxPly = 10;
        once.minMaterial = 2;
        once.phase = Condition.MIDDLEGAME;
        once.once = true;
        RuleSet rules = new RuleSet();
        rules.add(new Rule("once", "computer", "captures", Arrays.asList("a", "b"), once));
        Random random = new Random(7);

        eq(null, rules.choose("computer", "captures", state, random), "min ply");
        state.ply = 4;
        state.material = 1;
        eq(null, rules.choose("computer", "captures", state, random), "material");
        state.material = 2;
        state.phase = Condition.OPENING;
        eq(null, rules.choose("computer", "captures", state, random), "phase");
        state.phase = Condition.MIDDLEGAME;
        check(rules.choose("computer", "captures", state, random) != null, "fires");
        eq(null, rules.choose("computer", "captures", state, random), "once");
        eq(null, rules.choose("player", "captures", state, random), "side");

        GameState cooldownState = new GameState();
        cooldownState.ply = 7;
        cooldownState.material = 0;
        cooldownState.phase = Condition.ENDGAME;
        Condition cooldown = new Condition();
        cooldown.cooldown = 3;
        RuleSet cool = new RuleSet();
        cool.add(new Rule("cool", "player", "captures", Arrays.asList("x"), cooldown));
        check(cool.choose("player", "captures", cooldownState, random) != null, "cooldown first");
        cooldownState.ply = 9;
        eq(null, cool.choose("player", "captures", cooldownState, random), "cooldown waiting");
        cooldownState.ply = 10;
        check(cool.choose("player", "captures", cooldownState, random) != null, "cooldown ready");

        Condition invalid = new Condition();
        invalid.minPly = 5;
        invalid.maxPly = 4;
        rejects(invalid, "ply range");
        invalid = new Condition();
        invalid.phase = "opening";
        invalid.phase = "middle";
        rejects(invalid, "phase");
        invalid = new Condition();
        invalid.cooldown = 0;
        rejects(invalid, "cooldown");

        try {
            rules.add(new Rule("once", "computer", "captures", Arrays.asList("c"), null));
            throw new AssertionError("duplicate rule accepted");
        } catch (IllegalArgumentException expected) {
            // ok
        }
        System.out.println("RuleSetTest OK");
    }

    private static void rejects(Condition condition, String label) {
        try {
            condition.validate();
            throw new AssertionError(label + " accepted");
        } catch (IllegalArgumentException expected) {
            // ok
        }
    }

    private static void eq(Object expected, Object actual, String label) {
        if (expected == null ? actual != null : !expected.equals(actual))
            throw new AssertionError(label + ": " + expected + " != " + actual);
    }

    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }
}
