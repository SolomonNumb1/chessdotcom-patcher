package local.botpatcher;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

final class SpeechAssets {
    static final String DIR = "assets/bot-ru-overlay/v1/";
    static final String MANIFEST = DIR + "manifest.tsv";
    private SpeechAssets() {}

    static Map<String, byte[]> select(Map<String, byte[]> assets, Map<String, String> audited,
            Set<String> chosen) throws IOException {
        Map<String, byte[]> matching = new LinkedHashMap<>();
        StringBuilder index = new StringBuilder("BOTRU1\t280171\n");
        for (String id : new TreeSet<>(chosen)) {
            String row = audited.get(id);
            if (row == null) continue;
            String name = DIR + row.substring(row.lastIndexOf('\t') + 1) + ".bzp";
            byte[] data = assets.get(name);
            if (data == null) throw new IOException("adaptive speech assets unavailable");
            matching.put(name, data);
            index.append(row).append('\n');
        }
        if (matching.isEmpty()) throw new IOException("adaptive speech no stock selection");
        matching.put(MANIFEST, index.toString().getBytes(StandardCharsets.US_ASCII));
        return matching;
    }
}
