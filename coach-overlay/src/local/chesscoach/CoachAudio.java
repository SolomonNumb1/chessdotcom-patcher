package local.chesscoach;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.Application;
import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import com.chess.coach.Coach;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.text.Normalizer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Only the existing Play Coach pronunciation dispatcher invokes this helper. */
public final class CoachAudio implements Application.ActivityLifecycleCallbacks,
        MediaPlayer.OnPreparedListener, MediaPlayer.OnCompletionListener, MediaPlayer.OnErrorListener {
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final CoachAudio PLAYER = new CoachAudio();
    private static final String DIR = "local-coach/v1/voice/";
    private static final String PHRASE = "com.chess.coach.VoicePhrase";
    private static final Pattern FILE = Pattern.compile("[0-9a-f]{64}[.](?:mp3|wav|ogg|m4a)");
    private static final int LIMIT = 3_000_000;
    private static final Map<String,Map<String,String>> CATALOGS = new HashMap<>();
    private static volatile Context context;
    private static volatile String selected;
    // Feed the native preference, not the voice ID (local coaches have none).
    private static volatile boolean voiceEnabled;
    public static synchronized void voicePreference(boolean enabled) {
        if (voiceEnabled == enabled) return;
        voiceEnabled = enabled;
        if (!enabled) MAIN.post(PLAYER::reset);
    }
    private static volatile Field phraseText;
    private final ArrayDeque<String> queue = new ArrayDeque<>();
    private MediaPlayer current;
    private File temporary;
    private String currentProfile;

    private CoachAudio() {}

    static String matchKey(String phrase) {
        if (phrase == null || phrase.length() > 1200) return null;
        StringBuilder out = new StringBuilder(phrase.length());
        boolean space = false;
        for (int i = 0; i < phrase.length(); i++) {
            char c = phrase.charAt(i);
            if (c == '%' || c == '<' || c == '>' || c == '*') return null;
            if (Character.isWhitespace(c) || Character.isSpaceChar(c)) {
                space = out.length() > 0;
            } else {
                if (Character.isISOControl(c)) return null;
                if (space) out.append(' ');
                space = false;
                out.append(c);
            }
        }
        return out.length() == 0 ? null : Normalizer.normalize(out,Normalizer.Form.NFC);
    }

    private static void attach(Context c) {
        if (context == null) {
            Context app = c.getApplicationContext();
            context = app == null ? c : app;
            if (context instanceof Application) {
                Application owner = (Application)context;
                MAIN.post(() -> owner.registerActivityLifecycleCallbacks(PLAYER));
            }
        }
    }

    private String lastSetup, galleryKey;
    private boolean galleryPlaying;
    public static synchronized void galleryPreview(Context c,String profile,String clip) {
        if(!voiceEnabled||c==null||profile==null||clip==null||!FILE.matcher(clip).matches()){closeGallery();return;}
        attach(c);
        MAIN.post(() -> {
            String key=profile+'|'+clip;
            if(!voiceEnabled||!foreground()||key.equals(PLAYER.galleryKey))return;
            PLAYER.stop();
            PLAYER.galleryKey=key;
            PLAYER.galleryPlaying=true;
            PLAYER.currentProfile=profile;
            PLAYER.queue.add(clip);
            PLAYER.next();
        });
    }
    public static void closeGallery() {
        MAIN.post(() -> {
            PLAYER.galleryKey=null;
            if(PLAYER.galleryPlaying)PLAYER.stop();
        });
    }
    public static synchronized void setupPreview(Context c,String profile,String clip) {
        if(c==null||profile==null||clip==null||!FILE.matcher(clip).matches())return;
        attach(c);
        MAIN.post(() -> {
            if(!voiceEnabled||!profile.equals(selected)||!foreground()||PLAYER.galleryPlaying)return;
            String key=profile+'|'+clip;
            if(key.equals(PLAYER.lastSetup))return;
            PLAYER.lastSetup=key;
            PLAYER.begin(profile,Collections.singletonList(clip));
        });
    }

    public static synchronized void register(Context c, String profile,
            Map<String,String> spokenTextById, Map<String,String> clipById) {
        if (c == null || profile == null || spokenTextById == null || clipById == null) return;
        try {
            attach(c);
            if (CATALOGS.size() >= 12 && !CATALOGS.containsKey(profile)) return;
            Map<String,String> result = new HashMap<>();
            HashSet<String> ambiguous = new HashSet<>();
            int visited = 0;
            for (Map.Entry<String,String> row : clipById.entrySet()) {
                if (++visited > 1024) break;
                String asset = row.getValue();
                String key = matchKey(spokenTextById.get(row.getKey()));
                if (key == null || asset == null || !FILE.matcher(asset).matches()) continue;
                String former = result.putIfAbsent(key, asset);
                if (former != null && !former.equals(asset)) ambiguous.add(key);
            }
            for (String key : ambiguous) result.remove(key);
            CATALOGS.put(profile,Collections.unmodifiableMap(result));
        } catch (RuntimeException ignored) {
            // Voice is optional; a malformed profile cannot interrupt the game.
        }
    }

    public static synchronized void select(String profile) {
        String previous=selected;
        selected=profile;
        if (!java.util.Objects.equals(previous,profile)) MAIN.post(PLAYER::reset);
    }

    private static String displayText(Object candidate) throws ReflectiveOperationException {
        if (candidate == null || !PHRASE.equals(candidate.getClass().getName())) return null;
        Field field=phraseText;
        if (field == null || field.getDeclaringClass() != candidate.getClass()) {
            field=candidate.getClass().getDeclaredField("a");
            if (field.getType() != String.class) return null;
            field.setAccessible(true);
            phraseText=field;
        }
        return (String)field.get(candidate);
    }

    /** Arguments share existing contiguous registers at the stock gameplay call. */
    public static void dispatched(List<?> spoken, Long id, Long delay, Coach coach) {
        try {
            closeGallery();
            if (!voiceEnabled) return;
            MAIN.post(() -> PLAYER.lastSetup=null);
            String profile=selected;
            if (profile == null || coach != null && !profile.equals(coach.getId())) return;
            if (spoken == null || spoken.isEmpty()) {
                MAIN.post(PLAYER::stop);
                return;
            }
            Map<String,String> map;
            synchronized (CoachAudio.class) { map=CATALOGS.get(profile); }
            if (map == null || map.isEmpty()) return;
            List<String> files=new ArrayList<>(4);
            for (Object phrase : spoken) {
                String key=matchKey(displayText(phrase));
                String file=key == null ? null : map.get(key);
                if (file != null && !files.contains(file)) files.add(file);
                if (files.size() >= 4) break;
            }
            if (files.isEmpty()) {
                MAIN.post(PLAYER::stop);
                return;
            }
            MAIN.post(() -> PLAYER.begin(profile,files));
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // An unrecognized output layout remains silent; never affect the original path.
        }
    }

    private void begin(String profile,List<String> files) {
        if (!voiceEnabled || !profile.equals(selected) || !foreground()) return;
        stop();
        currentProfile=profile;
        queue.addAll(files);
        next();
    }
    private static boolean foreground() {
        ActivityManager.RunningAppProcessInfo now=new ActivityManager.RunningAppProcessInfo();
        ActivityManager.getMyMemoryState(now);
        return now.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND;
    }

    private boolean mayPlay() {
        // The gallery previews a highlighted card before the user commits it.
        // Each replacement releases the previous player, invalidating callbacks.
        return voiceEnabled && currentProfile!=null && foreground()
                && (galleryPlaying ? galleryKey!=null : currentProfile.equals(selected));
    }
    private void reset() {
        galleryKey=null;
        lastSetup=null;
        stop();
    }
    private void next() {
        String name=queue.pollFirst();
        if (name == null || !mayPlay()) {
            stop();
            return;
        }
        Context app=context;
        if (app == null) { stop(); return; }
        try {
            MediaPlayer player=new MediaPlayer();
            current=player;
            player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
            try(AssetFileDescriptor fd=app.getAssets().openFd(DIR+name)) {
                if (fd.getLength() <= 0 || fd.getLength() > LIMIT) throw new IOException("invalid clip size");
                player.setDataSource(fd.getFileDescriptor(),fd.getStartOffset(),fd.getLength());
            } catch (IOException compressed) {
                temporary=File.createTempFile("local-coach-voice-",null,app.getCacheDir());
                try (InputStream source=app.getAssets().open(DIR+name);
                     FileOutputStream out=new FileOutputStream(temporary)) {
                    byte[] buf=new byte[32768];
                    int total=0;
                    for (int n;(n=source.read(buf))!=-1;) {
                        if (n <= 0 || n > LIMIT-total) throw new IOException("invalid clip size");
                        out.write(buf,0,n);
                        total+=n;
                    }
                    if (total == 0) throw new IOException("empty clip");
                }
                player.setDataSource(temporary.getAbsolutePath());
            }
            player.setOnPreparedListener(this);
            player.setOnCompletionListener(this);
            player.setOnErrorListener(this);
            player.prepareAsync();
        } catch (IOException | RuntimeException ignored) {
            release();
            // The queue contains at most four clips. Never post a stale next()
            // that could release a newer preview after a failed prepare.
            if (!queue.isEmpty()) next();
            else reset();
        }
    }

    private void release() {
        MediaPlayer previous=current;
        current=null;
        if (previous != null) {
            try { previous.release(); } catch (RuntimeException ignored) {}
        }
        File old=temporary;
        temporary=null;
        if (old != null) old.delete();
    }
    private void stop() { galleryPlaying=false; queue.clear(); currentProfile=null; release(); }

    @Override public void onPrepared(MediaPlayer player) {
        if (player != current) return;
        if (!mayPlay()) { reset(); return; }
        try {
            int length=player.getDuration();
            if (length <= 0 || length > 30000) { onCompletion(player); return; }
            player.start();
        } catch (RuntimeException ignored) { onCompletion(player); }
    }
    @Override public void onCompletion(MediaPlayer player) { if (player == current) { release(); next(); } }
    @Override public boolean onError(MediaPlayer player,int what,int extra) {
        if (player == current && queue.isEmpty()) reset();
        else onCompletion(player);
        return true;
    }
    @Override public void onActivityPaused(Activity a) { reset(); }
    @Override public void onActivityStopped(Activity a) {}
    @Override public void onActivityResumed(Activity a) {}
    @Override public void onActivityCreated(Activity a,Bundle b) {}
    @Override public void onActivityDestroyed(Activity a) {}
    @Override public void onActivityStarted(Activity a) {}
    @Override public void onActivitySaveInstanceState(Activity a,Bundle b) {}
}
