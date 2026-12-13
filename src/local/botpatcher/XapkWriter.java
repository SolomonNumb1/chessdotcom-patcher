package local.botpatcher;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.*;

/** A file exporter. It has no access to the Android installer. */
final class XapkWriter {
    static void write(OutputStream destination, File[] apks, String[] hashes, long version,
                      String versionName) throws Exception {
        if (destination == null || apks.length != 3 || hashes.length != 3 || version <= 0)
            throw new IOException("invalid export");
        String[] files={"com.chess.apk","config.arm64_v8a.apk","config.xxhdpi.apk"};
        String[] ids={"base","config.arm64_v8a","config.xxhdpi"};
        long apkBytes=0;
        for(int i=0;i<files.length;i++) {
            if(!files[i].equals(apks[i].getName()) || !apks[i].isFile()
                    || !ApkRepacker.digest(apks[i]).equals(hashes[i]))
                throw new IOException("invalid signed split");
            apkBytes+=apks[i].length();
        }
        if(versionName==null || !versionName.matches("[0-9A-Za-z._-]{1,60}"))
            versionName=Long.toString(version);
        StringBuilder manifest=new StringBuilder("{\"xapk_version\":2,\"package_name\":\"com.chess\",\"name\":\"Chess.com\",")
                .append("\"version_code\":\"").append(version).append("\",\"version_name\":\"")
                .append(versionName).append("\",\"total_size\":").append(apkBytes)
                .append(",\"split_configs\":[\"config.arm64_v8a\",\"config.xxhdpi\"],\"split_apks\":[");
        for(int i=0;i<files.length;i++) {
            if(i>0) manifest.append(',');
            manifest.append("{\"file\":\"").append(files[i]).append("\",\"id\":\"").append(ids[i]).append("\"}");
        }
        manifest.append("]}");
        // APKs are already compressed. Stored entries avoid wasting time recompressing them.
        try(ZipOutputStream zip=new ZipOutputStream(destination)) {
            zip.putNextEntry(new ZipEntry("manifest.json"));
            zip.write(manifest.toString().getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            byte[] buf=new byte[65536];
            for(int i=0;i<files.length;i++) {
                CRC32 crc=new CRC32();
                try(InputStream in=new FileInputStream(apks[i])) {
                    for(int n;(n=in.read(buf))!=-1;) crc.update(buf,0,n);
                }
                ZipEntry entry=new ZipEntry(files[i]);
                entry.setMethod(ZipEntry.STORED);
                entry.setSize(apks[i].length());
                entry.setCompressedSize(apks[i].length());
                entry.setCrc(crc.getValue());
                zip.putNextEntry(entry);
                try(InputStream in=new FileInputStream(apks[i])) {
                    for(int n;(n=in.read(buf))!=-1;) zip.write(buf,0,n);
                }
                zip.closeEntry();
            }
        }
    }
    private XapkWriter() {}
}
