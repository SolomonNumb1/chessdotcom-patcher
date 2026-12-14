package local.botpatcher;

import com.android.apksig.apk.ApkFormatException;
import com.android.apksig.apk.ApkUtils;
import com.android.apksig.internal.apk.AndroidBinXmlParser;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Enumeration;
import java.util.Objects;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Check signed manifest identities independently of XAPK filenames and profile availability. */
final class XapkIdentity {
    private static final String[] ROLES = {null, "config.arm64_v8a", "config.xxhdpi"};
    private static final int MAX_MANIFEST_BYTES = 4 * 1024 * 1024;

    private XapkIdentity() {}

    // Called after verifying every vendor signature. A split is not a standalone
    // package: getPackageArchiveInfo on an isolated config APK can return null.
    static void verify(File[] files, String target, long version) throws IOException {
        if (files.length != ROLES.length || version <= 0) throw mismatch();
        for (int i = 0; i < files.length; i++) {
            try {
                ByteBuffer manifest = manifest(files[i]);
                if (!target.equals(ApkUtils.getPackageNameFromBinaryAndroidManifest(manifest.duplicate()))
                        || version != ApkUtils.getLongVersionCodeFromBinaryAndroidManifest(manifest.duplicate())
                        || !Objects.equals(ROLES[i], splitName(manifest))) throw mismatch();
            } catch (ApkFormatException | AndroidBinXmlParser.XmlParserException | RuntimeException e) {
                throw new IOException("xapk invalid split manifest", e);
            }
        }
    }

    private static IOException mismatch() {
        return new IOException("xapk split identity mismatch");
    }

    private static ByteBuffer manifest(File file) throws IOException {
        try (ZipFile zip = new ZipFile(file)) {
            ZipEntry entry = null;
            for (Enumeration<? extends ZipEntry> rows = zip.entries(); rows.hasMoreElements();) {
                ZipEntry row = rows.nextElement();
                if (!"AndroidManifest.xml".equals(row.getName())) continue;
                if (entry != null) throw mismatch();
                entry = row;
            }
            if (entry == null || entry.getSize() <= 0 || entry.getSize() > MAX_MANIFEST_BYTES)
                throw mismatch();
            byte[] data = new byte[(int) entry.getSize()];
            try (DataInputStream in = new DataInputStream(zip.getInputStream(entry))) {
                in.readFully(data);
                if (in.read() != -1) throw mismatch();
            }
            return ByteBuffer.wrap(data);
        }
    }

    private static String splitName(ByteBuffer data)
            throws IOException, AndroidBinXmlParser.XmlParserException {
        AndroidBinXmlParser xml = new AndroidBinXmlParser(data);
        while (xml.next() != AndroidBinXmlParser.EVENT_END_DOCUMENT) {
            if (xml.getEventType() != AndroidBinXmlParser.EVENT_START_ELEMENT) continue;
            if (xml.getDepth() != 1 || !"manifest".equals(xml.getName())
                    || !xml.getNamespace().isEmpty()) throw mismatch();
            String split = null;
            for (int i = 0; i < xml.getAttributeCount(); i++) {
                if (!"split".equals(xml.getAttributeName(i))) continue;
                if (split != null || !xml.getAttributeNamespace(i).isEmpty()
                        || xml.getAttributeValueType(i) != AndroidBinXmlParser.VALUE_TYPE_STRING)
                    throw mismatch();
                split = xml.getAttributeStringValue(i);
                if (split == null || split.isEmpty()) throw mismatch();
            }
            return split;
        }
        throw mismatch();
    }
}
