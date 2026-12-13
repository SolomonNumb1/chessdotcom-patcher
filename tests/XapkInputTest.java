package local.botpatcher;
import java.io.*;
import java.nio.file.*;
import java.util.zip.*;

public final class XapkInputTest {
    private static File[] files(File d) {
        return new File[]{new File(d,"com.chess.apk"),new File(d,"config.arm64_v8a.apk"),new File(d,"config.xxhdpi.apk")};
    }
    private static byte[] archive(String... names) throws IOException {
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        try(ZipOutputStream zip=new ZipOutputStream(out)) {
            for(String n:names) { zip.putNextEntry(new ZipEntry(n)); zip.write(n.getBytes(java.nio.charset.StandardCharsets.US_ASCII)); zip.closeEntry(); }
        }
        return out.toByteArray();
    }
    private static void negative(String label,byte[] raw) throws Exception {
        File d=Files.createTempDirectory("xapk-invalid-").toFile();
        File[] output=files(d);
        try {
            try { XapkInput.extract(new ByteArrayInputStream(raw),d,output); throw new AssertionError(label); }
            catch(IOException expected) { }
            for(File f:output) if(f.exists()) throw new AssertionError("leftover split");
            if(new File(d,"source.xapk").exists()) throw new AssertionError("leftover source");
        } finally { d.delete(); }
    }
    public static void main(String[] args) throws Exception {
        negative("single APK",archive("AndroidManifest.xml","classes.dex"));
        negative("duplicate",archive("com.chess.apk","base.apk","config.arm64_v8a.apk","config.xxhdpi.apk"));
        negative("zip slip",archive("../com.chess.apk","config.arm64_v8a.apk","config.xxhdpi.apk"));
        negative("mixed versions",archive("com.chess-280171.apk","config.arm64_v8a-280179.apk","config.xxhdpi.apk"));
        File d=Files.createTempDirectory("xapk-valid-").toFile();
        File[] output=files(d);
        try {
            long v=XapkInput.extract(new ByteArrayInputStream(archive("com.chess.apk","config.arm64_v8a.apk","config.xxhdpi.apk","manifest.json")),d,output);
            if(v!=-1||!Files.readString(output[0].toPath()).equals("com.chess.apk")) throw new AssertionError("standard format");
        } finally { for(File f:output) f.delete(); d.delete(); }
        File real=Files.createTempDirectory("xapk-real-").toFile();
        output=files(real);
        try {
            if(XapkInput.extract(new FileInputStream(args[0]),real,output)!=280179) throw new AssertionError("real archive version");
            for(File f:output) if(f.length()<500) throw new AssertionError("real split is empty");
            if(args.length>1) OnDeviceBuilder.verifyVendor(output);
        } finally { for(File f:output) f.delete(); real.delete(); }
        System.out.println("XAPK input passed: standard names, actual 280179 archive, invalid and ambiguous inputs.");
    }
}
