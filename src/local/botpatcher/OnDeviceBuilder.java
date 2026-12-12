package local.botpatcher;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.cert.X509Certificate;
import java.security.spec.ECGenParameterSpec;
import java.util.*;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.json.JSONObject;

final class OnDeviceBuilder {
    static final String VENDOR = "aa8c9ff93efbdc4226a113e49fc9645b2c02092a314305da2d76be6cdf8abfc3";
    static final String TARGET = "com.chess";
    static final String[] SPLITS = {"com.chess.apk", "config.arm64_v8a.apk", "config.xxhdpi.apk"};
    static final String[] STOCK = {
        "0f025c7864713781025493355e8e8ea492eed44fa5f4aea57cd07dd47559aecb",
        "9c0b7a56e23e243570b70d8964c3486ffab8b5803f086c90d26debfc2f12b612",
        "257e4d7bf6e263f682d4503f87dd1994302b0cb0d1df5068ad43fdf497c18648"
    };
    private static final long VERSION = 280171;
    private static final long LIMIT = 250_000_000L;
    private static final String ALIAS = "LocalBotPatcherV1";
    private static final String SPEECH = "assets/bot-ru-overlay/v1/manifest.tsv";
    private static final String MASK = "assets/patcher-selection/v1/retired.tsv";
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]{0,80}");
    private static final Pattern HEX = Pattern.compile("[a-f0-9]{64}");
    private static final Pattern UUID =
            Pattern.compile("[a-f0-9]{8}(?:-[a-f0-9]{4}){3}-[a-f0-9]{12}");
    private static final Pattern PAYLOAD =
            Pattern.compile(
                    "classes(?:2|4|5|10|11|12|13|14|15)[.]dex|assets/retired-bots/v1/[a-z0-9-]+/(?:en|ru)[.](?:bzp|pb)|assets/bot-ru-overlay/v1/(?:manifest[.]tsv|[a-f0-9]{64}[.]bzp)|assets/bots_avatars/(?:Mittens-local-ru|local-fan-[a-z-]+|local-retired-[a-z0-9-]+)[.]png");

    interface Progress {
        void step(int n);
    }

    static final class Prepared {
        final long version, installedStamp;
        final File dir;
        final File[] files;
        final String signer;
        final String[] hashes;
        final boolean speechOnly, beta;
        final int translated;

        Prepared(File dir, File[] files, String signer, String[] hashes, long version,
                long installedStamp, boolean speechOnly, boolean beta, int translated) {
            this.version = version;
            this.installedStamp = installedStamp;
            this.speechOnly = speechOnly;
            this.beta = beta;
            this.translated = translated;
            this.dir = dir;
            this.files = files;
            this.signer = signer;
            this.hashes = hashes;
        }
    }

    private final Context app;

    OnDeviceBuilder(Context c) {
        app = c.getApplicationContext();
    }

    static String installedSigner(PackageInfo x) throws Exception {
        Signature[] cert = x.signingInfo == null ? null : x.signingInfo.getApkContentsSigners();
        return cert != null && cert.length == 1 ? ApkRepacker.digest(cert[0].toByteArray()) : null;
    }

    static PackageInfo installed(Context c) throws Exception {
        try {
            return c.getPackageManager()
                    .getPackageInfo(TARGET, PackageManager.GET_SIGNING_CERTIFICATES);
        } catch (PackageManager.NameNotFoundException ex) {
            return null;
        }
    }

    private static KeyStore localKeys() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (!ks.isKeyEntry(ALIAS)) {
            KeyPairGenerator generator =
                    KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, "AndroidKeyStore");
            generator.initialize(
                    new KeyGenParameterSpec.Builder(
                                    ALIAS,
                                    KeyProperties.PURPOSE_SIGN | KeyProperties.PURPOSE_VERIFY)
                            .setAlgorithmParameterSpec(new ECGenParameterSpec("secp256r1"))
                            .setDigests(KeyProperties.DIGEST_SHA256, KeyProperties.DIGEST_SHA512)
                            .setUserAuthenticationRequired(false)
                            .build());
            generator.generateKeyPair();
        }
        return ks;
    }

    static String knownSigner() {
        try {
            KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
            ks.load(null);
            java.security.cert.Certificate c = ks.getCertificate(ALIAS);
            return c == null ? null : ApkRepacker.digest(c.getEncoded());
        } catch (Exception | LinkageError ignored) {
            return null;
        }
    }

    static boolean hasBackup(Context c) {
        File[] f = filesIn(new File(c.getFilesDir(), "stock-280171"));
        for (File d : f) if (!d.isFile()) return false;
        return true;
    }

    private static File[] filesIn(File folder) {
        File[] files = new File[SPLITS.length];
        for (int i = 0; i < files.length; i++) files[i] = new File(folder, SPLITS[i]);
        return files;
    }

    private static boolean verifiedStock(File[] files) throws Exception {
        for (int i = 0; i < files.length; i++)
            if (!files[i].isFile()
                    || files[i].length() > LIMIT
                    || !STOCK[i].equals(ApkRepacker.digest(files[i]))) return false;
        return true;
    }

    private static File identifySplit(PackageInfo pkg, String name) throws IOException {
        ApplicationInfo app = pkg.applicationInfo;
        if (pkg.splitNames != null
                && app.splitSourceDirs != null
                && pkg.splitNames.length == app.splitSourceDirs.length)
            for (int i = 0; i < pkg.splitNames.length; i++)
                if (name.equals(pkg.splitNames[i])) return new File(app.splitSourceDirs[i]);
        throw new IOException("stock split unavailable");
    }

    private static void copyExact(File from, File to, String hash) throws Exception {
        if (!from.isFile() || from.length() <= 0 || from.length() > LIMIT)
            throw new IOException("stock size");
        File temp = File.createTempFile("captured-", ".apk", to.getParentFile());
        try {
            try (InputStream s = new FileInputStream(from);
                    OutputStream d = new FileOutputStream(temp)) {
                byte[] b = new byte[65536];
                long bytes = 0;
                for (int n; (n = s.read(b)) != -1; ) {
                    if (n == 0 || bytes > LIMIT - n) throw new IOException("stock size");
                    d.write(b, 0, n);
                    bytes += n;
                }
            }
            if (!hash.equals(ApkRepacker.digest(temp)))
                throw new IOException("unknown stock package fingerprint");
            if (to.exists() && !to.delete()) throw new IOException("cache update");
            if (!temp.renameTo(to)) throw new IOException("cache move");
        } finally {
            if (temp.exists()) temp.delete();
        }
    }

    static void verifyVendor(File[] files) throws Exception {
        if (files.length != SPLITS.length) throw new IOException("stock split unavailable");
        for (File f : files) {
            if (!f.isFile() || f.length() <= 0 || f.length() > LIMIT)
                throw new IOException("stock split unavailable");
            com.android.apksig.ApkVerifier.Result verified =
                    new com.android.apksig.ApkVerifier.Builder(f)
                            .setMinCheckedPlatformVersion(28).build().verify();
            java.util.List<X509Certificate> identities = verified.getSignerCertificates();
            if (!verified.isVerified()
                    || !(verified.isVerifiedUsingV2Scheme() || verified.isVerifiedUsingV3Scheme())
                    || identities.size() != 1
                    || !VENDOR.equals(ApkRepacker.digest(identities.get(0).getEncoded())))
                throw new IOException("unexpected signature");
        }
    }

    private static boolean sameProfile(File[] files, long version) throws Exception {
        for (int i = 0; i < files.length; i++) {
            try {
                ForwardProfile.sameContents(files[i], version, i);
            } catch (IOException mismatch) {
                return false;
            }
        }
        return true;
    }

    private static void writeReceipt(File where, File[] files) throws Exception {
        File tmp = File.createTempFile("verified-", ".tmp", where.getParentFile());
        try {
            StringBuilder rows = new StringBuilder("STOCK1\n");
            for (File f : files) rows.append(ApkRepacker.digest(f)).append('\n');
            java.nio.file.Files.write(tmp.toPath(), rows.toString().getBytes(StandardCharsets.US_ASCII));
            java.nio.file.Files.move(tmp.toPath(), where.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } finally {
            if (tmp.exists()) tmp.delete();
        }
    }

    private static boolean matchesReceipt(File where, File[] files) throws Exception {
        if (!where.isFile() || where.length() > 256) return false;
        String content = new String(java.nio.file.Files.readAllBytes(where.toPath()),
                StandardCharsets.US_ASCII);
        String[] rows = content.split("\n", -1);
        if (rows.length != files.length + 2 || !rows[0].equals("STOCK1")
                || !rows[rows.length - 1].isEmpty()) return false;
        for (int i = 0; i < files.length; i++)
            if (!HEX.matcher(rows[i + 1]).matches()
                    || !rows[i + 1].equals(ApkRepacker.digest(files[i]))) return false;
        return true;
    }

    private static File[] sources(PackageInfo pi) throws IOException {
        if (pi.applicationInfo == null || pi.splitNames == null || pi.splitNames.length != 2)
            throw new IOException("stock split layout changed");
        return new File[]{ new File(pi.applicationInfo.sourceDir),
                identifySplit(pi, "config.arm64_v8a"), identifySplit(pi, "config.xxhdpi") };
    }

    private static final class Baseline {
        final File[] files;
        final boolean speechOnly, beta;

        Baseline(File[] files, boolean speechOnly, boolean beta) {
            this.files = files;
            this.speechOnly = speechOnly;
            this.beta = beta;
        }
    }

    private Baseline selectProfile(File[] files, long version) throws Exception {
        if (version >= BetaProfile.VERSION) {
            String[] assets = app.getAssets().list("");
            boolean embedded = assets != null && Arrays.asList(assets).contains(BetaProfile.ASSET);
            if (embedded) {
                if (BetaProfile.matches(version, files)) return new Baseline(files, false, true);
                try {
                    for (int i = 0; i < files.length; i++) ForwardProfile.sameBetaContents(files[i], version, i);
                    return new Baseline(files, false, true);
                } catch (IOException mismatch) {
                }
            }
            if (version == BetaProfile.VERSION) return new Baseline(files, true, false);
        }
        return new Baseline(files, !sameProfile(files, version), false);
    }

    private Baseline baseline(String signer, PackageInfo pi, long version) throws Exception {
        if (version != VERSION && !Compatibility.canCheckSpeech(version))
            throw new IOException("unsupported build");
        if (pi == null || pi.getLongVersionCode() != version)
            throw new IOException("stock split unavailable");
        String current = installedSigner(pi);
        if (!VENDOR.equals(current) && !signer.equals(current))
            throw new IOException("unexpected signature");
        File root = new File(app.getFilesDir(), "stock-" + version);
        File[] dst = filesIn(root);
        File receipt = new File(root, "verified-stock.tsv");
        if (signer.equals(current)) {
            if (version == VERSION) {
                if (!verifiedStock(dst)) throw new IOException("clean 280171 needed");
                return new Baseline(dst, false, false);
            }
            verifyVendor(dst);
            Baseline selectedProfile = selectProfile(dst, version);
            if (selectedProfile.speechOnly && !matchesReceipt(receipt, dst))
                throw new IOException("stock split receipt unavailable");
            return selectedProfile;
        }

        File[] src = sources(pi);
        if (version == VERSION) {
            if (!verifiedStock(src)) throw new IOException("unknown stock package fingerprint");
            if (verifiedStock(dst)) return new Baseline(dst, false, false);
        } else {
            verifyVendor(src);
        }

        if (!root.isDirectory() && !root.mkdirs()) throw new IOException("cache");
        for (int i = 0; i < dst.length; i++) {
            String digest = version == VERSION ? STOCK[i] : ApkRepacker.digest(src[i]);
            if (!dst[i].isFile() || !digest.equals(ApkRepacker.digest(dst[i])))
                copyExact(src[i], dst[i], digest);
        }
        if (version == VERSION) {
            if (!verifiedStock(dst)) throw new IOException("stock cache incomplete");
            return new Baseline(dst, false, false);
        }
        verifyVendor(dst);
        PackageInfo archive = app.getPackageManager()
                .getPackageArchiveInfo(dst[0].getAbsolutePath(), PackageManager.GET_SIGNING_CERTIFICATES);
        if (archive == null || !TARGET.equals(archive.packageName)
                || archive.getLongVersionCode() != version || !VENDOR.equals(installedSigner(archive)))
            throw new IOException("stock split identity");
        PackageInfo still = installed(app);
        if (still == null || still.getLongVersionCode() != version
                || still.lastUpdateTime != pi.lastUpdateTime || !VENDOR.equals(installedSigner(still)))
            throw new IOException("stock split changed");
        writeReceipt(receipt, dst);
        return selectProfile(dst, version);
    }

    private static byte[] read(InputStream is, int max) throws IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] b = new byte[32768];
        for (int n; (n = is.read(b)) != -1; ) {
            if (n == 0 || o.size() > max - n) throw new IOException("package entry too large");
            o.write(b, 0, n);
        }
        return o.toByteArray();
    }

    private Map<String, byte[]> assets(Set<String> local, Set<String> translations,
                Baseline baseline, File temporary)
            throws Exception {
        Map<String, byte[]> data = new LinkedHashMap<>();
        Set<String> entries = new HashSet<>();
        try (ZipInputStream zip = new ZipInputStream(app.getAssets().open("patch-payload.zip"))) {
            ZipEntry manifest = zip.getNextEntry();
            if (manifest == null
                    || manifest.isDirectory()
                    || !"bundle-manifest.json".equals(manifest.getName()))
                throw new IOException("manifest missing");
            JSONObject expected =
                    new JSONObject(new String(read(zip, 96_000), StandardCharsets.UTF_8));
            zip.closeEntry();
            if (expected.length() < 10 || expected.length() > 500)
                throw new IOException("manifest size");
            long total = 0;
            for (ZipEntry e; (e = zip.getNextEntry()) != null; ) {
                String n = e.getName();
                if (e.isDirectory() || !PAYLOAD.matcher(n).matches() || !entries.add(n))
                    throw new IOException("unapproved entry");
                JSONObject row = expected.getJSONObject(n);
                int size = row.getInt("size");
                if (size <= 0 || size > 17_000_000 || total > 85_000_000L - size)
                    throw new IOException("patch bundle size");
                byte[] bytes = read(zip, size);
                if (bytes.length != size
                        || !ApkRepacker.digest(bytes).equals(row.getString("sha256")))
                    throw new IOException("patch hash");
                total += size;
                if ((!baseline.speechOnly && (!baseline.beta || !n.endsWith(".dex")))
                        || (baseline.speechOnly && (n.equals("classes12.dex") || n.startsWith("assets/bot-ru-overlay/v1/"))))
                    data.put(n, bytes);
                zip.closeEntry();
            }
            if (entries.size() != expected.length() || !entries.contains("classes15.dex"))
                throw new IOException("patch entries");
        }
        if (!data.containsKey(SPEECH)) throw new IOException("speech");
        String[] index = new String(data.get(SPEECH), StandardCharsets.US_ASCII).split("\n");
        if (index.length != 74 || !index[0].equals("BOTRU1\t280171"))
            throw new IOException("speech header");
        Map<String, String> stock = new HashMap<>();
        for (int i = 1; i < index.length; i++) {
            String[] r = index[i].split("\t");
            if (r.length != 3
                    || !ID.matcher(r[0]).matches()
                    || !HEX.matcher(r[1]).matches()
                    || !HEX.matcher(r[2]).matches()
                    || !data.containsKey("assets/bot-ru-overlay/v1/" + r[2] + ".bzp")
                    || stock.put(r[0], index[i]) != null) throw new IOException("speech row");
        }
        JSONObject uuids = new JSONObject(Catalogs.read(app.getAssets().open("local-id-map.json")));
        if (uuids.length() != 30) throw new IOException("local inventory");
        Set<String> enabled = new TreeSet<>(local);
        Set<String> translatedLocal = new TreeSet<>();
        StringBuilder sel = new StringBuilder("BOTRU1\t280171\n");
        for (String id : new TreeSet<>(translations)) {
            if (uuids.has(id)) {
                enabled.add(id);
                translatedLocal.add(id);
                continue;
            }
            String x = stock.get(id);
            if (x == null) throw new IOException("unsupported translation");
            sel.append(x).append('\n');
        }
        if (baseline.speechOnly) {
            Map<String, byte[]> selected = SpeechAssets.select(data, stock, translations);
            byte[] helper = data.get("classes12.dex");
            if (helper == null) throw new IOException("adaptive speech helper unavailable");
            data.clear();
            Map<String, byte[]> dex;
            try {
                dex = SpeechTransform.transform(baseline.files[0], temporary, helper);
            } catch (OutOfMemoryError e) {
                throw new IOException("adaptive speech low memory", e);
            } catch (Exception | LinkageError e) {
                throw new IOException("adaptive speech hooks did not match", e);
            }
            if (dex.size() < 2 || dex.size() > 3) throw new IOException("adaptive speech hooks did not match");
            for (Map.Entry<String, byte[]> e : dex.entrySet()) {
                if (!e.getKey().matches("classes(?:[2-9]|[1-9][0-9])?[.]dex")
                        || e.getValue() == null || e.getValue().length == 0
                        || e.getValue().length > 32_000_000)
                    throw new IOException("adaptive speech hooks did not match");
                selected.put(e.getKey(), e.getValue());
            }
            return selected;
        }
        if (baseline.beta) data.putAll(BetaProfile.replacements(app.getAssets().open(BetaProfile.ASSET)));
        data.put(SPEECH, sel.toString().getBytes(StandardCharsets.US_ASCII));
        StringBuilder languageMask = new StringBuilder("BOTSEL1\t280171\n");
        StringBuilder mask = new StringBuilder("BOTSEL1\t280171\n");
        Set<String> seen = new HashSet<>();
        for (String id : enabled) {
            String uid = uuids.getString(id);
            if (!UUID.matcher(uid).matches() || !seen.add(uid))
                throw new IOException("unsupported local bot");
            mask.append(uid).append('\n');
            if (translatedLocal.contains(id)) languageMask.append(uid).append('\n');
        }
        data.put(MASK, mask.toString().getBytes(StandardCharsets.US_ASCII));
        data.put("assets/patcher-selection/v1/retired-ru.tsv",
                languageMask.toString().getBytes(StandardCharsets.US_ASCII));
        return data;
    }

    Prepared build(Set<String> local, Set<String> translations, Progress callback)
            throws Exception {
        if (Build.VERSION.SDK_INT < 28) throw new IOException("old Android");
        callback.step(1);
        KeyStore ks = localKeys();
        PrivateKey key = (PrivateKey) ks.getKey(ALIAS, null);
        X509Certificate cert = (X509Certificate) ks.getCertificate(ALIAS);
        if (key == null || cert == null) throw new IOException("missing signer");
        byte[] probe = "LocalBotPatcher".getBytes(StandardCharsets.US_ASCII);
        java.security.Signature jca = java.security.Signature.getInstance("SHA256withECDSA");
        jca.initSign(key);
        jca.update(probe);
        byte[] result = jca.sign();
        jca.initVerify(cert.getPublicKey());
        jca.update(probe);
        if (!jca.verify(result)) throw new IOException("signer self-test");
        String signer = ApkRepacker.digest(cert.getEncoded());
        PackageInfo initial = installed(app);
        if (initial == null) throw new IOException("stock split unavailable");
        long version = initial.getLongVersionCode();
        if (app.getFilesDir().getUsableSpace() < 650_000_000L)
            throw new IOException("insufficient free space");
        Baseline stock = baseline(signer, initial, version);
        File tmp =
                java.nio.file.Files.createTempDirectory(app.getFilesDir().toPath(), "own-build-")
                        .toFile();
        boolean ok = false;
        try {
            Map<String, byte[]> assets = assets(local, translations, stock, tmp);
            int translated = new String(assets.get(SPEECH), StandardCharsets.US_ASCII).split("\n").length - 1;
            File[] signed = filesIn(tmp);
            String[] hashes = new String[signed.length];
            for (int i = 0; i < signed.length; i++) {
                callback.step(i + 2);
                ApkRepacker.create(
                        stock.files[i],
                        new File(tmp, "unsigned-" + i + ".apk"),
                        signed[i],
                        i == 0 ? assets : Collections.emptyMap(),
                        key,
                        cert);
                hashes[i] = ApkRepacker.digest(signed[i]);
            }
            PackageInfo base =
                    app.getPackageManager()
                            .getPackageArchiveInfo(
                                    signed[0].getAbsolutePath(),
                                    PackageManager.GET_SIGNING_CERTIFICATES);
            if (base == null
                    || !TARGET.equals(base.packageName)
                    || base.getLongVersionCode() != version
                    || !signer.equals(installedSigner(base)))
                throw new IOException("archive identity");
            ok = true;
            return new Prepared(tmp, signed, signer, hashes, version, initial.lastUpdateTime,
                    stock.speechOnly, stock.beta, translated);
        } finally {
            if (!ok) eraseBuild(tmp);
        }
    }

    static void eraseBuild(File d) {
        if (!d.getName().startsWith("own-build-")) return;
        File[] staged = d.listFiles();
        if (staged != null) for (File f : staged) if (f.isFile()) f.delete();
        d.delete();
    }
}
