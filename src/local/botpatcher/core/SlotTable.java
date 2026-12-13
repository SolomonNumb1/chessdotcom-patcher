package local.botpatcher.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Overlay slot table shipped with the patcher ({@code retired-slots.tsv}).
 *
 * <p>Each row is one placeholder the game overlay knows about. A custom bot is
 * written into a slot's asset folder and the slot's uuid and four SHA-256
 * values are rewritten in the overlay DEX, which is why both strings must stay
 * the same length. The table is plain data: a new game build only needs a new
 * table, not new patcher code.
 */
public final class SlotTable {
    private static final Pattern FOLDER = Pattern.compile("[a-z0-9][a-z0-9-]{0,63}");
    private static final Pattern SLUG = Pattern.compile("[a-z0-9][a-z0-9-]{0,79}");
    private static final Pattern UUID =
            Pattern.compile("[a-f0-9]{8}(?:-[a-f0-9]{4}){3}-[a-f0-9]{12}");
    private static final Pattern HASH = Pattern.compile("[a-f0-9]{64}");
    private static final String HEADER =
            "folder\tslug\tuuid\tusername\ten_bzp\tru_bzp\ten_pb\tru_pb";

    public static final class Slot {
        public final String folder, slug, uuid, username;
        public final String enBzp, ruBzp, enPb, ruPb;

        Slot(String folder, String slug, String uuid, String username,
                String enBzp, String ruBzp, String enPb, String ruPb) {
            this.folder = folder;
            this.slug = slug;
            this.uuid = uuid;
            this.username = username;
            this.enBzp = enBzp;
            this.ruBzp = ruBzp;
            this.enPb = enPb;
            this.ruPb = ruPb;
        }
    }

    private final List<Slot> slots;

    private SlotTable(List<Slot> slots) {
        this.slots = Collections.unmodifiableList(slots);
    }

    public static SlotTable parse(InputStream stream) throws IOException {
        if (stream == null) throw new IOException("slots: stream");
        BufferedReader reader =
                new BufferedReader(new InputStreamReader(stream, StandardCharsets.US_ASCII));
        List<Slot> slots = new ArrayList<>();
        Set<String> folders = new HashSet<>(), slugs = new HashSet<>(), uuids = new HashSet<>();
        String header = reader.readLine();
        if (header == null || !HEADER.equals(header)) throw new IOException("slots: header");
        String line;
        int number = 0;
        while ((line = reader.readLine()) != null) {
            if (line.isEmpty()) continue;
            if (++number > 64) throw new IOException("slots: rows");
            String[] cells = line.split("\t", -1);
            if (cells.length != 8) throw new IOException("slots: columns at " + number);
            String folder = cells[0], slug = cells[1], uuid = cells[2], username = cells[3];
            if (!FOLDER.matcher(folder).matches()
                    || !SLUG.matcher(slug).matches()
                    || !UUID.matcher(uuid).matches()
                    || username.isEmpty()
                    || username.length() > 64)
                throw new IOException("slots: id at " + number);
            for (int i = 0; i < username.length(); i++)
                if (Character.isISOControl(username.charAt(i)))
                    throw new IOException("slots: username at " + number);
            for (int i = 4; i < 8; i++)
                if (!HASH.matcher(cells[i]).matches())
                    throw new IOException("slots: hash at " + number);
            if (!folders.add(folder) || !slugs.add(slug) || !uuids.add(uuid))
                throw new IOException("slots: duplicate at " + number);
            slots.add(
                    new Slot(
                            folder,
                            slug,
                            uuid,
                            username,
                            cells[4].toLowerCase(Locale.ROOT),
                            cells[5].toLowerCase(Locale.ROOT),
                            cells[6].toLowerCase(Locale.ROOT),
                            cells[7].toLowerCase(Locale.ROOT)));
        }
        if (slots.isEmpty()) throw new IOException("slots: empty");
        return new SlotTable(slots);
    }

    public List<Slot> slots() {
        return slots;
    }

    public int size() {
        return slots.size();
    }
}
