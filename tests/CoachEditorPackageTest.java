package local.botpatcher;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.nio.file.*;
import java.security.*;
import java.security.cert.X509Certificate;
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction;

public final class CoachEditorPackageTest {
    public static void main(String[] args) throws Exception {
        File root=new File(args[0]);
        File[] source={new File(root,"com.chess.apk"),new File(root,"config.arm64_v8a.apk"),new File(root,"config.xxhdpi.apk")};
        if(XapkInput.extract(new FileInputStream(args[1]),root,source)!=280179) throw new AssertionError("wrong archive");
        OnDeviceBuilder.verifyVendor(source);
        if(!BetaProfile.matches(280179,source)) throw new AssertionError("unverified beta");
        if(!OnDeviceBuilder.sameCoachEngine(source[1])) throw new AssertionError("changed engine");
        Map<String,byte[]> code=BetaFixture.load(args[2], source[0]);
        try(ZipFile coach=new ZipFile(args[3])) {
            byte[] helper=coach.getInputStream(coach.getEntry("classes16.dex")).readAllBytes();
            CoachCardTransform.apply(source[0],code,helper);
            for(Enumeration<? extends ZipEntry> it=coach.entries();it.hasMoreElements();) {
                ZipEntry e=it.nextElement();
                if(e.getName().startsWith("assets/local-coach/v1/")) code.put(e.getName(),coach.getInputStream(e).readAllBytes());
            }
        }
        CoachAudioTransform.apply(source[0],code);
        String dir="assets/local-coach/v1/",id="7e1c0ac8-eef7-41e6-ba00-0c1e650af373";
        try(ZipFile bases=new ZipFile(args[4])) {
            for(String path:Arrays.asList("en.bzp","ru.bzp"))
                code.put(dir+"custom-base/"+path,bases.getInputStream(bases.getEntry(path)).readAllBytes());
        }
        byte[] wav=Files.readAllBytes(new File(root,"regression.wav").toPath());
        String clip=ApkRepacker.digest(wav)+".wav";
        if(!"wav".equals(CoachMedia.voiceExtension(wav)))throw new AssertionError("audio detection");
        code.put(dir+"voice/"+clip,wav);
        code.put(dir+"custom/"+id+"/avatar.png",code.get(dir+"avatar.png"));
        code.put(dir+"profiles.json",
          ("{\"schema\":3,\"profiles\":[{\"id\":\""+id+"\",\"name\":\"Smoke\",\"lang\":\"en-US\",\"avatar\":true,"
           +"\"lines\":{\"en-US\":{\"botchat-player_starts-5\":\"One original test speech line.\"},"
           +"\"ru-RU\":{\"botchat-player_starts-5\":\"Unique Russian test line.\"}},"
           +"\"voice\":{\"en-US\":{\"botchat-player_starts-5\":\""+clip+"\"}}}]}")
          .getBytes(java.nio.charset.StandardCharsets.UTF_8));
        Set<String> definitions=new HashSet<>();
        int play=0;
        for(var e:code.entrySet())if(e.getKey().endsWith(".dex"))
            for(var c:new DexBackedDexFile(null,e.getValue()).getClasses()) {
                if(c.getType().startsWith("Llocal/chesscoach/")&&!definitions.add(c.getType()))throw new AssertionError("duplicate coach code");
                if(c.getType().startsWith("Lcom/chess/"))
                    for(var m:c.getMethods())if(m.getImplementation()!=null)
                        for(var i:m.getImplementation().getInstructions())if(i instanceof ReferenceInstruction x
                                &&x.getReference().toString().startsWith("Llocal/chesscoach/CoachAudio;->dispatched("))play++;
            }
        if(play!=3||!definitions.containsAll(Arrays.asList("Llocal/chesscoach/LocalCoach;","Llocal/chesscoach/CoachText;","Llocal/chesscoach/CoachAudio;")))
            throw new AssertionError("expected game audio dispatches "+play+" "+definitions);
        System.out.println("Actual 280179: both coach transforms composed, three pronunciation call sites validated.");
        KeyStore ks=KeyStore.getInstance("PKCS12");
        char[] pass="temporary-test-only".toCharArray();
        try(InputStream in=new FileInputStream(args[5])){ks.load(in,pass);}
        File patched=new File(root,"patched-test-only.apk");
        ApkRepacker.create(source[0],new File(root,"unsigned-test-only.apk"),patched,code,
                (PrivateKey)ks.getKey("test",pass),(X509Certificate)ks.getCertificate("test"));
        try(ZipFile z=new ZipFile(patched)) {
            for(String p:Arrays.asList(dir+"profiles.json",dir+"custom-base/en.bzp",dir+"custom-base/ru.bzp",
                    dir+"custom/"+id+"/avatar.png",dir+"voice/"+clip))
                if(z.getEntry(p)==null||!Arrays.equals(code.get(p),z.getInputStream(z.getEntry(p)).readAllBytes()))
                    throw new AssertionError("missing packaged data "+p);
        }
        System.out.println("Patched 280179 APK signed and inspected: avatar, separate language overrides and exact audio file preserved.");
    }
}
