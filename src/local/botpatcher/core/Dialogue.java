package local.botpatcher.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Dialogue for one language: the {@code speech_map}, {@code bot_actions} and
 * {@code triggers_metadata} sections of a {@code .bzp} pack.
 */
public final class Dialogue {
    public static final String COMPUTER = "computer";
    public static final String PLAYER = "player";

    public static final class Trigger {
        public final Integer plyLimit;
        public final Integer tier;

        public Trigger(Integer plyLimit, Integer tier) {
            if (plyLimit != null && plyLimit < 0) throw new IllegalArgumentException("plyLimit");
            if (tier != null && tier < 0) throw new IllegalArgumentException("tier");
            this.plyLimit = plyLimit;
            this.tier = tier;
        }
    }

    public static final class Action {
        public final String name;
        public final String argument;

        public Action(String name, String argument) {
            if (name == null || name.trim().isEmpty()) throw new IllegalArgumentException("action");
            this.name = name;
            this.argument = argument;
        }
    }

    private final TreeMap<String, String> lines = new TreeMap<>();
    private final TreeMap<String, Trigger> triggers = new TreeMap<>();
    private final TreeMap<String, List<Action>> actions = new TreeMap<>();

    public static String key(String side, String event, int variant) {
        String base = baseKey(side, event);
        return variant <= 0 ? base : base + "-" + variant;
    }

    public static String unhingedKey(String side, String event, int variant) {
        if (variant <= 0) throw new IllegalArgumentException("variant");
        return baseKey(side, event) + "-unhinged-" + variant;
    }

    public static String baseKey(String side, String event) {
        if (!COMPUTER.equals(side) && !PLAYER.equals(side)) throw new IllegalArgumentException("side");
        if (event == null || event.trim().isEmpty() || event.length() > 256)
            throw new IllegalArgumentException("event");
        for (int i = 0; i < event.length(); i++) {
            char c = event.charAt(i);
            if (Character.isISOControl(c)) throw new IllegalArgumentException("event");
        }
        return "botchat-" + side + "_" + event;
    }

    public void setLine(String side, String event, int variant, String message) {
        put(key(side, event, variant), message);
    }

    public void setUnhingedLine(String side, String event, int variant, String message) {
        put(unhingedKey(side, event, variant), message);
    }

    public void put(String key, String message) {
        if (key == null || !key.startsWith("botchat-")) throw new IllegalArgumentException("key");
        if (message == null || message.trim().isEmpty() || message.length() > 2000)
            throw new IllegalArgumentException("message");
        for (int i = 0; i < message.length(); i++) {
            char c = message.charAt(i);
            if (Character.isISOControl(c) && c != '\n' && c != '\t')
                throw new IllegalArgumentException("message");
            if (c == 0x202a || c == 0x202b || c == 0x202c || c == 0x202d || c == 0x202e)
                throw new IllegalArgumentException("message");
            if (c >= 0x2066 && c <= 0x2069) throw new IllegalArgumentException("message");
        }
        lines.put(key, message);
    }

    public void remove(String key) {
        lines.remove(key);
    }

    public void setTrigger(String event, Integer plyLimit, Integer tier) {
        if (event == null || event.trim().isEmpty()) throw new IllegalArgumentException("event");
        if (plyLimit == null && tier == null) triggers.remove(event);
        else triggers.put(event, new Trigger(plyLimit, tier));
    }

    public void setAction(String key, String name, String argument) {
        if (key == null || !key.startsWith("botchat-")) throw new IllegalArgumentException("key");
        List<Action> list = actions.get(key);
        if (list == null) {
            list = new ArrayList<>();
            actions.put(key, list);
        }
        list.add(new Action(name, argument));
    }

    public Map<String, String> lines() {
        return lines;
    }

    public Map<String, Trigger> triggers() {
        return triggers;
    }

    public Map<String, List<Action>> actions() {
        return actions;
    }

    public Dialogue copy() {
        Dialogue copy = new Dialogue();
        copy.lines.putAll(lines);
        copy.triggers.putAll(triggers);
        for (Map.Entry<String, List<Action>> entry : actions.entrySet())
            copy.actions.put(entry.getKey(), new ArrayList<>(entry.getValue()));
        return copy;
    }

    public boolean isEmpty() {
        return lines.isEmpty();
    }

    /** Serializes the pack exactly the way the stock {@code .bzp} files do. */
    public String json() {
        StringBuilder out = new StringBuilder(256 + lines.size() * 96);
        out.append("{\"bot_actions\":");
        writeActions(out);
        out.append(",\"speech_map\":");
        writeLines(out);
        out.append(",\"triggers_metadata\":");
        writeTriggers(out);
        return out.append('}').toString();
    }

    private void writeLines(StringBuilder out) {
        out.append('{');
        boolean first = true;
        for (Map.Entry<String, String> entry : lines.entrySet()) {
            if (!first) out.append(',');
            first = false;
            Json.string(out, entry.getKey());
            out.append(':');
            Json.string(out, entry.getValue());
        }
        out.append('}');
    }

    private void writeTriggers(StringBuilder out) {
        out.append('{');
        boolean first = true;
        for (Map.Entry<String, Trigger> entry : triggers.entrySet()) {
            if (!first) out.append(',');
            first = false;
            Json.string(out, entry.getKey());
            out.append(':');
            Map<String, Integer> fields = new LinkedHashMap<>();
            if (entry.getValue().plyLimit != null) fields.put("plyLimit", entry.getValue().plyLimit);
            if (entry.getValue().tier != null) fields.put("tier", entry.getValue().tier);
            out.append('{');
            boolean firstField = true;
            for (Map.Entry<String, Integer> field : fields.entrySet()) {
                if (!firstField) out.append(',');
                firstField = false;
                Json.string(out, field.getKey());
                out.append(':').append(field.getValue());
            }
            out.append('}');
        }
        out.append('}');
    }

    private void writeActions(StringBuilder out) {
        out.append('{');
        boolean first = true;
        for (Map.Entry<String, List<Action>> entry : actions.entrySet()) {
            if (!first) out.append(',');
            first = false;
            Json.string(out, entry.getKey());
            out.append(":[");
            boolean firstAction = true;
            for (Action action : entry.getValue()) {
                if (!firstAction) out.append(',');
                firstAction = false;
                out.append("{\"actionName\":");
                Json.string(out, action.name);
                if (action.argument != null) {
                    out.append(",\"argument\":");
                    Json.string(out, action.argument);
                }
                out.append('}');
            }
            out.append(']');
        }
        out.append('}');
    }
}
