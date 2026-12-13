package local.botpatcher;

import android.content.Context;
import org.json.*;
import java.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.regex.*;
import java.util.zip.*;

final class CoachPhraseCatalog {
    private static final Pattern ARG=Pattern.compile("%[^\\s%]+%");
    private static final Pattern MARKUP=Pattern.compile("</?[A-Za-z][^<>]*>");
    final Map<String,Phrase> exact=new LinkedHashMap<>();
    final Map<String,List<Phrase>> events=new TreeMap<>();
    static final class Phrase {
        final String id,en,ru;
        Phrase(String id,String en,String ru){this.id=id;this.en=en;this.ru=ru;}
        String original(String tag){return tag.toLowerCase(Locale.ROOT).startsWith("ru")?ru:en;}
    }

    static CoachPhraseCatalog read(Context c) throws Exception {
        byte[] raw;
        try(ZipInputStream zip=new ZipInputStream(c.getAssets().open("coach-speech-index.zip"))) {
            ZipEntry e=zip.getNextEntry();
            if(e==null||e.isDirectory()||!"index.json".equals(e.getName())) throw new IOException("coach index");
            raw=CoachMedia.read(zip,16_000_000);
        }
        JSONObject parsed=new JSONObject(new String(raw,StandardCharsets.UTF_8));
        if(parsed.length()!=37435) throw new IOException("coach index inventory");
        CoachPhraseCatalog catalog=new CoachPhraseCatalog();
        for(Iterator<String> it=parsed.keys();it.hasNext();) {
            String id=it.next();
            JSONArray row=parsed.getJSONArray(id);
            if(id.length()>320||row.length()!=2)throw new IOException("invalid coach index row");
            Phrase phrase=new Phrase(id,row.getString(0),row.getString(1));
            catalog.exact.put(id,phrase);
            if(id.startsWith("botchat-")&&id.matches(".*-[0-9]+")) {
                String group=id.substring(0,id.lastIndexOf('-'));
                catalog.events.computeIfAbsent(group,k->new ArrayList<>()).add(phrase);
            }
        }
        for(List<Phrase> variants:catalog.events.values())
            variants.sort(Comparator.comparingInt(p->Integer.parseInt(p.id.substring(p.id.lastIndexOf('-')+1))));
        return catalog;
    }

    static boolean valid(Phrase phrase,String tag,String value) {
        if(value.length()>1600)return false;
        if(value.isEmpty())return true;
        String original=phrase.original(tag);
        for(int i=0;i<value.length();i++) {
            char c=value.charAt(i);
            if(Character.isISOControl(c)&&c!='\n'&&c!='\r'&&c!='\t')return false;
        }
        for(char symbol:new char[]{'%','*','<','>'})
            if(count(original,symbol)!=count(value,symbol))return false;
        return tokens(original,ARG,true).equals(tokens(value,ARG,true))
                &&tokens(original,MARKUP,false).equals(tokens(value,MARKUP,false));
    }
    private static int count(String text,char target) {
        int n=0; for(int i=0;i<text.length();i++)if(text.charAt(i)==target)n++; return n;
    }
    private static List<String> tokens(String text,Pattern pattern,boolean sort) {
        List<String> found=new ArrayList<>();
        Matcher matcher=pattern.matcher(text);
        while(matcher.find())found.add(matcher.group());
        if(sort)Collections.sort(found);
        return found;
    }
}
