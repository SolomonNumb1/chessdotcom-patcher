package local.botpatcher;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class SpeechAssetsTest {
    public static void main(String[] args) throws Exception {
        Map<String, byte[]> files = new HashMap<>();
        files.put(SpeechAssets.DIR + "a.bzp", new byte[]{1});
        files.put(SpeechAssets.DIR + "b.bzp", new byte[]{2});
        files.put("classes12.dex", new byte[]{3});
        files.put("assets/retired-bots/v1/sample/ru.bzp", new byte[]{4});
        Map<String, String> audited = new HashMap<>();
        audited.put("current", "current\toriginal\ta");
        audited.put("not-selected", "not-selected\toriginal\tb");
        Set<String> chosen = new HashSet<>(Arrays.asList("current", "MittensBot"));
        Map<String, byte[]> patch = SpeechAssets.select(files, audited, chosen);
        if (!patch.keySet().equals(new HashSet<>(Arrays.asList(
                    SpeechAssets.MANIFEST, SpeechAssets.DIR + "a.bzp"))))
            throw new AssertionError("unexpected resources");
        String index = new String(patch.get(SpeechAssets.MANIFEST), StandardCharsets.US_ASCII);
        if (!index.equals("BOTRU1\t280171\ncurrent\toriginal\ta\n"))
            throw new AssertionError("overlay entries differ");
        for (Set<String> invalid : Arrays.asList(Collections.<String>emptySet(), Collections.singleton("MittensBot"))) {
            try {
                SpeechAssets.select(files, audited, invalid);
                throw new AssertionError("untranslated selection accepted");
            } catch (IOException expected) {}
        }
        System.out.println("Speech-only fallback includes selected current dialogue, not retired bots or old code.");
    }
}
