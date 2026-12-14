package local.chesscoach;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.Iterator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;
import org.json.JSONObject;

/** Local text envelope operations. Does not read the user's account or touch the network. */
final class CoachText {
    private static final Pattern LOCALE = Pattern.compile("[a-zA-Z]{2,3}(?:[-_][a-zA-Z0-9]{2,8}){0,3}");
    private static final Pattern START = Pattern.compile("botchat-(computer|player)_starts-[0-9]+");
    private static final Pattern ARG = Pattern.compile("%[^\\s%]+%");
    private static final Pattern MARKUP = Pattern.compile("</?[A-Za-z][^<>]*>");
    private static final Pattern CLIP = Pattern.compile("[0-9a-f]{64}[.](?:wav|ogg|mp3|m4a|aac)");
    static final int MAX_BASE = 3_000_000;
    static final int MAX_PROFILES = 4_000_000;
    private static final int MAX_LINE = 1_600;
    private static final int MAX_RENDERED = 8_000_000;
    private static final int MAX_INFLATED = 16_000_000;
    private CoachText() {}

    static String locale(String candidate) {
        if (candidate == null || !LOCALE.matcher(candidate).matches()) return "";
        Locale parsed = Locale.forLanguageTag(candidate.replace('_', '-'));
        String tag = parsed.toLanguageTag();
        return parsed.getLanguage().isEmpty() || "und".equals(tag) ? "" : tag;
    }

    static String language(String bcp47) { return Locale.forLanguageTag(bcp47).getLanguage(); }

    static String base(String bcp47) { return "ru".equals(language(bcp47)) ? "ru" : "en"; }

    static Map<String,String> localized(JSONObject profile, String key, String selected) {
        JSONObject sections = profile.optJSONObject(key);
        if (sections == null || sections.length() > 48 || selected.isEmpty()) return Collections.emptyMap();
        String language = language(selected), baseline = "";
        if ("ru".equals(language)) baseline = "ru-RU";
        else if ("en".equals(language)) baseline = "en-US";
        Map<String,String> result = new LinkedHashMap<>();
        boolean voice = "voice".equals(key);
        Map<String,String> selectedText = null;
        for (String layer : new String[]{baseline.equals(selected) ? "" : baseline,
                language.equals(selected) ? "" : language, selected}) {
            if (layer.isEmpty()) continue;
            if (!voice || layer.equals(selected)) {
                merge(result, sections, layer);
                continue;
            }
            // A more specific text override must not speak a different, inherited
            // sentence. Compare each clip against the text of its source locale,
            // including that locale's own fallback. Exact recordings still win.
            Map<String,String> inherited = new LinkedHashMap<>();
            merge(inherited, sections, layer);
            if (inherited.isEmpty()) continue;
            if (selectedText == null) selectedText = localized(profile, "lines", selected);
            Map<String,String> sourceText = localized(profile, "lines", layer);
            String greeting = profile.optString("greeting", "").trim();
            for (Map.Entry<String,String> clip : inherited.entrySet()) {
                String id = clip.getKey();
                String from = sourceText.get(id), to = selectedText.get(id);
                // Legacy profiles use their greeting for unedited, plain opening lines.
                if (!greeting.isEmpty() && START.matcher(id).matches() && safe("",greeting)) {
                    if (from == null) from = greeting;
                    if (to == null) to = greeting;
                }
                // Both null means the native line is unchanged within this language.
                String spoken = CoachAudio.matchKey(from);
                if (java.util.Objects.equals(from, to)
                        || (spoken != null && spoken.equals(CoachAudio.matchKey(to))))
                    result.put(id, clip.getValue());
            }
        }
        return result;
    }

    private static void merge(Map<String,String> result, JSONObject sections, String need) {
        for (Iterator<String> it=sections.keys(); it.hasNext();) {
            String tag = it.next();
            if (!need.equals(locale(tag))) continue;
            JSONObject table = sections.optJSONObject(tag);
            if (table == null || table.length() > 8_000) continue;
            for (Iterator<String> keys=table.keys(); keys.hasNext();) {
                String id = keys.next();
                Object value = table.opt(id);
                if (id.length() <= 256 && value instanceof String
                        && !((String)value).trim().isEmpty() && ((String)value).length() <= MAX_LINE)
                    result.put(id,(String)value);
            }
        }
    }

    private static final String SWITCHED = "UserExperience-SwitchedCoach-Self-";
    static final class Opening {
        final String text, clip;
        Opening(String text,String clip){ this.text=text; this.clip=clip; }
    }

    // Existing exported profiles keep working. They already contain one or more
    // opening lines and clips, so no migration or duplicate profile is necessary.
    static Opening opening(String greeting, Map<String,String> lines, Map<String,String> clips) {
        String fallback=null;
        for (String who : new String[]{"player","computer"}) for(int i=1;i<=6;i++){
            String id="botchat-"+who+"_starts-"+i;
            String value=lines.get(id), clip=clips.get(id);
            if(value==null||!safe("",value)||!greeting.isEmpty()&&!greeting.equals(value)) continue;
            if(clip!=null&&CLIP.matcher(clip).matches()) return new Opening(value,clip);
            if(fallback==null)fallback=value;
        }
        if(!greeting.isEmpty()&&safe("",greeting)) return new Opening(greeting,null);
        return fallback==null?null:new Opening(fallback,null);
    }

    static String mix(String encoded,byte[] key,String greeting,Map<String,String> overrides,
                      Map<String,String> configuredClips,Map<String,String> textForAudio,
                      Map<String,String> playableClips) throws Exception {
        if (greeting.isEmpty() && overrides.isEmpty() && configuredClips.isEmpty()) return encoded;
        JSONObject data = new JSONObject(new String(decode(encoded,key),StandardCharsets.UTF_8));
        JSONObject lines = data.getJSONObject("speech_map");
        boolean changed = false;
        if (!greeting.isEmpty()) {
            for (Iterator<String> it=lines.keys(); it.hasNext();) {
                String id=it.next();
                if (START.matcher(id).matches() && safe(lines.getString(id),greeting)) {
                    lines.put(id,greeting);
                    changed=true;
                }
            }
        }
        for (Map.Entry<String,String> entry:overrides.entrySet()) {
            String id=entry.getKey(), replacement=entry.getValue();
            Object old = lines.opt(id);
            if (old instanceof String && safe((String)old,replacement)) {
                lines.put(id,replacement);
                changed=true;
            }
        }
        Opening startup=opening(greeting,overrides,configuredClips);
        if(startup!=null){
            Map<String,String> withAliases=new LinkedHashMap<>(configuredClips);
            for(int i=1;i<=7;i++){
                String id=SWITCHED+i;
                Object old=lines.opt(id);
                if(!(old instanceof String)||overrides.containsKey(id)
                        ||configuredClips.containsKey(id)) continue;
                // This known family has no placeholders or tags. One variant
                // decorates a stock word with asterisks; custom plain text
                // intentionally does not inherit that emphasis.
                String plain=((String)old).replace("*","");
                if(!safe(plain,startup.text)) continue;
                lines.put(id,startup.text);
                if(startup.clip!=null) withAliases.put(id,startup.clip);
                changed=true;
            }
            configuredClips=withAliases;
        }
        Map<String,String> candidateIds=new LinkedHashMap<>(), candidateFiles=new LinkedHashMap<>();
        Set<String> ambiguous=new HashSet<>();
        for(Map.Entry<String,String> entry:configuredClips.entrySet()) {
            String id=entry.getKey(), file=entry.getValue();
            if(!CLIP.matcher(file).matches() || !lines.has(id)) continue;
            String rendered=CoachAudio.matchKey(lines.optString(id,""));
            if(rendered==null || rendered.isEmpty()) continue;
            String previous=candidateFiles.putIfAbsent(rendered,file);
            if(previous!=null && !previous.equals(file)) ambiguous.add(rendered);
            candidateIds.putIfAbsent(rendered,id);
        }
        // Native playback receives rendered text, not the original speech ID.
        // Match only when every indistinguishable emitted row owns the same clip.
        if(!candidateIds.isEmpty()) {
            for(Iterator<String> it=lines.keys();it.hasNext();) {
                String id=it.next();
                String rendered=CoachAudio.matchKey(lines.optString(id,""));
                String file=rendered==null?null:candidateFiles.get(rendered);
                if(file!=null && !file.equals(configuredClips.get(id))) ambiguous.add(rendered);
            }
            for(Map.Entry<String,String> candidate:candidateIds.entrySet()) {
                String rendered=candidate.getKey(), id=candidate.getValue();
                if(ambiguous.contains(rendered)) continue;
                textForAudio.put(id,lines.optString(id,"").trim());
                playableClips.put(id,candidateFiles.get(rendered));
            }
        }
        return changed ? encode(data.toString().getBytes(StandardCharsets.UTF_8),key) : encoded;
    }

    static boolean safe(String original,String replacement) {
        if (replacement.length() > MAX_LINE || replacement.trim().isEmpty()) return false;
        for (int i=0;i<replacement.length();i++) {
            char c=replacement.charAt(i);
            if (Character.isISOControl(c) && c!='\n' && c!='\r' && c!='\t') return false;
        }
        if (count(original,'%')!=count(replacement,'%') || count(original,'*')!=count(replacement,'*')
                || count(original,'<')!=count(replacement,'<') || count(original,'>')!=count(replacement,'>'))
            return false;
        return tokens(original,ARG,true).equals(tokens(replacement,ARG,true))
                && tokens(original,MARKUP,false).equals(tokens(replacement,MARKUP,false));
    }
    private static int count(String s,char c) {
        int n=0;
        for (int i=0;i<s.length();i++) if(s.charAt(i)==c) n++;
        return n;
    }
    private static List<String> tokens(String s,Pattern regex,boolean sort) {
        List<String> out=new ArrayList<>();
        Matcher m=regex.matcher(s);
        while(m.find()) out.add(m.group());
        if (sort) Collections.sort(out);
        return out;
    }

    private static void xor(byte[] value,byte[] key) {
        if(key==null || key.length!=14) throw new IllegalArgumentException("coach codec");
        for(int i=0;i<value.length;i++) value[i]^=key[i%key.length];
    }
    static byte[] decode(String encoded,byte[] key) throws Exception {
        if(encoded.length()>MAX_RENDERED) throw new IllegalArgumentException("coach asset size");
        byte[] wrapped=Base64.getDecoder().decode(encoded.trim());
        if(wrapped.length<=8) throw new IllegalArgumentException("coach envelope");
        xor(wrapped,key);
        long size=0;
        for(int i=0;i<8;i++) size|=(long)(wrapped[i]&255)<<(8*i);
        if(size<=0||size>MAX_INFLATED) throw new IllegalArgumentException("coach envelope size");
        try(InflaterInputStream z=new InflaterInputStream(new ByteArrayInputStream(wrapped,8,wrapped.length-8));
                ByteArrayOutputStream dst=new ByteArrayOutputStream()) {
            byte[] buf=new byte[8192];
            for(int n;(n=z.read(buf))!=-1;) {
                if(n<=0||size-dst.size()<n) throw new IllegalArgumentException("coach envelope length");
                dst.write(buf,0,n);
            }
            if(dst.size()!=size) throw new IllegalArgumentException("coach payload length");
            return dst.toByteArray();
        }
    }
    static String encode(byte[] replacement,byte[] key) throws Exception {
        if(replacement.length<=0 || replacement.length>MAX_INFLATED) throw new IllegalArgumentException("coach payload limit");
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        for(int i=0;i<8;i++) out.write((int)(((long)replacement.length>>>(8*i))&255));
        try(DeflaterOutputStream z=new DeflaterOutputStream(out)) { z.write(replacement); }
        byte[] result=out.toByteArray();
        xor(result,key);
        String encoded=Base64.getEncoder().encodeToString(result);
        if(encoded.length()>MAX_RENDERED) throw new IllegalArgumentException("coach envelope limit");
        return encoded;
    }
}
