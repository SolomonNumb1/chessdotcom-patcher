package local.botpatcher.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Conditional line selection on top of the stock {@code speech_map}.
 *
 * <p>The runtime hook asks {@link #choose} first; a {@code null} answer means
 * "use the normal pack line". Conditions never touch the game's own trigger
 * logic, they only filter which of the bot's lines is eligible.
 */
public final class RuleSet {
    private final Map<String, List<Rule>> byEvent = new HashMap<>();
    private final Set<String> ids = new HashSet<>();

    public void add(Rule rule) {
        if (!ids.add(rule.id)) throw new IllegalArgumentException("duplicate rule " + rule.id);
        String key = rule.side + "\t" + rule.event;
        List<Rule> list = byEvent.get(key);
        if (list == null) {
            list = new ArrayList<>();
            byEvent.put(key, list);
        }
        list.add(rule);
    }

    public String choose(String side, String event, GameState state, Random random) {
        List<Rule> all = byEvent.get(side + "\t" + event);
        if (all == null || all.isEmpty()) return null;
        List<Rule> eligible = new ArrayList<>(all.size());
        for (Rule rule : all) {
            if (rule.condition != null && !rule.condition.matches(state)) continue;
            if (rule.condition != null && rule.condition.once && state.hasFired(rule.id)) continue;
            if (rule.condition != null && rule.condition.cooldown != null) {
                Integer last = state.lastFired(rule.id);
                if (last != null && state.ply - last < rule.condition.cooldown) continue;
            }
            eligible.add(rule);
        }
        if (eligible.isEmpty()) return null;
        Rule rule = eligible.get(random.nextInt(eligible.size()));
        String line = rule.lines.get(random.nextInt(rule.lines.size()));
        state.markFired(rule.id);
        return line;
    }

    public List<Rule> rules() {
        List<Rule> out = new ArrayList<>();
        for (List<Rule> list : byEvent.values()) out.addAll(list);
        return out;
    }

    public int size() {
        return ids.size();
    }
}
