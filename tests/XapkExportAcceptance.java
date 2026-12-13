package local.botpatcher;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.security.*;
import java.security.cert.X509Certificate;

public final class XapkExportAcceptance {
    public static void main(String[] args) throws Exception {
        File root=new File(args[0]);
        File base=new File(args[1]);
        File[] source={new File(root,"com.chess.apk"),new File(root,"config.arm64_v8a.apk"),new File(root,"config.xxhdpi.apk")};
        if(XapkInput.extract(new FileInputStream(args[2]),root,source)!=280179) throw new AssertionError("incorrect input");
        OnDeviceBuilder.verifyVendor(source);
        KeyStore ks=KeyStore.getInstance("PKCS12");
        char[] pass="temporary-test-only".toCharArray();
        try(InputStream in=new FileInputStream(args[3])) {ks.load(in,pass);}
        File parts=new File(root,"signed");
        if(!parts.mkdir()) throw new IOException("test directory");
        File[] signed={new File(parts,"com.chess.apk"),new File(parts,"config.arm64_v8a.apk"),new File(parts,"config.xxhdpi.apk")};
        java.nio.file.Files.copy(base.toPath(),signed[0].toPath());
        for(int i=1;i<signed.length;i++)
            ApkRepacker.create(source[i],new File(parts,"unsigned-"+i+".apk"),signed[i],Collections.emptyMap(),
                (PrivateKey)ks.getKey("test",pass),(X509Certificate)ks.getCertificate("test"));
        String[] hashes=new String[signed.length];
        for(int i=0;i<signed.length;i++)hashes[i]=ApkRepacker.digest(signed[i]);
        File export=new File(root,"test-patched-output.xapk");
        XapkWriter.write(new FileOutputStream(export),signed,hashes,280179,"4.10.37-googleplay");
        try(ZipFile zip=new ZipFile(export)) {
            if(zip.size()!=4 || zip.getEntry("manifest.json")==null) throw new AssertionError("export layout");
            for(int i=0;i<signed.length;i++)
                if(!hashes[i].equals(ApkRepacker.digest(zip.getInputStream(zip.getEntry(signed[i].getName())))))
                    throw new AssertionError("export changed "+signed[i].getName());
        }
        System.out.println("Original XAPK inspected, both configuration splits signed, output XAPK exported, all split hashes match.");
    }
}
