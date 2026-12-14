package local.botpatcher;

import java.io.*;
import java.util.*;
import java.util.zip.*;
import org.json.JSONObject;

/** Schema 3 carries the source-built helper and receipts for four local DEX transforms. */
final class CoachPreviewBundle {
    static final String FILE = "coach-card-preview.zip";
    private static final String PREFIX = "assets/local-coach/v1/";
    private static final String HELPER = "classes16.dex";
    private static final Set<String> REBUILT = new LinkedHashSet<>(Arrays.asList(
            "classes2.dex","classes4.dex","classes5.dex","classes6.dex"));
    private static final Set<String> DEX = new HashSet<>(REBUILT);
    static { DEX.add(HELPER); }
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
    private static void checkPrior(ZipFile stock, Map<String,byte[]> result, String name,
            JSONObject row) throws Exception {
        byte[] previous = result.get(name);
        String hash;
        if (previous != null) {
            hash = ApkRepacker.digest(previous);
        } else {
            ZipEntry source = stock.getEntry(name);
            if (source == null || source.getSize() <= 0 || source.getSize() > 16_000_000)
                throw bad("missing prior DEX");
            try (InputStream stream = stock.getInputStream(source)) {
                hash = ApkRepacker.digest(read(stream, (int)source.getSize()));
            }
        }
        if (!hash.equals(row.getString("originalSha256"))) throw bad("prior DEX does not match " + name);
    }

    private static void rebuildPinned(File stock, Map<String,byte[]> result,
            Map<String,byte[]> staged, JSONObject rows) throws Exception {
        // Never publish changes unless all slots have the original pinned byte representation.
        Map<String,byte[]> rebuilt = new LinkedHashMap<>(result);
        CoachCardTransform.apply(stock, rebuilt, staged.get(HELPER));
        Set<String> changed = new HashSet<>();
        for (Map.Entry<String,byte[]> e : rebuilt.entrySet())
            if (e.getValue() != result.get(e.getKey())) changed.add(e.getKey());
        if (!changed.equals(DEX) || !rebuilt.keySet().containsAll(result.keySet())
                || rebuilt.get(HELPER) != staged.get(HELPER)) throw bad("unexpected rebuilt coach slots");
        for (String name : REBUILT) {
            byte[] bytes = rebuilt.get(name);
            JSONObject row = rows.getJSONObject(name);
            if (bytes.length != row.getInt("size")
                    || !ApkRepacker.digest(bytes).equals(row.getString("sha256")))
                throw bad("rebuilt DEX does not match " + name);
        }
        // Keep the legacy archive's order, including classes6 before the stock locales.
        Map<String,byte[]> ordered = new LinkedHashMap<>();
        for (Map.Entry<String,byte[]> entry : staged.entrySet()) {
            ordered.put(entry.getKey(), entry.getValue());
            if (HELPER.equals(entry.getKey()))
                for (String slot : REBUILT) ordered.put(slot, rebuilt.get(slot));
        }
        staged.clear();
        staged.putAll(ordered);
    }

    private static void load(InputStream input,File stock,Map<String,byte[]> result,boolean pinned) throws Exception {
        Set<String> expected=new HashSet<>(DEX);expected.addAll(ASSETS);
        Map<String,byte[]> staged=new LinkedHashMap<>();
        JSONObject rows;
        boolean compact;
        try(ZipInputStream z=new ZipInputStream(input);ZipFile bas=new ZipFile(stock)) {
            ZipEntry e=z.getNextEntry();
            if(e==null||!"manifest.json".equals(e.getName()))throw bad("missing index");
            JSONObject manifest=new JSONObject(new String(read(z,8192),java.nio.charset.StandardCharsets.UTF_8));
            int schema=manifest.getInt("schema");
            if((schema<1||schema>3)||manifest.getInt("target")!=280171)throw bad("target build");
            if(schema>=2) { expected.add(CODEC); expected.addAll(STOCK); }
            rows=manifest.getJSONObject("files");
            if(rows.length()!=expected.size())throw bad("index fields");
            compact = schema == 3;
            if (compact) {
                expected.removeAll(REBUILT);
                for (String name : REBUILT) {
                    JSONObject row = rows.getJSONObject(name);
                    int size = row.getInt("size");
                    if (size <= 112 || size > 16_000_000
                            || !row.getString("sha256").matches("[a-f0-9]{64}")
                            || !row.getString("originalSha256").matches("[a-f0-9]{64}"))
                        throw bad("invalid coach receipt");
                    if (pinned) checkPrior(bas, result, name, row);
                }
            }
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
                if(pinned && REBUILT.contains(n)) {
                    checkPrior(bas, result, n, row);
                } else if((pinned||!DEX.contains(n))&&(result.containsKey(n)||bas.getEntry(n)!=null)) {
                    throw bad("auxiliary entry collision");
                }
                staged.put(n,data);
            }
        }
        if(!staged.keySet().equals(expected))throw bad("truncated package");
        if(!pinned) {
            byte[] helper=staged.get(HELPER);
            for(String n:DEX) staged.remove(n);
            CoachCardTransform.apply(stock,result,helper);
        } else if (compact) {
            rebuildPinned(stock, result, staged, rows);
        }
        result.putAll(staged);
    }
}
