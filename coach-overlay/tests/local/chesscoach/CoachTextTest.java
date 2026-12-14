package local.chesscoach;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Iterator;
import org.json.JSONObject;

public final class CoachTextTest {
    private static void must(boolean condition,String message) {
        if(!condition) throw new AssertionError(message);
    }
    private static String asset(Path root,String locale) throws Exception {
        return Files.readString(root.resolve(locale+".bzp"));
    }
    public static void main(String[] args) throws Exception {
        Path root=Path.of(args[0]);
        byte[] key=Files.readAllBytes(Path.of(args[1]));
        String ru=asset(root,"ru"), en=asset(root,"en");
        JSONObject english=new JSONObject(new String(CoachText.decode(en,key),java.nio.charset.StandardCharsets.UTF_8));
        JSONObject russian=new JSONObject(new String(CoachText.decode(ru,key),java.nio.charset.StandardCharsets.UTF_8));
        JSONObject before=english.getJSONObject("speech_map"), beforeRu=russian.getJSONObject("speech_map");
        String greeting="botchat-player_starts-5";
        must(before.length()==37435&&beforeRu.length()==37435,"full candidate count");
        must(before.getString(greeting).startsWith("Hello there"),"expected English Levy greeting");
        must(!beforeRu.getString(greeting).equals(before.getString(greeting)),"actual Russian translation");
        must(CoachText.locale("ru_ru").equals("ru-RU")&&CoachText.locale("!bad").isEmpty(),"locale canonicalization");
        must(CoachText.base("ru-KZ").equals("ru")&&CoachText.base("fr-FR").equals("en"),"base-language fallback");
        JSONObject profile = new JSONObject("{\"lines\":{\"en-US\":{\"x\":\"US\",\"s\":\"fallback\"},"
                +"\"en\":{\"x\":\"shared\"},\"en-GB\":{\"x\":\"Britain\"},\"fr-FR\":{\"x\":\"France\"}}}");
        must(CoachText.localized(profile,"lines","en-GB").equals(Map.of("x","Britain","s","fallback")),"exact overlay first, language fallback second");
        must(CoachText.localized(profile,"lines","fr-FR").equals(Map.of("x","France")),"no cross-language voice/replies");
        must(CoachText.safe("%color% <strong>next</strong> *x*","<strong>up</strong> %color% *x*"),"valid formatting");
        must(!CoachText.safe("%color% <strong>next</strong>","wrong"),"removed placeholder");
        must(!CoachText.safe("<strong><i>next</i></strong>","<i><strong>next</strong></i>"),"reordered markup must be rejected");
        String template=null;
        for(Iterator<String> ids=before.keys();ids.hasNext();) {
            String id=ids.next();
            if(before.getString(id).matches("(?s).*%[^\\s%]+%.*")) { template=id; break; }
        }
        must(template!=null,"missing real template");
        String clip="0123456789abcdef".repeat(4)+".wav";
        Map<String,String> spoken=new LinkedHashMap<>(), playable=new LinkedHashMap<>();
        // A different regional sentence must not inherit the original recording.
        for(String[] pair:new String[][]{{"en-US","en-GB"},{"ru-RU","ru-KZ"},{"fr","fr-CA"}}) {
            String from=pair[0], to=pair[1], base=from.startsWith("ru")?ru:en;
            JSONObject regional = new JSONObject("{\"lines\":{\""+from+"\":{\""+greeting+"\":\"Good morning!\"},"
                    +"\""+to+"\":{\""+greeting+"\":\"Good evening!\"}},\"voice\":{\""+from+"\":{\""
                    +greeting+"\":\""+clip+"\"}}}");
            Map<String,String> words=CoachText.localized(regional,"lines",to);
            Map<String,String> audio=CoachText.localized(regional,"voice",to);
            CoachText.Opening intro=CoachText.opening("",words,audio);
            must(intro!=null && "Good evening!".equals(intro.text) && intro.clip==null,"wrong preview audio "+to);
            CoachText.mix(base,key,"",words,audio,spoken,playable);
            must(spoken.isEmpty()&&playable.isEmpty(),"wrong game audio "+to);
            JSONObject local=regional.getJSONObject("lines").getJSONObject(to);
            local.put(greeting,"Good   morning!");
            audio=CoachText.localized(regional,"voice",to);
            words=CoachText.localized(regional,"lines",to);
            must(clip.equals(CoachText.opening("",words,audio).clip),"same-text preview "+to);
            CoachText.mix(base,key,"",words,audio,spoken,playable);
            must(playable.containsValue(clip),"same-text game "+to);
            spoken.clear();playable.clear();
            local.put(greeting,"Good evening!");
            String evening="b".repeat(64)+".wav";
            JSONObject explicit=new JSONObject("{\"voice\":{\""+from+"\":{\""+greeting+"\":\""+clip+"\"},"
                    +"\""+to+"\":{\""+greeting+"\":\""+evening+"\"}},\"lines\":"+regional.getJSONObject("lines")+"}");
            must(evening.equals(CoachText.localized(explicit,"voice",to).get(greeting)),"exact recording "+to);
            local.remove(greeting);
            must(clip.equals(CoachText.localized(regional,"voice",to).get(greeting)),"unchanged inherited text "+to);
        }
        JSONObject layers=new JSONObject("{\"lines\":{\"en-US\":{\"x\":\"A\"},\"en\":{\"x\":\"B\"},"
                +"\"en-GB\":{\"x\":\"A\"}},\"voice\":{\"en-US\":{\"x\":\""+clip+"\"},"
                +"\"en\":{\"x\":\"other\"},\"en-GB\":{\"y\":\"explicit\"}}}");
        must(CoachText.localized(layers,"voice","en-GB").equals(Map.of("x",clip,"y","explicit")),
                "regional reversion keeps matching lower-priority clip and exact audio without local text");
        JSONObject oldGreeting=new JSONObject("{\"greeting\":\"Welcome!\",\"lines\":{\"en-GB\":{\""+greeting
                +"\":\"Welcome!\"}},\"voice\":{\"en-US\":{\""+greeting+"\":\""+clip+"\"}}}");
        must(clip.equals(CoachText.localized(oldGreeting,"voice","en-GB").get(greeting)),"legacy greeting inheritance");
        oldGreeting.getJSONObject("lines").getJSONObject("en-GB").put(greeting,"Other!");
        must(CoachText.localized(oldGreeting,"voice","en-GB").isEmpty(),"changed legacy greeting must be silent");
        String changed=CoachText.mix(en,key,"General greeting",Map.of(
                greeting,"Specific greeting",template,"Dropped placeholder","unknown-id","new text"),
                Map.of(greeting,clip,"unknown-id",clip),spoken,playable);
        JSONObject mixed=new JSONObject(new String(CoachText.decode(changed,key),java.nio.charset.StandardCharsets.UTF_8));
        JSONObject result=mixed.getJSONObject("speech_map");
        must(result.length()==37435&&!result.has("unknown-id"),"preserved IDs");
        must(result.getString(greeting).equals("Specific greeting"),"individual line overrides greeting group");
        must(result.getString("botchat-player_starts-4").equals("General greeting"),"one fallback inherited the greeting group");
        must(result.getString(template).equals(before.getString(template)),"wrong placeholder left original untouched");
        must(spoken.equals(Map.of(greeting,"Specific greeting"))&&playable.equals(Map.of(greeting,clip)),"audio registration follows final text only");
        String another="botchat-player_starts-4";
        Map<String,String> sameText=Map.of(greeting,"Duplicate clip",another,"Duplicate clip");
        spoken.clear();playable.clear();
        CoachText.mix(en,key,"",sameText,Map.of(greeting,clip),spoken,playable);
        must(playable.isEmpty(),"duplicate voice with unassigned matching line must stay silent");
        CoachText.mix(en,key,"",sameText,Map.of(greeting,clip,another,clip),spoken,playable);
        must(playable.size()==1&&playable.containsValue(clip),"same clip allowed for every repeated line");
        String starts="botchat-player_starts-1";
        Map<String,String> demo=Map.of(starts,"Captain Gambit on the radio.");
        spoken.clear();playable.clear();
        String actual=CoachText.mix(en,key,"",demo,Map.of(starts,clip),spoken,playable);
        JSONObject realStart=new JSONObject(new String(CoachText.decode(actual,key),java.nio.charset.StandardCharsets.UTF_8)).getJSONObject("speech_map");
        for(int i=1;i<=7;i++) must(realStart.getString("UserExperience-SwitchedCoach-Self-"+i).equals(demo.get(starts)),
                "actual kickoff variant "+i+" overrides built-in Levy");
        must(playable.containsValue(clip)&&spoken.containsValue(demo.get(starts)),
                "actual kickoff is linked to the existing profile clip");
        must(clip.equals(CoachText.opening("",demo,Map.of(starts,clip)).clip),"setup uses a real clip from this profile");
        must(CoachText.opening("Another welcome",demo,Map.of(starts,clip)).clip==null,"do not play a mismatched clip");
        mixed.remove("speech_map"); english.remove("speech_map");
        must(mixed.toString().equals(english.toString()),"preserved engine metadata");
        must(CoachText.mix(ru,key,"",Map.of(),Map.of(),new LinkedHashMap<>(),new LinkedHashMap<>()).equals(ru),"no-op preserves original bytes");
        System.out.println("Both real bases round-trip; 37,435 speech IDs preserved, locale fallback, placeholder rejection, final-text audio map and metadata verified.");
    }
}
