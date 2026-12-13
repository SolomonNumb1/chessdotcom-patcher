package local.chesscoach;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.LocaleList;
import android.util.Log;
import com.chess.coach.Coach;
import com.chess.coach.CoachCategory;
import com.chess.coach.VoicePhrase;
import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONObject;

/** Runtime helper loaded in the patched Android client. No network calls. */
public final class LocalCoach {
    private static final String DIRECTORY = "local-coach/v1/";
    private static final String PREFS = "local_chesscoach_v1";
    private static final String LEGACY = "f7dfb3d2-51f3-4986-abf5-4e3260a94dc9";
    private static final String TEXT = "Local_MyCoach";
    private static final String BASE = "6ddf1ca2-ff6c-11ef-baea-5dc78a000edb";
    private static volatile Context app;
    private static volatile Map<String, Coach> custom = Collections.emptyMap();
    private static volatile Map<String, JSONObject> profiles = Collections.emptyMap();
    private static volatile String text;
    private static byte[] codec;
    private static String cachedId, cachedText;
    private static Map<String,String> cachedSpoken=Collections.emptyMap(), cachedClips=Collections.emptyMap();
    private LocalCoach() {}

    static byte[] read(InputStream in, int maximum) throws Exception {
        try(ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            for(int n;(n=in.read(buf))!=-1;) {
                if(n<=0 || n>maximum-out.size()) throw new IllegalArgumentException("oversize coach asset");
                out.write(buf,0,n);
            }
            return out.toByteArray();
        }
    }

    private static byte[] asset(Context c, String name, int maximum) throws Exception {
        try (InputStream in = c.getAssets().open(DIRECTORY + name)) {
            return read(in,maximum);
        }
    }
    private static String utf8(byte[] bytes) { return new String(bytes,StandardCharsets.UTF_8); }
    private static boolean present(Context c,String asset) {
        try(InputStream ignored=c.getAssets().open(DIRECTORY+asset)) { return true; }
        catch(Exception ex) { return false; }
    }

    private static String effectiveLocale(Context c,JSONObject profile) {
        // Old local coaches used Russian independently of the app language.
        if (profile.optInt("_legacy",0)!=0) return "ru-RU";
        String requested=CoachText.locale(profile.optString("lang","auto"));
        if(!requested.isEmpty()) return requested;
        LocaleList system=c.getResources().getConfiguration().getLocales();
        if(!system.isEmpty()) {
            String tag=CoachText.locale(system.get(0).toLanguageTag());
            if(!tag.isEmpty())return tag;
        }
        return "en-US";
    }
    private static void add(Context c,Map<String,Coach> rows,Map<String,JSONObject> byText,JSONObject profile) {
        String id=profile.optString("id",""), name=profile.optString("name","").trim();
        if (!isLocalId(id) || !UUID.fromString(id).toString().equals(id) || rows.containsKey(id)
                || name.isEmpty() || name.length()>40) return;
        String avatar = "avatar.png";
        String override="custom/"+id+"/avatar.png";
        if (profile.optBoolean("avatar",false) && present(c,override)) avatar=override;
        avatar = "file:///android_asset/" + DIRECTORY + avatar;
        String motion="custom/"+id+"/hello.webp";
        String mainImage=profile.optBoolean("avatarMotion",false)&&present(c,motion)
                ? "file:///android_asset/"+DIRECTORY+motion : avatar;
        String tid = LEGACY.equals(id) ? TEXT : TEXT + "_" + id.replace("-","");
        // Keep the engine locale in a tested language. Non-base languages replace exact
        // text IDs locally against the English base without making a network request.
        String locale = "ru".equals(CoachText.base(effectiveLocale(c,profile)))?"ru-RU":"en-US";
        rows.put(id,new Coach(name,name,id,mainImage,avatar,null,locale,tid,
                    "LocalCoach",null,Collections.emptyList(),false,null,null,false));
        byText.put(tid,profile);
    }

    public static synchronized void attach(Context c) {
        if (app != null || c == null) return;
        Context target = c.getApplicationContext();
        if (target == null) target = c;
        try {
            Map<String,Coach> rows = new LinkedHashMap<>();
            Map<String,JSONObject> byText = new LinkedHashMap<>();
            text = utf8(asset(target,"text.bzp",CoachText.MAX_BASE));
            if (text.isEmpty()) throw new IllegalArgumentException("empty coach asset");
            try {
                JSONObject profile = new JSONObject(utf8(asset(target,"profiles.json",CoachText.MAX_PROFILES)));
                int schema=profile.getInt("schema");
                if(schema!=2 && schema!=3) throw new IllegalArgumentException("coach profiles schema");
                codec=asset(target,"coach-codec.bin",14);
                if (codec.length!=14) throw new IllegalArgumentException("coach text codec");
                JSONArray list=profile.getJSONArray("profiles");
                if(list.length()>12) throw new IllegalArgumentException("too many coach profiles");
                for(int i=0;i<list.length();i++) {
                    JSONObject row=list.getJSONObject(i);
                    row.put("_legacy",schema==2?2:0);
                    add(target,rows,byText,row);
                }
            } catch(FileNotFoundException legacy) {
                JSONObject profile = new JSONObject(utf8(asset(target,"profile.json",16384)));
                if(profile.getInt("schema")==1) {
                    profile.put("id",LEGACY).put("_legacy",1);
                    add(target,rows,byText,profile);
                }
            }
            profiles=Collections.unmodifiableMap(byText);
            custom=Collections.unmodifiableMap(rows);
        } catch (Exception ex) {
            text = null;
            Log.w("LocalChessCoach", "Local coach package unavailable", ex);
        } finally {
            app=target;
        }
        Coach chosen=selectedLocal();
        CoachAudio.select(chosen==null?null:chosen.getId());
    }

    private static SharedPreferences prefs() {
        return app == null ? null : app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
    /** Called only by the two coach selection screens, never by serializers. */
    public static List<CoachCategory> cards(List<CoachCategory> original) {
        Map<String,Coach> local = custom;
        if (original == null || original.isEmpty() || local.isEmpty()) return original;
        for (CoachCategory category : original) {
            for (Coach coach : category.getCoaches()) if (isLocal(coach)) return original;
        }
        List<CoachCategory> result = new ArrayList<>(original.size()+1);
        String label="\u041c\u043e\u0438 \u0442\u0440\u0435\u043d\u0435\u0440\u044b";
        if(app!=null && !"ru".equals(app.getResources().getConfiguration().getLocales().get(0).getLanguage()))
            label="My Coaches";
        result.add(new CoachCategory(label, new ArrayList<>(local.values())));
        result.addAll(original);
        return result;
    }

    public static boolean isLocal(Coach coach) { return coach != null && isLocalId(coach.getId()); }
    public static boolean isLocalId(String value) {
        return value!=null && (LEGACY.equals(value) || value.matches("7e1c0ac8-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}"));
    }
    public static String serviceId(String value) { return isLocalId(value) ? BASE : value; }

    /** Only UI/repository selections update this device-only flag. */
    public static void onSelect(Coach coach) {
        SharedPreferences p = prefs();
        if (p != null && coach != null) {
            boolean local=isLocal(coach);
            p.edit().putString("coachId",local?coach.getId():"").putBoolean("active",local).apply();
            CoachAudio.select(local?coach.getId():null);
        }
    }
    private static Coach selectedLocal() {
        SharedPreferences p=prefs();
        if(p==null) return null;
        return custom.get(p.getString("coachId",p.getBoolean("active",false)?LEGACY:""));
    }
    public static boolean active() { return selectedLocal()!=null; }
    public static Coach selected(Coach official) {
        Coach local=selectedLocal();
        return local==null?official:local;
    }

    private static CoachText.Opening intro(Context c,String id) {
        for(JSONObject profile:profiles.values()) {
            if(!id.equals(profile.optString("id"))) continue;
            String locale=effectiveLocale(c,profile);
            return CoachText.opening(profile.optString("greeting","").trim(),
                    CoachText.localized(profile,"lines",locale),CoachText.localized(profile,"voice",locale));
        }
        return null;
    }

    /** Previewing a card never changes which coach is selected for the game. */
    public static VoicePhrase galleryPhrase(VoicePhrase original, Coach shown, boolean enabled) {
        try {
            Context c=app;
            CoachAudio.voicePreference(enabled);
            if(c==null||!isLocal(shown)){CoachAudio.closeGallery();return original;}
            CoachText.Opening opening=intro(c,shown.getId());
            if(opening==null){CoachAudio.closeGallery();return original;}
            CoachAudio.galleryPreview(c,shown.getId(),enabled?opening.clip:null);
            return new VoicePhrase(opening.text,null);
        } catch(RuntimeException ignored) {
            return original;
        }
    }

    /** Replaces only the setup screen greeting. */
    public static String setupGreeting(String original, Coach shown, int resId) {
        try {
            Context c=app;
            Coach local=selectedLocal();
            if(c==null||local==null||original==null||original.isEmpty()
                    || shown==null || !local.getId().equals(shown.getId())) return original;
            String name=c.getResources().getResourceEntryName(resId);
            if(!name.equals("play_vs_coach_intro_1") && !name.matches("play_vs_coach_returning_[0-9]+")) return original;
            CoachText.Opening intro=intro(c,local.getId());
            if(intro==null)return original;
            if(intro.clip!=null) CoachAudio.setupPreview(c,local.getId(),intro.clip);
            return intro.text;
        } catch(RuntimeException ignored) {
            return original;
        }
    }

    public static String speech(Object request) {
        if (!StockCoachRu.isCoachRequest(request)) return null;
        if(!profiles.isEmpty()) {
            try {
                String[] parts=StockCoachRu.requestParts(request);
                String id=parts==null?null:parts[0];
                JSONObject profile=profiles.get(id);
                if(profile!=null) return profileText(id,profile);
            } catch (ReflectiveOperationException | RuntimeException ex) {
                Log.w("LocalChessCoach","Could not resolve custom coach",ex);
            }
        }
        return StockCoachRu.speech(app,request);
    }

    private static synchronized String profileText(String id,JSONObject profile) {
        Context c=app;
        if(c==null)return text;
        String locale=effectiveLocale(c,profile);
        String cacheKey=id+'|'+locale;
        if(cacheKey.equals(cachedId)) {
            CoachAudio.register(c,profile.optString("id"),cachedSpoken,cachedClips);
            return cachedText;
        }
        int legacy=profile.optInt("_legacy",0);
        String source=text;
        if(legacy==0) {
            try {
                source=utf8(asset(c,"custom-base/"+CoachText.base(locale)+".bzp",CoachText.MAX_BASE));
                if(source.isEmpty()) source=text;
            } catch(Exception ex) {
                Log.w("LocalChessCoach","Using the compatible local coach baseline",ex);
            }
        }
        try {
            Map<String,String> voice=legacy==0?CoachText.localized(profile,"voice",locale):Collections.emptyMap();
            Map<String,String> lines=legacy==0?CoachText.localized(profile,"lines",locale):Collections.emptyMap();
            Map<String,String> spoken=new LinkedHashMap<>(), clips=new LinkedHashMap<>();
            String greeting=profile.optString("greeting","").trim();
            if(greeting.length()>240 || greeting.matches("(?s).*[<>%*].*")) greeting="";
            cachedText=CoachText.mix(source,codec,greeting,lines,voice,spoken,clips);
            cachedSpoken=Collections.unmodifiableMap(spoken);
            cachedClips=Collections.unmodifiableMap(clips);
        } catch (Exception ex) {
            Log.w("LocalChessCoach","Using the default coach text",ex);
            cachedSpoken=Collections.emptyMap();
            cachedClips=Collections.emptyMap();
            cachedText=source;
        }
        cachedId=cacheKey;
        CoachAudio.register(c,profile.optString("id"),cachedSpoken,cachedClips);
        return cachedText;
    }

    static String withGreeting(String encoded,byte[] key,String greeting) throws Exception {
        return CoachText.mix(encoded,key,greeting,Collections.emptyMap(),Collections.emptyMap(),
                new LinkedHashMap<>(),new LinkedHashMap<>());
    }
}
