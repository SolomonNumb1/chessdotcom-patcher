package local.botpatcher;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

public final class FeatureOperationsTest {
    private static final String DIR = FeatureOperations.COACH;
    private static final String STOCK = DIR + "stock-ru/Levy_coach.bzp";
    private static final String PROFILE = DIR + "profiles.json";
    private static final byte[] A = {1}, B = {2};

    private interface Step { void run() throws Exception; }
    private static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    private static void rejected(Step step) throws Exception {
        try { step.run(); } catch (IOException expected) { return; }
        throw new AssertionError("accepted invalid feature output");
    }

    public static void main(String[] args) throws Exception {
        Map<String, byte[]> selected = new LinkedHashMap<>();
        selected.put(SpeechAssets.DIR + "a.bzp", A);
        selected.put(SpeechAssets.MANIFEST, B);
        Map<String, byte[]> dex = new LinkedHashMap<>();
        dex.put("classes.dex", A);
        rejected(() -> FeatureOperations.speech(selected, dex));
        dex.put("classes16.dex", B);
        Map<String, byte[]> speech = FeatureOperations.speech(selected, dex);
        check(selected.size() == 2 && speech.size() == 4);
        dex.put("classes01.dex", A);
        rejected(() -> FeatureOperations.speech(selected, dex));
        dex.remove("classes01.dex");
        dex.put("classes2.dex", new byte[0]);
        rejected(() -> FeatureOperations.speech(selected, dex));
        dex.put("classes2.dex", A);
        check(FeatureOperations.speech(selected, dex).size() == 5);

        Map<String, byte[]> files = new LinkedHashMap<>(speech);
        check(!FeatureOperations.transform(files, false, m -> { m.clear(); return false; }));
        check(!FeatureOperations.transform(files, true, m -> {
            m.put("classes.dex", B);
            throw new FeatureOperations.UnsupportedLayout("unknown shape");
        }));
        rejected(() -> FeatureOperations.transform(files, false, m -> {
            FeatureOperations.UnsupportedLayout error =
                    new FeatureOperations.UnsupportedLayout("ambiguous");
            error.addSuppressed(new IOException("close"));
            throw error;
        }));
        rejected(() -> FeatureOperations.transform(files, true, m -> {
            m.put("classes.dex", B);
            throw new IOException("hash mismatch");
        }));
        rejected(() -> FeatureOperations.transform(files, false, m -> {
            m.put("classes.dex", B);
            m.put(STOCK, A);
            return true;
        }));
        rejected(() -> FeatureOperations.transform(files, false, m -> true));
        rejected(() -> FeatureOperations.transform(files, true, m -> {
            m.remove(SpeechAssets.MANIFEST);
            m.put("classes.dex", B);
            return true;
        }));
        check(files.equals(speech));
        check(FeatureOperations.transform(files, true, m -> {
            m.put("classes.dex", B);
            m.put("classes17.dex", A);
            m.put(STOCK, B);
            return true;
        }));
        check(new ArrayList<>(files.keySet()).equals(Arrays.asList(SpeechAssets.DIR + "a.bzp",
                SpeechAssets.MANIFEST, "classes.dex", "classes16.dex", "classes17.dex", STOCK)));
        check(speech.get("classes.dex") == A && files.get("classes.dex") == B);
        rejected(() -> FeatureOperations.transform(files, true, m -> {
            m.put("classes.dex", A);
            m.put(STOCK, A);
            return true;
        }));
        check(files.get("classes.dex") == B && files.get(STOCK) == B);
        check(FeatureOperations.transform(files, false, m -> {
            check(m.get("classes.dex") == B);
            m.put("classes.dex", A);
            return true;
        }));

        Map<String, byte[]> bases = new LinkedHashMap<>(), profiles = new LinkedHashMap<>();
        bases.put(DIR + "custom-base/en.bzp", A);
        bases.put(DIR + "custom-base/ru.bzp", B);
        profiles.put(DIR + "custom/captain/hello.webp", A);
        profiles.put(DIR + "voice/test.ogg", B);
        profiles.put(PROFILE, A);
        Map<String, byte[]> russian = new LinkedHashMap<>(files);
        FeatureOperations.profiles(russian, bases, profiles, true);
        check(russian.get(STOCK) == B && russian.get(PROFILE) == A);
        files.put(PROFILE, B);
        rejected(() -> FeatureOperations.profiles(files, bases, profiles, false));
        check(files.get(PROFILE) == B && files.get(STOCK) == B && files.size() == 7);
        files.remove(PROFILE);
        FeatureOperations.profiles(files, bases, profiles, false);
        check(!files.containsKey(STOCK) && files.get(PROFILE) == A && files.size() == 10);
        rejected(() -> FeatureOperations.profiles(new LinkedHashMap<>(), bases, profiles, true));
        System.out.println("FeatureOperationsTest OK");
    }
}
