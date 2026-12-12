package local.botpatcher;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.util.*;
import java.util.zip.*;

public final class BetaRepackTest {
    private static final String[] SPLITS = {"com.chess", "config.arm64_v8a", "config.xxhdpi"};
    private static final String SPEECH = "assets/bot-ru-overlay/v1/manifest.tsv";
    private static final String BASE_MASK = "assets/patcher-selection/v1/retired.tsv";
    private static final String RU_MASK = "assets/patcher-selection/v1/retired-ru.tsv";
    private static final String MITTENS = "7e6879c6-53af-40bc-8348-78a7c3d13b1d";
    private static final String STOCK_SHA = "aa8c9ff93efbdc4226a113e49fc9645b2c02092a314305da2d76be6cdf8abfc3";

    private static String hash(ZipFile zip, ZipEntry e) throws Exception {
        return ApkRepacker.digest(zip.getInputStream(e));
    }

    private static byte[] read(ZipFile zip, ZipEntry e) throws IOException {
        try (InputStream is = zip.getInputStream(e)) {
            return is.readAllBytes();
        }
    }

    private static void must(boolean condition, String reason) {
        if (!condition) throw new AssertionError(reason);
    }

    private static void verifyUnrelated(File before, File after, Map<String, byte[]> replacements)
            throws Exception {
        try (ZipFile stock = new ZipFile(before); ZipFile patched = new ZipFile(after)) {
            int kept = 0;
            for (ZipEntry e : Collections.list(stock.entries())) {
                String name = e.getName();
                if (!ApkRepacker.carry(name)) continue;
                ZipEntry got = patched.getEntry(name);
                must(got != null, "removed member " + name);
                if (replacements.containsKey(name))
                    must(hash(patched, got).equals(ApkRepacker.digest(replacements.get(name))),
                        "missing replacement " + name);
                else {
                    must(e.getMethod() == got.getMethod() && e.getSize() == got.getSize()
                            && hash(stock, e).equals(hash(patched, got)), "changed stock member " + name);
                    kept++;
                }
            }
            System.out.println("Preserved " + kept + " original ZIP entries in " + after.getName());
        }
    }

    public static void main(String[] args) throws Exception {
        File root = new File(args[0]), output = new File(args[5]);
        File[] sources = Arrays.stream(SPLITS).map(n -> new File(root, n + "-280179.apk")).toArray(File[]::new);
        must(BetaProfile.matches(280179, sources), "unverified beta");
        for (File f : sources) {
            var v = new com.android.apksig.ApkVerifier.Builder(f).setMinCheckedPlatformVersion(28).build().verify();
            must(v.isVerified() && v.getSignerCertificates().size() == 1
              && ApkRepacker.digest(v.getSignerCertificates().get(0).getEncoded()).equals(STOCK_SHA), "bad stock cert");
        }
        var changes = BetaProfile.replacements(new FileInputStream(args[1]));
        try (ZipFile shared = new ZipFile(args[2])) {
            for (ZipEntry e : Collections.list(shared.entries()))
                if (e.getName().startsWith("assets/")) changes.put(e.getName(), read(shared, e));
        }
        String choice = Arrays.stream(new String(changes.get(SPEECH), StandardCharsets.US_ASCII).split("\n"))
                .filter(s -> s.startsWith("Pepe-BOT\t")).findFirst().orElseThrow();
        changes.put(SPEECH, ("BOTRU1\t280171\n" + choice + "\n").getBytes(StandardCharsets.US_ASCII));
        for (String mask : List.of(BASE_MASK, RU_MASK))
            changes.put(mask, ("BOTSEL1\t280171\n" + MITTENS + "\n").getBytes(StandardCharsets.US_ASCII));

        char[] pass = Files.readString(new File(args[4]).toPath()).trim().toCharArray();
        KeyStore ks = KeyStore.getInstance("PKCS12");
        try (var in = new FileInputStream(args[3])) { ks.load(in, pass); }
        String alias = ks.aliases().nextElement();
        PrivateKey k = (PrivateKey) ks.getKey(alias, pass);
        X509Certificate cert = (X509Certificate) ks.getCertificate(alias);
        for (int i = 0; i < sources.length; i++) {
            File dest = new File(output, SPLITS[i] + ".apk");
            var data = i == 0 ? changes : Collections.<String, byte[]>emptyMap();
            ApkRepacker.create(sources[i], new File(output, "temp-" + i + ".apk"), dest, data, k, cert);
            verifyUnrelated(sources[i], dest, data);
        }
        System.out.println("Exact 280179: rebuilt three splits with scoped local and translation masks.");
    }
}
