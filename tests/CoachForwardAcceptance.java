package local.botpatcher;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.nio.file.*;
import java.security.*;
import java.security.cert.X509Certificate;
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction;

public final class CoachForwardAcceptance {
    public static void main(String[] args) throws Exception {
        File root=new File(args[0]);
        File[] source={new File(root,"com.chess.apk"),new File(root,"config.arm64_v8a.apk"),new File(root,"config.xxhdpi.apk")};
        if(XapkInput.extract(new FileInputStream(args[1]),root,source)!=280179) throw new AssertionError("wrong archive");
        OnDeviceBuilder.verifyVendor(source);
        if(!BetaProfile.matches(280179,source)) throw new AssertionError("unverified beta");
        if(!OnDeviceBuilder.sameCoachEngine(source[1])) throw new AssertionError("changed engine");
        Map<String,byte[]> code=BetaFixture.load(args[2], source[0]);
        Set<String> expected = new HashSet<>();
        try(ZipFile coach=new ZipFile(args[3])) {
            byte[] helper=coach.getInputStream(coach.getEntry("classes16.dex")).readAllBytes();
            for (var c : new DexBackedDexFile(null, helper).getClasses()) expected.add(c.getType());
            if (!expected.containsAll(List.of("Llocal/chesscoach/LocalCoach;", "Llocal/chesscoach/StockCoachRu;")))
                throw new AssertionError("missing coach entry point or Russian helper");
            CoachCardTransform.apply(source[0],code,helper);
            for(Enumeration<? extends ZipEntry> it=coach.entries();it.hasMoreElements();) {
                ZipEntry e=it.nextElement();
                if(e.getName().startsWith("assets/local-coach/v1/")) code.put(e.getName(),coach.getInputStream(e).readAllBytes());
            }
        }
        code.put("assets/local-coach/v1/profiles.json",
            "{\"schema\":2,\"russian\":true,\"profiles\":[{\"id\":\"7e1c0ac8-eef7-41e6-ba00-0c1e650af373\",\"name\":\"Smoke\",\"greeting\":\"Hello\"}]}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        long assets=code.keySet().stream().filter(n->n.contains("/stock-ru/")).count();
        if(assets!=17) throw new AssertionError("Russian inventory");
        Set<String> relevant=new HashSet<>();
        HashMap<String,Integer> hooks=new HashMap<>();
        boolean req=false;
        for(var e:code.entrySet()) if(e.getKey().endsWith(".dex")) {
            for(var c:new DexBackedDexFile(null,e.getValue()).getClasses()) {
                if(c.getType().startsWith("Llocal/chesscoach/")&&!relevant.add(c.getType())) throw new AssertionError("duplicate helper");
                if(c.getType().equals("Lcom/chess/features/versusbots/chat/b$a$b;")) {
                    Set<String> shape=new HashSet<>();
                    for(var m:c.getMethods()) if(m.getParameterTypes().isEmpty()&&m.getReturnType().equals("Ljava/lang/String;"))shape.add(m.getName());
                    for(var f:c.getFields()) if(f.getType().equals("Ljava/lang/String;")) shape.add(f.getName()); req=shape.contains("a")&&shape.contains("b");
                }
                for(var m:c.getMethods()) if(m.getImplementation()!=null)
                    for(var i:m.getImplementation().getInstructions()) if(i instanceof ReferenceInstruction x) {
                        String ref=x.getReference().toString();
                        if(ref.startsWith("Llocal/chesscoach/LocalCoach;->")) {
                            String name=ref.substring(ref.indexOf("->")+2);
                            int at=name.indexOf("(");
                            if(at>0)hooks.merge(name.substring(0,at),1,Integer::sum);
                        }
                    }
            }
        }
        if(!req||!relevant.equals(expected)||hooks.getOrDefault("cards",0)!=4
            ||hooks.getOrDefault("speech",0)!=3||hooks.getOrDefault("serviceId",0)<6) throw new AssertionError(hooks);
        System.out.println("Verified 280179 combined hooks: "+hooks);
        KeyStore ks=KeyStore.getInstance("PKCS12");
        char[] pass="temporary-test-only".toCharArray();
        try(InputStream in=new FileInputStream(args[4])) {ks.load(in,pass);}
        File patched=new File(root,"test-patched-base.apk");
        ApkRepacker.create(source[0],new File(root,"test-unsigned.apk"),patched,code,
                (PrivateKey)ks.getKey("test",pass),(X509Certificate)ks.getCertificate("test"));
        try(ZipFile z=new ZipFile(patched)) {
            if(z.getEntry("assets/local-coach/v1/profiles.json")==null || z.getEntry("assets/local-coach/v1/stock-ru/Levy_coach.bzp")==null)
                throw new AssertionError("Patched archive contents");
        }
        System.out.println("Actual 280179 XAPK extracted, vendor verified, coach hooks applied, patched base rebuilt and signed.");
    }
}
