package local.botpatcher;

import java.io.*;
import java.util.*;
import java.util.zip.ZipFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.*;
import java.security.cert.X509Certificate;

public final class AdaptiveRepackTest {
    private static byte[] read(ZipFile zip, String name) throws IOException {
        var entry = zip.getEntry(name);
        if (entry == null) throw new IOException("missing: " + name);
        try (InputStream is = zip.getInputStream(entry)) {
            return is.readAllBytes();
        }
    }

    public static void main(String[] args) throws Exception {
        File original = new File(args[0]), output = new File(args[4]);
        char[] pass = Files.readString(new File(args[3]).toPath()).trim().toCharArray();
        KeyStore key = KeyStore.getInstance("PKCS12");
        try (InputStream is = new FileInputStream(args[2])) {
            key.load(is, pass);
        }
        String alias = key.aliases().nextElement();
        PrivateKey privateKey = (PrivateKey) key.getKey(alias, pass);
        X509Certificate cert = (X509Certificate) key.getCertificate(alias);
        String[] names = {"com.chess.apk", "config.arm64_v8a.apk", "config.xxhdpi.apk"};

        File base = new File(original, names[0]);
        Map<String, byte[]> translated = new HashMap<>();
        Map<String, String> stock = new HashMap<>();
        byte[] helper;
        try (ZipFile payload = new ZipFile(args[1])) {
            for (String line : new String(read(payload, SpeechAssets.MANIFEST),
                                         StandardCharsets.US_ASCII).split("\n")) {
                if (line.startsWith("Pepe-BOT\t")) {
                    stock.put("Pepe-BOT", line);
                    String asset = SpeechAssets.DIR + line.substring(line.lastIndexOf('\t') + 1) + ".bzp";
                    translated.put(asset, read(payload, asset));
                }
            }
            if (stock.isEmpty()) throw new AssertionError("sample bot not found");
            helper = read(payload, "classes12.dex");
        }
        Map<String, byte[]> changes = SpeechAssets.select(translated, stock, Set.of("Pepe-BOT", "MittensBot"));
        changes.putAll(SpeechTransform.transform(base, output, helper));
        for (int i = 0; i < names.length; i++) {
            ApkRepacker.create(new File(original, names[i]), new File(output, "temp-" + i + ".apk"),
                    new File(output, names[i]), i == 0 ? changes : Collections.emptyMap(),
                    privateKey, cert);
        }
        try (ZipFile zip = new ZipFile(new File(output, names[0]))) {
            String result = new String(read(zip, SpeechAssets.MANIFEST), StandardCharsets.US_ASCII);
            if (!result.equals("BOTRU1\t280171\n" + stock.get("Pepe-BOT") + "\n"))
                throw new AssertionError("selected dialogue was not preserved");
            if (zip.getEntry("assets/patcher-selection/v1/retired.tsv") != null)
                throw new AssertionError("full-mode assets leaked into fallback");
        }
        System.out.println("Repacked exactly three splits with selected stock dialogue only from " + original);
    }
}
