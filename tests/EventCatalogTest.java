package local.botpatcher.core;

import java.io.FileInputStream;
import java.util.HashSet;
import java.util.Set;

public final class EventCatalogTest {
    public static void main(String[] args) throws Exception {
        EventCatalog catalog;
        try (FileInputStream stream = new FileInputStream("assets/events.tsv")) {
            catalog = EventCatalog.parse(stream);
        }
        eq(593, catalog.size(), "events");

        int events = 0;
        int positions = 0;
        int stock = 0;
        Set<String> keys = new HashSet<>();
        for (EventCatalog.Event event : catalog.events()) {
            if (!keys.add(event.side + "\t" + event.id))
                throw new AssertionError("duplicate " + event.id);
            if (event.position) positions++;
            else events++;
            if (event.isStock()) stock++;
        }
        eq(265, events, "named events");
        eq(328, positions, "position events");
        eq(495, stock, "stock events");
        eq(98, catalog.size() - stock, "overlay events");

        EventCatalog.Event first = catalog.find("computer", "first_move");
        if (first == null) throw new AssertionError("first_move missing");
        check(first.isStock(), "first_move source");
        eq(0, first.tier, "first_move tier");
        eq(0, first.plyLimit, "first_move ply");
        eq(4, first.variants, "first_move variants");

        EventCatalog.Event captures = catalog.find("player", "captures");
        if (captures == null) throw new AssertionError("captures missing");
        eq(8, captures.plyLimit, "captures ply");
        eq("capture", captures.category(), "captures category");

        EventCatalog.Event castles = catalog.find("computer", "castles");
        eq(0, castles.tier, "castles tier");
        eq("castling", castles.category(), "castles category");

        EventCatalog.Event opening = catalog.find("computer", "opening_nf3");
        eq("opening", opening.category(), "opening category");
        eq("Opening nf3", opening.title(), "opening title");

        EventCatalog.Event mate = catalog.find("computer", "win_by_checkmate");
        if (mate == null) throw new AssertionError("mate missing");
        eq("mate", mate.category(), "mate category");

        boolean fen = false;
        for (EventCatalog.Event event : catalog.events()) {
            if (event.position && event.id.contains("/")) {
                fen = true;
                eq("position", event.category(), "position category");
                break;
            }
        }
        check(fen, "fen trigger");
        eq(null, catalog.find("computer", "definitely_not_an_event"), "unknown event");
        System.out.println("EventCatalogTest OK");
    }

    private static void eq(Object expected, Object actual, String label) {
        if (expected == null ? actual != null : !expected.equals(actual))
            throw new AssertionError(label + ": " + expected + " != " + actual);
    }

    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }
}
