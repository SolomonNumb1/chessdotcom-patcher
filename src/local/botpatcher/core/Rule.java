package local.botpatcher.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** One conditional line group for an official dialogue event. */
public final class Rule {
    public final String id;
    public final String side;
    public final String event;
    public final List<String> lines;
    public final Condition condition;

    public Rule(String id, String side, String event, List<String> lines, Condition condition) {
        if (id == null || id.trim().isEmpty() || id.length() > 128)
            throw new IllegalArgumentException("rule id");
        Dialogue.baseKey(side, event);
        if (lines == null || lines.isEmpty() || lines.size() > 32)
            throw new IllegalArgumentException("lines");
        List<String> copy = new ArrayList<>(lines.size());
        for (String line : lines) {
            if (line == null || line.trim().isEmpty() || line.length() > 2000)
                throw new IllegalArgumentException("line");
            for (int i = 0; i < line.length(); i++) {
                char c = line.charAt(i);
                if (Character.isISOControl(c) && c != '\n' && c != '\t')
                    throw new IllegalArgumentException("line");
                if (c == 0x202a || c == 0x202b || c == 0x202c || c == 0x202d || c == 0x202e)
                    throw new IllegalArgumentException("line");
                if (c >= 0x2066 && c <= 0x2069) throw new IllegalArgumentException("line");
            }
            copy.add(line);
        }
        if (condition != null) condition.validate();
        this.id = id;
        this.side = side;
        this.event = event;
        this.lines = Collections.unmodifiableList(copy);
        this.condition = condition;
    }
}
