package local.botpatcher;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;
import android.net.Uri;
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
import local.botpatcher.core.EventCatalog;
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
    private static final String SPEECH = SpeechAssets.MANIFEST;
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
        final long version;
        final String versionName;
        final File dir;
        final File[] files;
        final String signer;
        final String[] hashes;
        final BotPatchProfile botProfile;
        final boolean coaches;
        final int translated;
        final Set<Omitted> omitted;

        Prepared(File dir, File[] files, String signer, String[] hashes, long version,
                String versionName, BotPatchProfile botProfile, boolean coaches, int translated, Set<Omitted> omitted) {
            this.omitted = Collections.unmodifiableSet(omitted);
            this.version = version;
            this.versionName = versionName;
            this.botProfile = botProfile;
            this.coaches = coaches;
            this.translated = translated;
            this.dir = dir;
            this.files = files;
            this.signer = signer;
            this.hashes = hashes;
        }
    }

    enum Omitted { LOCAL, CUSTOM, SPEECH, COACHES, SETUP, GALLERY }
    private final EnumSet<Omitted> omitted = EnumSet.noneOf(Omitted.class);
    private final Context app;

    OnDeviceBuilder(Context c) {
        app = c.getApplicationContext();
    }

    static String installedSigner(PackageInfo x) throws Exception {
        Signature[] cert = x.signingInfo == null ? null : x.signingInfo.getApkContentsSigners();
        return cert != null && cert.length == 1 ? ApkRepacker.digest(cert[0].toByteArray()) : null;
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

    // Called only after loadSource verifies the vendor and the pinned stock fingerprint.
    private BotPatchProfile selectProfile(File[] files, long version) throws Exception {
        if (version == VERSION) return BotPatchProfile.FULL_280171;
        if (version >= BetaProfile.VERSION) {
            String[] assets = app.getAssets().list("");
            boolean embedded = assets != null && Arrays.asList(assets).contains(BetaProfile.ASSET);
            if (embedded) {
                if (BetaProfile.matches(version, files)) return BotPatchProfile.STATIC_280179;
                if (ForwardProfile.matches(files, version, true)) return BotPatchProfile.STATIC_280179;
            }
            if (version == BetaProfile.VERSION) return BotPatchProfile.ADAPTIVE_SPEECH;
        }
        return ForwardProfile.matches(files, version, false)
                ? BotPatchProfile.FULL_280171 : BotPatchProfile.ADAPTIVE_SPEECH;
    }

    private long loadSource(Uri source, File directory, File[] split) throws Exception {
        long namedVersion = XapkInput.extract(app.getContentResolver().openInputStream(source), directory, split);
        verifyVendor(split);
        PackageInfo archive = app.getPackageManager().getPackageArchiveInfo(
                split[0].getAbsolutePath(), PackageManager.GET_SIGNING_CERTIFICATES);
        if (archive == null || !TARGET.equals(archive.packageName)
                || !VENDOR.equals(installedSigner(archive)))
            throw new IOException("stock split identity");
        long version = archive.getLongVersionCode();
        XapkIdentity.verify(split, TARGET, version);
        if (namedVersion >= 0 && namedVersion != version)
            throw new IOException("xapk filename/version mismatch");
        if (version != VERSION && !Compatibility.canCheckSpeech(version))
            throw new IOException("unsupported build");
        if (version == VERSION && !verifiedStock(split))
            throw new IOException("unknown stock package fingerprint");
        return version;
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

    private BotPatchProfile verifyRegistry(Map<String, byte[]> verifiedBeta) throws Exception {
        byte[] receipt = null;
        String[] names = app.getAssets().list("");
        if (names != null && Arrays.asList(names).contains(BotPatchProfile.REGISTRY_RECEIPT)) {
            try (InputStream input = app.getAssets().open(BotPatchProfile.REGISTRY_RECEIPT)) {
                receipt = read(input, 64);
            }
        }
        // BetaProfile.replacements has already checked the complete inventory, including classes9.
        return BotPatchProfile.betaRegistry(receipt, ApkRepacker.digest(verifiedBeta.get("classes9.dex")));
    }

    private boolean hasMainRecipe(JSONObject expected) throws Exception {
        String name = "main-280171-derived.tsv";
        String[] assets = app.getAssets().list("");
        if (assets == null || !Arrays.asList(assets).contains(name)) return false;
        JSONObject menu = expected.getJSONObject("classes10.dex");
        int menuSize = menu.getInt("size");
        String menuHash = menu.getString("sha256");
        if (menuSize < 112 || menuSize > 3_000_000 || !HEX.matcher(menuHash).matches())
            throw new IOException("invalid main menu recipe contract");
        String required = MainDexRecipe.NAME + "\t" + MainDexRecipe.SIZE + "\t" + MainDexRecipe.SHA + "\n"
                + LevyDexRecipe.NAME + "\t" + LevyDexRecipe.SIZE + "\t" + LevyDexRecipe.SHA + "\n"
                + MainSlot5Recipe.NAME + "\t" + MainSlot5Recipe.SIZE + "\t" + MainSlot5Recipe.SHA + "\n"
                + BotSpeechDexRecipe.NAME + "\t" + BotSpeechDexRecipe.SIZE + "\t" + BotSpeechDexRecipe.SHA + "\n"
                + "classes10.dex\t" + menuSize + "\t" + menuHash + "\n";
        try (InputStream input = app.getAssets().open(name)) {
            if (!required.equals(new String(read(input, 512), StandardCharsets.US_ASCII)))
                throw new IOException("invalid main recipe receipt");
            return true;
        }
    }

    private static void reserveDerived(JSONObject manifest, Set<String> entries,
            String name, int size, String sha) throws Exception {
        JSONObject row = manifest.getJSONObject(name);
        if (row.getInt("size") != size || !sha.equals(row.getString("sha256")) || !entries.add(name))
            throw new IOException("invalid main recipe contract");
    }

    private Map<String, byte[]> assets(Set<String> local, Set<String> translations,
                BotPatchProfile profile, Map<String, byte[]> verifiedBeta, File base, File temporary)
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
            if (hasMainRecipe(expected)) {
                // Reserve the absent archive members. Physically present duplicates are rejected.
                reserveDerived(expected, entries, MainDexRecipe.NAME, MainDexRecipe.SIZE, MainDexRecipe.SHA);
                reserveDerived(expected, entries, LevyDexRecipe.NAME, LevyDexRecipe.SIZE, LevyDexRecipe.SHA);
                JSONObject menu = expected.getJSONObject("classes10.dex");
                int menuSize = menu.getInt("size");
                String menuHash = menu.getString("sha256");
                reserveDerived(expected, entries, "classes10.dex", menuSize, menuHash);
                reserveDerived(expected, entries, BotSpeechDexRecipe.NAME, BotSpeechDexRecipe.SIZE, BotSpeechDexRecipe.SHA);
                reserveDerived(expected, entries, MainSlot5Recipe.NAME, MainSlot5Recipe.SIZE, MainSlot5Recipe.SHA);
                total = MainDexRecipe.SIZE + LevyDexRecipe.SIZE + MainSlot5Recipe.SIZE + menuSize + BotSpeechDexRecipe.SIZE;
                if (profile == BotPatchProfile.FULL_280171) {
                    data.put(MainDexRecipe.NAME, MainDexRecipe.rebuild(base));
                    try (InputStream helper = app.getAssets().open(LevyDexRecipe.HELPER_NAME)) {
                        data.put(LevyDexRecipe.NAME, LevyDexRecipe.rebuild(base, read(helper, LevyDexRecipe.HELPER_SIZE)));
                    }
                    try (InputStream chat = app.getAssets().open(MainSlot5Recipe.HELPER_NAME)) {
                        data.put(MainSlot5Recipe.NAME, MainSlot5Recipe.rebuild(base, read(chat, MainSlot5Recipe.HELPER_SIZE)));
                    }
                    try (InputStream fan = app.getAssets().open("fan-280171-helper.dex");
                         InputStream mittens = app.getAssets().open("mittens-280171-helper.dex")) {
                        byte[] mittensDex = read(mittens, 256_000);
                        data.put("classes10.dex", MenuDexRecipe.rebuild(base, read(fan, 2_000_000),
                                mittensDex, menuSize, menuHash));
                        data.put(BotSpeechDexRecipe.NAME, BotSpeechDexRecipe.rebuild(base, mittensDex));
                    }
                }
            }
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
                if (profile.includesPayload(n)) data.put(n, bytes);
                zip.closeEntry();
            }
            if (entries.size() != expected.length() || !entries.contains("classes15.dex")
                    || !entries.contains(MainDexRecipe.NAME) || !entries.contains(LevyDexRecipe.NAME)
                    || !entries.contains("classes10.dex") || !entries.contains(BotSpeechDexRecipe.NAME)
                    || !entries.contains(MainSlot5Recipe.NAME))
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
        EventCatalog catalog;
        try (InputStream catalogStream = app.getAssets().open("events.tsv")) {
            catalog = EventCatalog.parse(catalogStream);
        }
        List<CustomBots.Bot> custom = CustomBots.listEnabled(app);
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
        if (!profile.supportsCustomBots() && !custom.isEmpty()) {
            omitted.add(Omitted.CUSTOM);
            custom = Collections.emptyList();
            // Mask files alone do not count as a successful patch.
            if (enabled.isEmpty() && translations.isEmpty()) return new LinkedHashMap<>();
        }
        if (profile == BotPatchProfile.ADAPTIVE_SPEECH) {
            boolean stockRequested=false;
            for(String id:translations) if(stock.containsKey(id)) stockRequested=true;
            // This path installs the speech overlay only, not the bot registry.
            if(!enabled.isEmpty()) omitted.add(Omitted.LOCAL);
            if(!stockRequested) return new LinkedHashMap<>();
            Map<String, byte[]> selected = SpeechAssets.select(data, stock, translations);
            byte[] helper = data.get(BotPatchProfile.SPEECH_HELPER);
            if (helper == null) throw new IOException("adaptive speech helper unavailable");
            data.clear();
            Map<String, byte[]> dex = SpeechTransform.transform(base, temporary, helper);
            return FeatureOperations.speech(selected, dex);
        }
        CustomBots.Build customBuild = CustomBots.assets(app, custom, catalog);
        data.putAll(verifiedBeta);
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
        for (CustomBots.Bot bot : custom) {
            if (!UUID.matcher(bot.uuid).matches() || !seen.add(bot.uuid))
                throw new IOException("unsupported local bot");
            mask.append(bot.uuid).append('\n');
            languageMask.append(bot.uuid).append('\n');
        }
        return profile.assembleRegistry(data, customBuild.files,
                custom.isEmpty() ? null : customBuild.slots,
                sel.toString().getBytes(StandardCharsets.US_ASCII),
                mask.toString().getBytes(StandardCharsets.US_ASCII),
                languageMask.toString().getBytes(StandardCharsets.US_ASCII));
    }

    static boolean sameCoachEngine(File split) throws Exception {
        String known = "d10be331117f03f9ceb0ecb8913ea942a3350b1620604501a10df796ddee275d";
        try(java.util.zip.ZipFile z = new java.util.zip.ZipFile(split)) {
            ZipEntry lib = z.getEntry("lib/arm64-v8a/libcee.so");
            return lib!=null && lib.getSize()>0&&lib.getSize()<80_000_000L
                    && known.equals(ApkRepacker.digest(z.getInputStream(lib)));
        }
    }

    private boolean coaches(File[] source,long version,Map<String,byte[]> data) throws Exception {
        String[] installedAssets = app.getAssets().list("");
        if(installedAssets==null || !Arrays.asList(installedAssets).contains(CoachPreviewBundle.FILE)) return false;
        Map<String,byte[]> profiles = MyCoaches.packageFiles(app);
        Map<String,byte[]> bases = MyCoaches.baseFiles(app);
        boolean russian = MyCoaches.russian(app);
        if (version != VERSION && !sameCoachEngine(source[1])) return false;
        if (!FeatureOperations.transform(data, true, staged -> {
            try (InputStream pack = app.getAssets().open(CoachPreviewBundle.FILE)) {
                if (version == VERSION) CoachPreviewBundle.apply(pack, source[0], staged);
                else CoachPreviewBundle.applyAdaptive(pack, source[0], staged);
            }
            return true;
        })) {
            if (version == VERSION) throw new IOException("coach profile verification failed");
            return false;
        }
        boolean voices = false;
        for (String path : profiles.keySet())
            if (path.startsWith(MyCoaches.DIRECTORY + "voice/")) voices = true;
        if (voices && !FeatureOperations.transform(data, false, staged -> {
            CoachAudioTransform.apply(source[0], staged);
            return true;
        })) throw new IOException("coach audio incompatible");
        boolean customCoach = !MyCoaches.list(app).isEmpty();
        if (!profiles.isEmpty()) {
            if (!FeatureOperations.transform(data, false,
                    staged -> CoachSetupTransform.install(source[0], staged)) && customCoach)
                omitted.add(Omitted.SETUP);
            if (!FeatureOperations.transform(data, false,
                    staged -> CoachGalleryTransform.install(source[0], staged)) && customCoach)
                omitted.add(Omitted.GALLERY);
        }
        FeatureOperations.profiles(data, bases, profiles, russian);
        return true;
    }

    Prepared build(Uri source, Set<String> local, Set<String> translations, Progress callback)
            throws Exception {
        if (Build.VERSION.SDK_INT < 28) throw new IOException("old Android");
        omitted.clear();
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
        if (app.getFilesDir().getUsableSpace() < 850_000_000L)
            throw new IOException("insufficient free space");
        File tmp = java.nio.file.Files.createTempDirectory(app.getFilesDir().toPath(), "own-build-").toFile();
        File input = null;
        boolean ok = false;
        try {
            input = java.nio.file.Files.createTempDirectory(app.getFilesDir().toPath(), "own-build-").toFile();
            File[] files = filesIn(input);
            long version = loadSource(source,input,files);
            BotPatchProfile candidate = selectProfile(files, version);
            Map<String, byte[]> verifiedBeta = candidate == BotPatchProfile.STATIC_280179
                    ? BetaProfile.replacements(app.getAssets().open(BetaProfile.ASSET), files[0],
                            (stock, size, sha) -> {
                                try (InputStream helper = app.getAssets().open("beta9-helpers.dex")) {
                                    return BetaSlot9Recipe.rebuild(stock, read(helper, 2_000_000), size, sha);
                                }
                            })
                    : Collections.emptyMap();
            BotPatchProfile profile = candidate == BotPatchProfile.STATIC_280179
                    ? verifyRegistry(verifiedBeta) : candidate;
            // The default local coach counts as a profile. Omit coach hooks only after
            // the user has both disabled Russian and removed the last local coach.
            boolean coachesRequested = MyCoaches.russian(app) || !MyCoaches.list(app).isEmpty();
            AdaptiveFeatures resultPlan = AdaptiveFeatures.prepare(
                    () -> assets(local, translations, profile, verifiedBeta, files[0], tmp),
                    coachesRequested, entries -> coaches(files, version, entries));
            Map<String, byte[]> assets = resultPlan.entries;
            boolean coachesApplied = resultPlan.coachesApplied;
            if (resultPlan.speechOmitted) omitted.add(Omitted.SPEECH);
            if (!coachesApplied && coachesRequested) omitted.add(Omitted.COACHES);
            int translated = assets.containsKey(SPEECH) ? new String(assets.get(SPEECH), StandardCharsets.US_ASCII).split("\n").length - 1 : 0;
            File[] signed = filesIn(tmp);
            String[] hashes = new String[signed.length];
            for (int i = 0; i < signed.length; i++) {
                callback.step(i + 2);
                ApkRepacker.create(
                        files[i],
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
            return new Prepared(tmp, signed, signer, hashes, version, base.versionName,
                    profile, coachesApplied, translated, EnumSet.copyOf(omitted));
        } finally {
            if (input != null) eraseBuild(input);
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
