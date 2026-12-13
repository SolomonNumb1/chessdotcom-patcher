package local.botpatcher;

import java.io.*;
import java.util.*;
import java.util.zip.*;
import org.json.JSONObject;

/** Coach resources plus pinned DEX for the original build. */
final class CoachPreviewBundle {
    static final String FILE = "coach-card-preview.zip";
    private static final String PREFIX = "assets/local-coach/v1/";
    private static final Set<String> DEX = new HashSet<>(Arrays.asList(
            "classes2.dex","classes4.dex","classes5.dex","classes6.dex","classes16.dex"));
    private static final Set<String> ASSETS = new HashSet<>(Arrays.asList(
            PREFIX+"profile.json", PREFIX+"avatar.png", PREFIX+"text.bzp"));

    private static final String CODEC = PREFIX + "coach-codec.bin";
    private static final Set<String> STOCK = new HashSet<>();
    static {
        for(String id : Arrays.asList("Anand","Anna","Ben","Botez","Calvin","Canty","Danny",
                "Drwolf","Generic","Hikaru","Judit","Levy","Magnus","Mittens","Ruben","Sloane","Tania"))
            STOCK.add(PREFIX+"stock-ru/"+id+"_coach.bzp");
    }

    private static IOException bad(String what) { return new IOException("local coach preview: "+what); }
    private static byte[] read(InputStream is, int limit) throws IOException {
        ByteArrayOutputStream data=new ByteArrayOutputStream();
        byte[] buf=new byte[32768];
        for(int n;(n=is.read(buf))!=-1;) {
            if(n<=0||data.size()>limit-n)throw bad("entry size");
            data.write(buf,0,n);
        }
        return data.toByteArray();
    }
    static void apply(InputStream input,File stock,Map<String,byte[]> result) throws Exception {
        load(input,stock,result,true);
    }
    static void applyAdaptive(InputStream input,File stock,Map<String,byte[]> result) throws Exception {
        load(input,stock,result,false);
    }
    private static void load(InputStream input,File stock,Map<String,byte[]> result,boolean pinned) throws Exception {
        Set<String> expected=new HashSet<>(DEX);expected.addAll(ASSETS);
        Map<String,byte[]> staged=new LinkedHashMap<>();
        try(ZipInputStream z=new ZipInputStream(input);ZipFile bas=new ZipFile(stock)) {
            ZipEntry e=z.getNextEntry();
            if(e==null||!"manifest.json".equals(e.getName()))throw bad("missing index");
            JSONObject manifest=new JSONObject(new String(read(z,8192),java.nio.charset.StandardCharsets.UTF_8));
            int schema=manifest.getInt("schema");
            if((schema!=1&&schema!=2)||manifest.getInt("target")!=280171)throw bad("target build");
            if(schema==2) { expected.add(CODEC); expected.addAll(STOCK); }
            JSONObject rows=manifest.getJSONObject("files");
            if(rows.length()!=expected.size())throw bad("index fields");
            while((e=z.getNextEntry())!=null) {
                String n=e.getName();
                if(!expected.contains(n)||staged.containsKey(n)||e.isDirectory())throw bad("unexpected entry");
                JSONObject row=rows.getJSONObject(n);
                int max=DEX.contains(n)?16_000_000:STOCK.contains(n)?8_000_000:n.equals(CODEC)?14:3_000_000;
                int size=row.getInt("size");
                if(size<=0||size>max||(n.equals(CODEC)&&size!=14))throw bad("declared entry size");
                byte[] data=read(z,size);
                if(data.length!=size||!ApkRepacker.digest(data).equals(row.getString("sha256")))
                    throw bad("entry SHA-256");
                if(pinned&&DEX.contains(n)&&!"classes16.dex".equals(n)) {
                    byte[] previous=result.get(n);
                    if (previous==null) {
                        ZipEntry source=bas.getEntry(n);
                        if(source==null||source.getSize()<=0||source.getSize()>max)
                            throw bad("missing prior DEX");
                        try(InputStream s=bas.getInputStream(source)){previous=read(s,max);}
                    }
                    if(!ApkRepacker.digest(previous).equals(row.getString("originalSha256")))
                        throw bad("prior DEX does not match "+n);
                } else if((pinned||!DEX.contains(n))&&(result.containsKey(n)||bas.getEntry(n)!=null)) {
                    throw bad("auxiliary entry collision");
                }
                staged.put(n,data);
            }
        }
        if(!staged.keySet().equals(expected))throw bad("truncated package");
        if(!pinned) {
            byte[] helper=staged.get("classes16.dex");
            for(String n:DEX) staged.remove(n);
            CoachCardTransform.apply(stock,result,helper);
        }
        result.putAll(staged);
    }
}
