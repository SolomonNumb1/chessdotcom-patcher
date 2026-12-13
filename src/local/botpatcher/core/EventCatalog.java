package local.botpatcher.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The app's own dialogue trigger catalog, generated into {@code events.tsv}.
 *
 * <p>Triggers are data: the editor lists them, and the new-bot builder copies
 * the same {@code triggers_metadata} defaults the real packs ship with.
 */
public final class EventCatalog {
    public static final int MAX_EVENTS = 4096;

    /**
     * Native Bot Chat also takes four-field FEN event IDs. Let authored bots
     * use another exact position without accepting unknown symbolic events.
     */
    public static boolean positionKey(String event) {
        if (event == null || !event.contains("/") || event.length() > 120
                || event.split(" ", -1).length != 4) return false;
        try {
            return BotProfile.normalizeStartFen(event + " 0 1").equals(event + " 0 1");
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    public static final class Event {
        public final String id;
        public final String side;
        public final boolean position;
        /** {@code stock} (shipped in the APK) or {@code overlay} (translation key). */
        public final String source;
        public final Integer plyLimit;
        public final Integer tier;
        public final int variants;
        public final int unhinged;

        Event(
                String id,
                String side,
                boolean position,
                String source,
                Integer plyLimit,
                Integer tier,
                int variants,
                int unhinged) {
            this.id = id;
            this.side = side;
            this.position = position;
            this.source = source;
            this.plyLimit = plyLimit;
            this.tier = tier;
            this.variants = variants;
            this.unhinged = unhinged;
        }

        public boolean isStock() {
            return "stock".equals(source);
        }

        public String key() {
            return Dialogue.baseKey(side, id);
        }

        public Dialogue.Trigger trigger() {
            return plyLimit == null && tier == null ? null : new Dialogue.Trigger(plyLimit, tier);
        }

        public String category() {
            if (position) return "position";
            String id = this.id;
            if (id.startsWith("classification_")) return "classification";
            if (id.startsWith("hint_")) return "hint";
            if (id.startsWith("opening_")) return "opening";
            if (id.startsWith("moves_") || id.equals("first_move") || id.equals("second_move")
                    || id.equals("third_move")) return "move";
            if (id.startsWith("captures") || id.startsWith("capture_")) return "capture";
            if (id.startsWith("castles") || id.startsWith("castling")) return "castling";
            if (id.startsWith("en_passant")) return "special";
            if (id.startsWith("promotes") || id.startsWith("promotion")) return "special";
            if (id.startsWith("win_") || id.contains("checkmate")) return "mate";
            if (id.contains("check")) return "check";
            if (id.startsWith("draw") || id.contains("stalemate")) return "draw";
            if (id.contains("resign") || id.contains("timeout")) return "result";
            if (id.startsWith("idle") || id.startsWith("banter") || id.equals("starts")) return "talk";
            if (id.startsWith("advantage") || id.startsWith("development") || id.startsWith("threat"))
                return "position";
            return "other";
        }

        public String title() {
            if (position) return id;
            String text = id.replace('_', ' ').trim();
            if (text.isEmpty()) return id;
            return Character.toUpperCase(text.charAt(0)) + text.substring(1);
        }
    }

    private final List<Event> events;
    private final Map<String, Event> byKey;

    private EventCatalog(List<Event> events, Map<String, Event> byKey) {
        this.events = Collections.unmodifiableList(events);
        this.byKey = byKey;
    }

    public static EventCatalog parse(InputStream stream) throws IOException {
        BufferedReader reader =
                new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
        List<Event> events = new ArrayList<>();
        Map<String, Event> byKey = new HashMap<>();
        String header = reader.readLine();
        if (header == null || !header.startsWith("event\tside\tkind\t"))
            throw new IOException("events: header");
        String line;
        int number = 0;
        while ((line = reader.readLine()) != null) {
            if (++number > MAX_EVENTS) throw new IOException("events: rows");
            if (line.isEmpty()) continue;
            String[] cells = line.split("\t", -1);
            if (cells.length != 8) throw new IOException("events: columns at " + number);
            String id = cells[0].trim();
            String side = cells[1].trim();
            String kind = cells[2].trim();
            String source = cells[3].trim();
            if (id.isEmpty() || id.length() > 256) throw new IOException("events: id at " + number);
            if (!Dialogue.COMPUTER.equals(side) && !Dialogue.PLAYER.equals(side))
                throw new IOException("events: side at " + number);
            boolean position;
            if ("event".equals(kind)) position = false;
            else if ("position".equals(kind)) position = true;
            else throw new IOException("events: kind at " + number);
            if (!"stock".equals(source) && !"overlay".equals(source))
                throw new IOException("events: source at " + number);
            Integer plyLimit = integer(cells[4], number);
            Integer tier = integer(cells[5], number);
            int variants = count(cells[6], number);
            int unhinged = count(cells[7], number);
            Event event =
                    new Event(id, side, position, source, plyLimit, tier, variants, unhinged);
            String key = side + "\t" + id;
            if (byKey.put(key, event) != null) throw new IOException("events: duplicate " + id);
            events.add(event);
        }
        if (events.isEmpty()) throw new IOException("events: empty");
        return new EventCatalog(events, byKey);
    }

    private static Integer integer(String cell, int line) throws IOException {
        String value = cell.trim();
        if (value.isEmpty()) return null;
        try {
            int parsed = Integer.parseInt(value);
            if (parsed < 0) throw new IOException("events: negative at " + line);
            return parsed;
        } catch (NumberFormatException e) {
            throw new IOException("events: number at " + line, e);
        }
    }

    private static int count(String cell, int line) throws IOException {
        String value = cell.trim();
        if (value.isEmpty()) return 0;
        try {
            int parsed = Integer.parseInt(value);
            if (parsed < 0 || parsed > 1000) throw new IOException("events: count at " + line);
            return parsed;
        } catch (NumberFormatException e) {
            throw new IOException("events: count at " + line, e);
        }
    }

    public List<Event> events() {
        return events;
    }

    public Event find(String side, String id) {
        return byKey.get(side + "\t" + id);
    }

    public int size() {
        return events.size();
    }
}
