package local.botpatcher;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;
import java.util.zip.*;

/** Persistent local coach cards. Package data is separate from application settings. */
final class MyCoaches {
    static final String DIRECTORY="assets/local-coach/v1/";
    static final String LEGACY="f7dfb3d2-51f3-4986-abf5-4e3260a94dc9";
    static final int LIMIT=12, LANG_LIMIT=12, MAX_PROFILE_BYTES=4_000_000, MAX_MEDIA_BYTES=36_000_000;
    private static final Pattern ID=Pattern.compile("7e1c0ac8-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}");
    private MyCoaches() {}
    static final class Profile {
        final String id,name;
        final JSONObject data;
        Profile(JSONObject json) {
            data=json;
            id=json.optString("id");
            name=json.optString("name");
        }
    }
    private static android.content.SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("my_coaches_v1",Context.MODE_PRIVATE);
    }
    static synchronized List<Profile> list(Context c) {
        List<Profile> result=new ArrayList<>();
        String saved=prefs(c).getString("profiles",null);
        try {
            if(saved==null) {
                result.add(new Profile(fresh(LEGACY,c.getString(local.botpatcher.preview.R.string.my_coach_default))));
                CoachMedia.sweepOnce(c,"[]");
                return result;
            }
            JSONArray all=new JSONArray(saved);
            for(int i=0;i<all.length()&&i<LIMIT;i++) {
                Profile p=new Profile(all.getJSONObject(i));
                if(validId(p.id)&&!p.name.isEmpty()) result.add(p);
            }
        } catch(Exception e) { android.util.Log.w("MyCoaches","Cannot read coach profiles",e);return result; }
        CoachMedia.sweepOnce(c,saved);
        return result;
    }
    static boolean russian(Context c) { return prefs(c).getBoolean("russian",true); }
    static boolean setRussian(Context c,boolean on) { return prefs(c).edit().putBoolean("russian",on).commit(); }
    static boolean validId(String id) { return LEGACY.equals(id)||id!=null&&ID.matcher(id).matches(); }
    static String tag(String name) {
        if(name==null || !name.matches("[a-zA-Z]{2,3}(?:[-_][a-zA-Z0-9]{2,8}){0,3}")) return null;
        String t=Locale.forLanguageTag(name.replace('_','-')).toLanguageTag();
        return "und".equals(t)?null:t;
    }
    // Keep this order in sync with CoachText.localized: regional fallback, language,
    // exact selection. Do not lose the priority of the last entry on duplicate tags.
    static List<String> languageOrder(String selected) {
        String language=Locale.forLanguageTag(selected).getLanguage();
        String base="ru".equals(language)?"ru-RU":"en".equals(language)?"en-US":"";
        List<String> order=new ArrayList<>(3);
        if(!base.isEmpty()&&!base.equals(selected))order.add(base);
        if(!language.equals(selected))order.add(language);
        order.add(selected);
        return order;
    }
    static String editorLanguage(JSONObject draft,String system) {
        String forced=tag(draft.optString("lang","auto"));
        if(forced!=null)return forced;
        String selected=tag(system);
        if(selected==null)selected="en-US";
        List<String> order=languageOrder(selected);
        for(int i=order.size()-1;i>=0;i--){
            String key=order.get(i);
            for(String section:Arrays.asList("lines","voice")){
                JSONObject all=draft.optJSONObject(section);
                JSONObject rows=all==null?null:all.optJSONObject(key);
                if(rows!=null&&rows.length()>0)return key;
            }
        }
        return selected;
    }
    static JSONObject object(JSONObject parent,String key) throws Exception {
        JSONObject child=parent.optJSONObject(key);
        if(child!=null)return child;
        child=new JSONObject(); parent.put(key,child); return child;
    }
    static JSONObject fresh(String id,String name) throws Exception {
        return new JSONObject().put("id",id).put("name",name).put("greeting","").put("lang","auto");
    }
    static synchronized JSONObject draft(Context c,String id) throws Exception {
        if(id==null)return fresh("7e1c0ac8"+UUID.randomUUID().toString().substring(8),"");
        for(Profile p:list(c)) if(p.id.equals(id)) return new JSONObject(p.data.toString());
        throw new IOException("coach does not exist");
    }
    static synchronized boolean save(Context c,JSONObject draft) throws Exception {
        Profile changed=new Profile(draft);
        if(!validId(changed.id)||changed.name.trim().isEmpty()||changed.name.length()>40) return false;
        JSONObject lines=object(draft,"lines");
        JSONObject voice=object(draft,"voice");
        if(lines.length()>LANG_LIMIT||voice.length()>LANG_LIMIT) return false;
        int clips=0;
        for(Iterator<String> it=voice.keys();it.hasNext();)
            if((clips+=voice.getJSONObject(it.next()).length())>1024)return false;
        for(Iterator<String> it=lines.keys();it.hasNext();)
            if(lines.getJSONObject(it.next()).length()>8000)return false;
        List<Profile> all=list(c);
        boolean found=false;
        for(int i=0;i<all.size();i++) if(all.get(i).id.equals(changed.id)) {
            found=true; all.set(i,changed); break;
        }
        if(!found) {
            if(all.size()>=LIMIT)return false;
            all.add(changed);
        }
        // Enforce limits now rather than failing mysteriously only while applying the patch.
        Set<String> seen=new HashSet<>();
        long size=0;
        for(Profile p:all) {
            String image=p.data.optString("avatarBlob","");
            // Every avatar has a distinct packaged path, even when two cards share a PNG.
            if(!image.isEmpty()) size+=mediaLength(c,image);
            JSONObject locales=p.data.optJSONObject("voice");
            if(locales!=null)for(Iterator<String> it=locales.keys();it.hasNext();) {
                JSONObject map=locales.getJSONObject(it.next());
                for(Iterator<String> rows=map.keys();rows.hasNext();) {
                    String file=map.getString(rows.next());
                    if(seen.add(file))size+=mediaLength(c,file);
                }
            }
        }
        return size<=MAX_MEDIA_BYTES&&persist(c,all);
    }
    private static long mediaLength(Context c,String name)throws IOException {
        long size=CoachMedia.file(c,name).length();
        if(size<=0)throw new IOException("missing coach media");
        return size;
    }
    static synchronized Profile saveImported(Context c,JSONObject candidate) throws Exception {
        Set<String> existing=new HashSet<>();
        for(Profile p:list(c)) existing.add(p.id);
        if(existing.size()>=LIMIT) throw new IOException("coach storage limit");
        String id;
        do { id="7e1c0ac8"+UUID.randomUUID().toString().substring(8); } while(existing.contains(id));
        candidate.put("id",id);
        if(!save(c,candidate)) throw new IOException("coach storage limit");
        return new Profile(candidate);
    }
    static synchronized boolean delete(Context c,Profile profile) throws Exception {
        List<Profile> all=list(c);
        return all.removeIf(p->p.id.equals(profile.id))&&persist(c,all);
    }
    private static JSONArray encode(List<Profile> profiles) {
        JSONArray array=new JSONArray();
        for(Profile p:profiles)array.put(p.data);
        return array;
    }
    private static boolean persist(Context c,List<Profile> all) {
        String json=encode(all).toString();
        return json.getBytes(StandardCharsets.UTF_8).length<=MAX_PROFILE_BYTES-64
                &&prefs(c).edit().putString("profiles",json).commit();
    }
    static synchronized Map<String,byte[]> packageFiles(Context c) throws Exception {
        Map<String,byte[]> files=new LinkedHashMap<>();
        JSONArray profiles=new JSONArray();
        int loaded=0;
        for(Profile p:list(c)) {
            JSONObject profile=new JSONObject(p.data.toString());
            String avatar=profile.optString("avatarBlob","");
            profile.remove("avatarBlob");
            if(!avatar.isEmpty()) {
                byte[] data=CoachMedia.verified(c,avatar);
                loaded+=data.length;
                files.put(DIRECTORY+"custom/"+p.id+"/avatar.png",data);
                profile.put("avatar",true);
                if(loaded>MAX_MEDIA_BYTES)throw new IOException("coach avatar storage");
            }
            JSONObject langs=profile.optJSONObject("voice");
            if(langs!=null)for(Iterator<String> it=langs.keys();it.hasNext();) {
                JSONObject lines=langs.getJSONObject(it.next());
                for(Iterator<String> rows=lines.keys();rows.hasNext();) {
                    String f=lines.getString(rows.next()), asset=DIRECTORY+"voice/"+f;
                    if(!files.containsKey(asset)) {
                        byte[] data=CoachMedia.verified(c,f);
                        loaded+=data.length;
                        if(loaded>MAX_MEDIA_BYTES) throw new IOException("coach audio storage");
                        files.put(asset,data);
                    }
                }
            }
            profiles.put(profile);
        }
        // Optional motion must never use space reserved for another avatar or clip.
        for(int i=0;i<profiles.length()&&loaded<MAX_MEDIA_BYTES;i++){
            JSONObject profile=profiles.getJSONObject(i);
            String prefix=DIRECTORY+"custom/"+profile.getString("id")+"/";
            byte[] data=files.get(prefix+"avatar.png");
            if(data==null)continue;
            try {
                byte[] motion=CoachAvatarMotion.entrance(data);
                if(motion!=null&&motion.length<=MAX_MEDIA_BYTES-loaded){
                    loaded+=motion.length;
                    files.put(prefix+"hello.webp",motion);
                    profile.put("avatarMotion",true);
                }
            }catch(IOException|RuntimeException ignored){ /* keep the still image */ }
        }
        byte[] json=new JSONObject().put("schema",3).put("profiles",profiles)
                .put("russian",russian(c)).toString().getBytes(StandardCharsets.UTF_8);
        if(json.length>MAX_PROFILE_BYTES)throw new IOException("coach profile size");
        files.put(DIRECTORY+"profiles.json",json);
        return files;
    }

    static Map<String,byte[]> baseFiles(Context c) throws Exception {
        String[] parts={"en.bzp","ru.bzp"};
        Map<String,byte[]> result=new HashMap<>();
        try(ZipInputStream zip=new ZipInputStream(c.getAssets().open("coach-custom-bases.zip"))) {
            ZipEntry e;
            while((e=zip.getNextEntry())!=null) {
                String n=e.getName();
                if(e.isDirectory()||!Arrays.asList(parts).contains(n)||result.containsKey(DIRECTORY+"custom-base/"+n))
                    throw new IOException("invalid coach base");
                ByteArrayOutputStream bytes=new ByteArrayOutputStream();
                byte[] buffer=new byte[32768];
                for(int r;(r=zip.read(buffer))!=-1;) {
                    if(r<=0||r>8_000_000-bytes.size())throw new IOException("coach base too large");
                    bytes.write(buffer,0,r);
                }
                if(bytes.size()==0)throw new IOException("empty coach base");
                result.put(DIRECTORY+"custom-base/"+n,bytes.toByteArray());
            }
        }
        if(result.size()!=2)throw new IOException("incomplete coach bases");
        return result;
    }
}
