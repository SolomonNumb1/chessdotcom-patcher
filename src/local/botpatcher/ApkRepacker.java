package local.botpatcher;

import com.android.apksig.ApkSigner;
import com.android.apksig.ApkVerifier;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.cert.X509Certificate;
import java.util.*;
import java.util.regex.Pattern;
import java.util.zip.*;

final class ApkRepacker {
    private static final Pattern SIGNATURE =
            Pattern.compile("(?i)META-INF/(MANIFEST[.]MF|[^/]+[.](SF|RSA|DSA|EC))");
    private static final int BUFFER = 65536;

    private ApkRepacker() {}

    static boolean carry(String n) {
        return !n.equals("stamp-cert-sha256") && !SIGNATURE.matcher(n).matches();
    }

    static String hex(byte[] data) {
        StringBuilder s = new StringBuilder(data.length * 2);
        for (byte b : data) {
            int v = b & 255;
            s.append(Character.forDigit(v >>> 4, 16)).append(Character.forDigit(v & 15, 16));
        }
        return s.toString();
    }

    static String digest(InputStream s) throws Exception {
        MessageDigest d = MessageDigest.getInstance("SHA-256");
        try (InputStream input = s) {
            byte[] buf = new byte[BUFFER];
            for (int n; (n = input.read(buf)) != -1; ) if (n > 0) d.update(buf, 0, n);
        }
        return hex(d.digest());
    }

    static String digest(File f) throws Exception {
        return digest(new FileInputStream(f));
    }

    static String digest(byte[] a) throws Exception {
        return hex(MessageDigest.getInstance("SHA-256").digest(a));
    }

    private static void transfer(InputStream s, OutputStream d) throws IOException {
        try (InputStream in = s) {
            byte[] b = new byte[BUFFER];
            for (int n; (n = in.read(b)) != -1; ) if (n > 0) d.write(b, 0, n);
        }
    }

    static void create(
            File stock,
            File scratch,
            File output,
            Map<String, byte[]> changes,
            PrivateKey pk,
            X509Certificate cert)
            throws Exception {
        try {
            rewrite(stock, scratch, changes);
            ApkSigner.SignerConfig cfg =
                    new ApkSigner.SignerConfig.Builder(
                                    "LocalBotPatcher", pk, Collections.singletonList(cert))
                            .build();
            new ApkSigner.Builder(Collections.singletonList(cfg))
                    .setInputApk(scratch)
                    .setOutputApk(output)
                    .setMinSdkVersion(24)
                    .setV1SigningEnabled(false)
                    .setV2SigningEnabled(true)
                    .setV3SigningEnabled(true)
                    .setV4SigningEnabled(false)
                    .setOtherSignersSignaturesPreserved(false)
                    .setAlignmentPreserved(false)
                    .setLibraryPageAlignmentBytes(16384)
                    .build()
                    .sign();
            verify(output, cert);
            compare(stock, output, changes);
            alignment(output);
        } finally {
            if (scratch.exists()) scratch.delete();
        }
    }

    static void verify(File output, X509Certificate cert) throws Exception {
        ApkVerifier.Result res =
                new ApkVerifier.Builder(output).setMinCheckedPlatformVersion(24).build().verify();
        List<X509Certificate> identities = res.getSignerCertificates();
        if (!res.isVerified()
                || !res.isVerifiedUsingV2Scheme()
                || !res.isVerifiedUsingV3Scheme()
                || identities.size() != 1
                || !MessageDigest.isEqual(cert.getEncoded(), identities.get(0).getEncoded()))
            throw new IOException("apk verify");
    }

    private static void rewrite(File stock, File scratch, Map<String, byte[]> changes)
            throws IOException {
        try (ZipFile in = new ZipFile(stock);
                ZipOutputStream out =
                        new ZipOutputStream(
                                new BufferedOutputStream(new FileOutputStream(scratch)))) {
            Set<String> seen = new HashSet<>();
            for (Enumeration<? extends ZipEntry> e = in.entries(); e.hasMoreElements(); ) {
                ZipEntry src = e.nextElement();
                String n = src.getName();
                if (!seen.add(n)) throw new IOException("duplicate entry");
                if (!carry(n)) continue;
                byte[] b = changes.get(n);
                ZipEntry dst = new ZipEntry(n);
                dst.setTime(946684800000L);
                dst.setMethod(src.getMethod());
                if (dst.getMethod() == ZipEntry.STORED) {
                    if (b == null) {
                        dst.setSize(src.getSize());
                        dst.setCrc(src.getCrc());
                    } else {
                        CRC32 crc = new CRC32();
                        crc.update(b);
                        dst.setSize(b.length);
                        dst.setCrc(crc.getValue());
                    }
                }
                out.putNextEntry(dst);
                if (b != null) out.write(b);
                else transfer(in.getInputStream(src), out);
                out.closeEntry();
            }
            for (Map.Entry<String, byte[]> a : changes.entrySet())
                if (!seen.contains(a.getKey())) {
                    ZipEntry dst = new ZipEntry(a.getKey());
                    dst.setTime(946684800000L);
                    out.putNextEntry(dst);
                    out.write(a.getValue());
                    out.closeEntry();
                }
        }
    }

    private static void compare(File stock, File signed, Map<String, byte[]> changes)
            throws Exception {
        try (ZipFile a = new ZipFile(stock);
                ZipFile b = new ZipFile(signed)) {
            Set<String> before = new HashSet<>(), after = new HashSet<>();
            for (Enumeration<? extends ZipEntry> e = a.entries(); e.hasMoreElements(); ) {
                String n = e.nextElement().getName();
                if (carry(n) && !before.add(n)) throw new IOException("duplicate");
            }
            for (Enumeration<? extends ZipEntry> e = b.entries(); e.hasMoreElements(); ) {
                ZipEntry p = e.nextElement();
                String n = p.getName();
                if (!carry(n)) continue;
                if (!after.add(n)) throw new IOException("duplicate");
                ZipEntry src = a.getEntry(n);
                if (src != null && src.getMethod() != p.getMethod())
                    throw new IOException("method");
                String expected =
                        changes.containsKey(n)
                                ? digest(changes.get(n))
                                : src != null ? digest(a.getInputStream(src)) : null;
                if (expected == null || !expected.equals(digest(b.getInputStream(p))))
                    throw new IOException("entry mismatch");
            }
            before.addAll(changes.keySet());
            if (!before.equals(after)) throw new IOException("file set mismatch");
        }
    }

    private static int u16(RandomAccessFile r) throws IOException {
        return r.readUnsignedByte() | r.readUnsignedByte() << 8;
    }

    private static long u32(RandomAccessFile r) throws IOException {
        return ((long) u16(r)) | ((long) u16(r) << 16);
    }

    static void alignment(File p) throws IOException {
        try (RandomAccessFile r = new RandomAccessFile(p, "r")) {
            long len = r.length();
            int tail = (int) Math.min(len, 65557);
            byte[] suffix = new byte[tail];
            r.seek(len - tail);
            r.readFully(suffix);
            int i;
            for (i = tail - 22; i >= 0; i--)
                if ((suffix[i] & 255) == 0x50
                        && (suffix[i + 1] & 255) == 0x4b
                        && (suffix[i + 2] & 255) == 5
                        && (suffix[i + 3] & 255) == 6
                        && ((suffix[i + 20] & 255) | ((suffix[i + 21] & 255) << 8))
                                == tail - i - 22) break;
            if (i < 0) throw new IOException("eocd");
            long end = len - tail + i;
            r.seek(end + 4);
            if (u16(r) != 0 || u16(r) != 0) throw new IOException("disks");
            int here = u16(r), count = u16(r);
            long span = u32(r), at = u32(r);
            if (here != count || count >= 65535 || at + span != end)
                throw new IOException("central");
            for (int e = 0; e < count; e++) {
                if (at < 0 || at + 46 > end) throw new IOException("central size");
                r.seek(at);
                if (u32(r) != 0x02014b50L) throw new IOException("central magic");
                r.seek(at + 10);
                int method = u16(r);
                r.seek(at + 28);
                int nm = u16(r), ex = u16(r), cm = u16(r);
                r.seek(at + 42);
                long local = u32(r);
                if (at + 46 + nm + ex + cm > end || local + 30 > end)
                    throw new IOException("entry bounds");
                r.seek(at + 46);
                byte[] name = new byte[nm];
                r.readFully(name);
                String n = new String(name, StandardCharsets.UTF_8);
                if (method == 0 && !n.endsWith("/")) {
                    r.seek(local);
                    if (u32(r) != 0x04034b50L) throw new IOException("local magic");
                    r.seek(local + 8);
                    if (u16(r) != method) throw new IOException("local method");
                    r.seek(local + 26);
                    int lnm = u16(r), lex = u16(r);
                    long data = local + 30 + lnm + lex;
                    if (lnm != nm || data > at) throw new IOException("local bounds");
                    byte[] lname = new byte[lnm];
                    r.readFully(lname);
                    int align = n.startsWith("lib/") && n.endsWith(".so") ? 16384 : 4;
                    if (!Arrays.equals(lname, name) || data % align != 0)
                        throw new IOException("alignment");
                }
                at += 46 + nm + ex + cm;
            }
            if (at != end) throw new IOException("central end");
        }
    }
}
