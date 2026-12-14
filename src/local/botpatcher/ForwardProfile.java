package local.botpatcher;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.regex.Pattern;
import java.util.zip.*;

final class ForwardProfile {
    private static final long VERSION = 280171L;
    private static final String[] MANIFEST = {
        "614f96ad4a67966be1ac56b83c0a6a4169f71c6eb815b104fadea1a71e354f4e",
        "ca49f3eda5fcf0d765c90f4dd439c061f8bf11e2f46c420ab0f5c9f5eb03cd66",
        "def2d9600c0cb0fe6f74fbc2a943fbe5f352333277b453596ee5dd7bb2b61376"
    };
    private static final String[] INVENTORY = {"a365a7102f27911082a55aa8a9fb2bd208580b25c2056af83454213456532f27","d4f1a2ab96e7e9219e316045044c888e703bd6a9e7852e7339dc077bf101fdd6","f398c43dd792a61c5e82fee61012a0f8986b2b7cab5c58b9db599ed000a8aed4"};
    private static final long BETA_VERSION = 280179L;
    private static final String[] BETA_MANIFEST = {
        "cbadeee9c035ce1a8f246f5ecd8b3176131617336328a948c5c7e8b5528fabe5",
        "e6867daf495432e34ad68c467fd0d324bae14fdcaa1e6e11ec2cbfa1e51e3ba0",
        "cd5c3d93336a3a1c37ca08ac3ff99a44a3b43936f9135f5742089ddbb49ab736"
    };
    private static final String[] BETA_INVENTORY = {
        "bdee9edf7d231a488c6b0a21e9ce34399a4ded30928c192c570c511c2e82462d",
        "19a13e7199c9be4f06e7f2b69500271ee4dcfd8f37cc8f369c212a6297b6803d",
        "1c405769fd2cbfc910ff604f8cadaf512f75e262f0ab32f36fe656d74bc9bdce"
    };
    private static final int[] BETA_MEMBERS = {9132, 33, 197};
    private static final int[] MANIFEST_BYTES = {120560, 1016, 1016};
    private static final int[] CODE_OFFSETS = {52528, 704, 704};
    private static final int[] MEMBERS = {9176, 33, 197};
    private static final int LABEL = 7258;
    private static final String BASE_LABEL = "4.10.36-googleplay";
    private static final Pattern NAME = Pattern.compile("[0-9]+[.][0-9]+[.][0-9]+-googleplay");
    private static final Pattern SIGNATURE = Pattern.compile("(?i)META-INF/(MANIFEST[.]MF|[^/]+[.](SF|RSA|DSA|EC))");
    private ForwardProfile() {}

    static boolean proposed(long build) { return build > VERSION && build <= Integer.MAX_VALUE; }

    private static final class Mismatch extends IOException {
        Mismatch() { super("incompatible content fingerprint"); }
    }

    private static Mismatch mismatch() { return new Mismatch(); }

    // Only a completed comparison may choose a narrower profile. Filesystem errors,
    // interrupted reads, damaged ZIPs and suppressed close failures must abort the build.
    static boolean matches(File[] files, long version, boolean beta) throws Exception {
        if (files.length != INVENTORY.length) throw new IOException("missing profile split");
        try {
            for (int i = 0; i < files.length; i++) sameContents(files[i], version, i, beta);
            return true;
        } catch (Mismatch different) {
            if (different.getSuppressed().length != 0) throw different;
            return false;
        }
    }

    private static String hex(byte[] digest) {
        char[] chars = new char[2 * digest.length];
        for (int i = 0; i < digest.length; i++) {
            chars[2*i] = Character.forDigit((digest[i] & 255) >>> 4, 16);
            chars[2*i+1] = Character.forDigit(digest[i] & 15, 16);
        }
        return new String(chars);
    }
    private static MessageDigest sha() throws Exception { return MessageDigest.getInstance("SHA-256"); }

    private static void manifest(byte[] axml, long version, int split, boolean beta) throws Exception {
        long pinned = beta ? BETA_VERSION : VERSION;
        if (axml.length != MANIFEST_BYTES[split] || version < pinned || version > Integer.MAX_VALUE)
            throw mismatch();
        int at = CODE_OFFSETS[split], actual = 0;
        for (int i=0; i<4; i++) actual |= (axml[at+i] & 255) << (8*i);
        if (actual != version) throw mismatch();
        for (int i=0; i<4; i++) axml[at+i] = (byte)(pinned >>> (8*i));
        if (split == 0) {
            byte[] baseline = (beta ? "4.10.37-googleplay" : BASE_LABEL).getBytes(StandardCharsets.UTF_16LE);
            String label = new String(axml, LABEL, baseline.length, StandardCharsets.UTF_16LE);
            if (!NAME.matcher(label).matches()) throw mismatch();
            System.arraycopy(baseline, 0, axml, LABEL, baseline.length);
        }
        if (!(beta ? BETA_MANIFEST : MANIFEST)[split].equals(hex(sha().digest(axml)))) throw mismatch();
    }

    static void sameContents(File file, long version, int split) throws Exception {
        sameContents(file, version, split, false);
    }

    static void sameBetaContents(File file, long version, int split) throws Exception {
        sameContents(file, version, split, true);
    }

    private static void sameContents(File file, long version, int split, boolean beta) throws Exception {
        if (split < 0 || split >= INVENTORY.length || file == null || !file.isFile()
                || file.length() <= 0 || file.length() > 250_000_000L)
            throw new IOException("invalid profile split");
        MessageDigest inventory = sha();
        byte[] buffer = new byte[65536];
        try (ZipFile zip = new ZipFile(file);
             DataOutputStream out = new DataOutputStream(new java.security.DigestOutputStream(
                     new OutputStream(){ public void write(int i) {} public void write(byte[] b,int o,int l){} }, inventory))) {
            if (zip.size() > 12000) throw mismatch();
            Map<String, ZipEntry> rows = new TreeMap<>();
            Enumeration<? extends ZipEntry> enumerated = zip.entries();
            while (enumerated.hasMoreElements()) {
                ZipEntry entry = enumerated.nextElement();
                if (rows.put(entry.getName(), entry) != null) throw mismatch();
            }
            boolean sawManifest = false;
            long total = 0;
            int members = 0;
            for (Map.Entry<String, ZipEntry> row : rows.entrySet()) {
                String name = row.getKey();
                if (SIGNATURE.matcher(name).matches() || name.equals("stamp-cert-sha256")) continue;
                ZipEntry e = row.getValue();
                long n = e.getSize();
                if (n < 0 || n > 160_000_000L || (total += n) > 400_000_000L) throw mismatch();
                if (name.equals("AndroidManifest.xml")) {
                    if (n != MANIFEST_BYTES[split] || e.getMethod()!=ZipEntry.DEFLATED) throw mismatch();
                    byte[] data = new byte[(int)n];
                    try (DataInputStream is = new DataInputStream(zip.getInputStream(e))) {
                        is.readFully(data);
                        if (is.read() != -1) throw new IOException("manifest length mismatch");
                    }
                    manifest(data, version, split, beta);
                    sawManifest=true;
                    continue;
                }
                members++;
                MessageDigest digest = sha();
                long got = 0;
                try (InputStream is = zip.getInputStream(e)) {
                    for (int read; (read=is.read(buffer)) != -1;) {
                        if (read <= 0 || (got += read)>n) throw new IOException("profile entry length mismatch");
                        digest.update(buffer,0,read);
                    }
                }
                if (got != n) throw new EOFException("truncated profile entry");
                byte[] key = name.getBytes(StandardCharsets.UTF_8);
                out.writeInt(key.length);
                out.write(key);
                out.writeInt(e.getMethod());
                out.writeLong(n);
                out.write(digest.digest());
            }
            out.flush();
            if (!sawManifest || members != (beta ? BETA_MEMBERS : MEMBERS)[split]
                    || !(beta ? BETA_INVENTORY : INVENTORY)[split].equals(hex(inventory.digest()))) throw mismatch();
        }
    }
}
