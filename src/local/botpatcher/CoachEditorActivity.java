package local.botpatcher;

import android.app.*;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONObject;
import local.botpatcher.preview.R;

public final class CoachEditorActivity extends Activity {
    static final String EXTRA_ID="coach_profile_id";
    private static final int AVATAR=21, VOICE=22, EXPORT_COACH=23;
    private static final String[] QUICK={"botchat-player_starts","botchat-computer_starts",
            "botchat-computer_hint_castle","botchat-computer_gives_check","botchat-computer_draw_by_repetition"};
    private JSONObject draft;
    private String locale, pendingVoice, draftToken;
    private Palette palette;
    private EditText name;
    private LinearLayout settings;
    private Avatar image;
    private CoachPhraseCatalog catalog;
    private boolean loading, dirty;
    private String pendingLine, pendingClip;
    private String activePhraseId, activeClip;
    private EditText activeLine;
    private Button saveButton, moreButton, avatarButton;
    private boolean importing;
    private Uri importingUri;
    private int importingRequest;
    private TextView mediaStatus;
    private MediaPlayer preview;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        palette=new Palette(this);
        try {
            String token=state==null?null:state.getString("token");
            draftToken=token!=null&&token.matches("[0-9a-f-]{36}")?token:UUID.randomUUID().toString();
            File saved=temporaryDraft();
            if(token!=null&&saved.isFile()) draft=new JSONObject(new String(
                    CoachMedia.read(new FileInputStream(saved),MyCoaches.MAX_PROFILE_BYTES),StandardCharsets.UTF_8));
            else draft=MyCoaches.draft(this,getIntent().getStringExtra(EXTRA_ID));
            String selected=state==null?null:state.getString("locale");
            CoachMedia.retainDraft(draft);
            Locale system=getResources().getConfiguration().getLocales().get(0);
            locale=selected!=null?selected:MyCoaches.editorLanguage(draft,system.toLanguageTag());
            pendingVoice=state==null?null:state.getString("voice");
            if(state!=null){pendingLine=state.getString("pendingLine");pendingClip=state.getString("pendingClip");}
            dirty=state!=null&&state.getBoolean("dirty");
        } catch(Exception e) { error(); finish(); return; }
        LinearLayout root=column();
        root.setPadding(dp(18),dp(13),dp(18),dp(10));
        root.setBackgroundColor(palette.surface);
        LinearLayout bar=new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(bar,new LinearLayout.LayoutParams(-1,-2));
        Button back=button(bar,R.string.coach_editor_back,0,false);
        back.setOnClickListener(v->onBackPressed());
        TextView title=text(getIntent().hasExtra(EXTRA_ID)?R.string.coach_edit:R.string.coach_add,21,false);
        title.setAccessibilityHeading(true);
        bar.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        Button more=button(bar,0,0,false);
        moreButton=more;
        more.setText("\u22ee");more.setTextSize(22);
        more.setContentDescription(getString(R.string.coach_transfer_options));
        more.setOnClickListener(v->{
            PopupMenu popup=new PopupMenu(this,v);
            popup.getMenu().add(0,1,0,R.string.coach_transfer_export);
            if(getIntent().hasExtra(EXTRA_ID))popup.getMenu().add(0,2,1,R.string.coach_delete);
            popup.setOnMenuItemClickListener(row->{
                if(row.getItemId()==1) beginExport(); else confirmDelete();
                return true;
            });
            popup.show();
        });

        ScrollView scroll=new ScrollView(this);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout content=column(); scroll.addView(content);
        image=new Avatar(this,palette);
        LinearLayout profile=new LinearLayout(this);
        profile.setGravity(Gravity.CENTER_VERTICAL);
        profile.setPadding(dp(12),dp(10),dp(12),dp(10));
        palette.panel(profile);
        content.addView(profile,new LinearLayout.LayoutParams(-1,-2));
        profile.addView(image,new LinearLayout.LayoutParams(dp(54),dp(54)));
        LinearLayout profileFields=column();
        LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(0,-2,1); fp.setMarginStart(dp(14));
        profile.addView(profileFields,fp);
        name=new EditText(this);
        name.setSingleLine(true); name.setHint(R.string.coach_name);
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(40)});
        name.setText(draft.optString("name"));
        palette.field(name);
        profileFields.addView(name,new LinearLayout.LayoutParams(-1,-2));
        Button photo=button(profileFields,R.string.coach_editor_avatar,0,true);
        avatarButton=photo;
        photo.setOnClickListener(v->{
            if(draft.optString("avatarBlob","").isEmpty()) { pick("image/*",AVATAR);return; }
            new AlertDialog.Builder(this).setTitle(R.string.coach_editor_avatar)
                    .setItems(new CharSequence[]{getString(R.string.coach_editor_avatar),getString(R.string.coach_editor_avatar_reset)},
                            (d,n)->{
                                if(n==0)pick("image/*",AVATAR);
                                else {draft.remove("avatarBlob");dirty=true;refreshAvatar();}
                            }).show();
        });
        refreshAvatar();
        name.addTextChangedListener(watch(()->{ dirty=true; refreshAvatar(); }));

        settings=column();
        content.addView(settings,new LinearLayout.LayoutParams(-1,-2));
        mediaStatus=text(R.string.coach_media_loading,14,true);
        mediaStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        mediaStatus.setVisibility(View.GONE);
        root.addView(mediaStatus);
        Button save=button(root,R.string.patcher_save,1,true);
        saveButton=save;
        save.setOnClickListener(v->save());
        setContentView(root);
        palette.window();
        root.setFocusableInTouchMode(true); root.requestFocus();
        updateSettings();
        if(state!=null&&state.containsKey("mediaUri"))
            importMedia(state.getInt("mediaRequest"),Uri.parse(state.getString("mediaUri")));
        else if(state!=null&&state.getBoolean("reopenLine")&&pendingVoice!=null)
            loadEvents(pendingVoice);
    }

    private void updateSettings() {
        settings.removeAllViews();
        LinearLayout card=column();
        card.setPadding(dp(13),dp(8),dp(13),dp(8));
        palette.panel(card);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.topMargin=dp(12);
        settings.addView(card,p);
        TextView headline=text(R.string.coach_editor_lines,17,false); headline.setAccessibilityHeading(true);
        card.addView(headline);
        Button language=button(card,0,0,true);
        language.setText(getString(R.string.coach_editor_edit_language,labelFor(locale)));
        language.setOnClickListener(v->languages(false));
        Button pick=button(card,R.string.coach_editor_events,2,true);
        pick.setEnabled(!importing);
        pick.setOnClickListener(v->loadEvents(null));
        TextView fallback=text(0,13,true);
        String tag=draft.optString("lang","auto");
        fallback.setText(getString(R.string.coach_editor_game_language,
                "auto".equals(tag)?getString(R.string.coach_editor_auto):labelFor(tag)));
        fallback.setPadding(dp(6),dp(8),dp(6),dp(4));
        fallback.setOnClickListener(v->languages(true));
        fallback.setFocusable(true);
        card.addView(fallback,new LinearLayout.LayoutParams(-1,-2));
    }

    private String labelFor(String raw) {
        Locale l=Locale.forLanguageTag(raw);
        String label=l.getDisplayName(getResources().getConfiguration().getLocales().get(0));
        return label.isEmpty()?raw:label+" ("+raw+")";
    }
    private void languages(boolean playing) {
        Set<String> all=new LinkedHashSet<>(Arrays.asList("ru-RU","en-US"));
        all.add(locale);
        if(!"auto".equals(draft.optString("lang","auto")))all.add(draft.optString("lang"));
        for(String key:Arrays.asList("lines","voice")){
            JSONObject o=draft.optJSONObject(key);
            if(o!=null)for(Iterator<String> it=o.keys();it.hasNext();)all.add(it.next());
        }
        List<String> tags=new ArrayList<>(all); if(playing)tags.add(0,"auto");
        List<String> labels=new ArrayList<>();
        for(String tag:tags)labels.add("auto".equals(tag)?getString(R.string.coach_editor_auto):labelFor(tag));
        if(!playing) labels.add(getString(R.string.coach_editor_add_language));
        new AlertDialog.Builder(this)
                .setTitle(playing?R.string.coach_editor_language_title:R.string.coach_editor_edit_title)
                .setItems(labels.toArray(new String[0]),(d,n)->{
                    if(n>=tags.size()){addLanguage();return;}
                    try { if(playing){draft.put("lang",tags.get(n));dirty=true;}else locale=tags.get(n); updateSettings(); }
                    catch(Exception e){error();}
                }).show();
    }
    private void addLanguage() {
        EditText code=new EditText(this);code.setSingleLine(true);code.setHint("es-ES");
        AlertDialog d=new AlertDialog.Builder(this).setTitle(R.string.coach_editor_language_hint).setView(code)
                .setNegativeButton(android.R.string.cancel,null).setPositiveButton(R.string.patcher_save,null).create();
        d.show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String tag=MyCoaches.tag(code.getText().toString().trim());
            if(tag==null){code.setError(getText(R.string.coach_editor_bad_language));return;}
            try{
                JSONObject lines=MyCoaches.object(draft,"lines");
                if(!lines.has(tag)&&lines.length()>=MyCoaches.LANG_LIMIT){
                    code.setError(getText(R.string.coach_editor_bad_language));return;
                }
                MyCoaches.object(lines,tag);locale=tag;dirty=true;updateSettings();d.dismiss();
            }catch(Exception e){error();}
        });
    }

    private void loadEvents(String reopen) {
        if(catalog!=null){ migrateGreeting(); if(reopen!=null&&catalog.exact.containsKey(reopen)) phrase(catalog.exact.get(reopen)); else browse(); return; }
        if(loading) return;
        loading=true;
        if(reopen!=null)setMediaBusy(true);
        Toast.makeText(this,R.string.coach_editor_loading,Toast.LENGTH_SHORT).show();
        new Thread(()->{
            try{
                CoachPhraseCatalog data=CoachPhraseCatalog.read(getApplicationContext());
                runOnUiThread(()->{
                    loading=false;
                    if(isFinishing()||isDestroyed())return;
                    if(reopen!=null)setMediaBusy(false);
                    catalog=data; loadEvents(reopen);
                });
            }catch(Exception|OutOfMemoryError e){runOnUiThread(()->{
                loading=false;
                if(isFinishing()||isDestroyed())return;
                if(reopen!=null)setMediaBusy(false);
                error();
            });}
        },"coach-phrase-catalog").start();
    }

    private void migrateGreeting() {
        String legacy=draft.optString("greeting","");
        if(legacy.isEmpty()) return;
        try {
            JSONObject lines=MyCoaches.object(draft,"lines");
            for(String tag:Arrays.asList("ru-RU","en-US"))
                for(String group:Arrays.asList(QUICK[0],QUICK[1])) {
                    List<CoachPhraseCatalog.Phrase> entries=catalog.events.get(group);
                    if(entries==null) continue;
                    JSONObject existing=lines.optJSONObject(tag);
                    if(existing==null&&lines.length()>=MyCoaches.LANG_LIMIT)continue;
                    JSONObject current=MyCoaches.object(lines,tag);
                    for(CoachPhraseCatalog.Phrase q:entries)
                        if(!current.has(q.id)&&CoachPhraseCatalog.valid(q,tag,legacy))current.put(q.id,legacy);
                }
            draft.put("greeting","");
        }catch(Exception e){android.util.Log.w("CoachEditor","Could not migrate greeting",e);}
    }

    private void browse() {
        LinearLayout root=column();root.setPadding(dp(16),dp(4),dp(16),dp(4));
        EditText q=new EditText(this);q.setSingleLine(true);q.setHint(R.string.coach_editor_search);
        palette.field(q); root.addView(q);
        CheckBox deep=new CheckBox(this);deep.setText(R.string.coach_editor_advanced);palette.check(deep);root.addView(deep);
        ListView list=new ListView(this); root.addView(list,new LinearLayout.LayoutParams(-1,dp(360)));
        List<String> shown=new ArrayList<>(), keys=new ArrayList<>();
        int[] limit={100};
        Map<String,String> custom=effectivePhrases(null);
        ArrayAdapter<String> rows=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,shown);
        list.setAdapter(rows);
        Runnable run=()->{
            String search=q.getText().toString().trim().toLowerCase(Locale.ROOT);
            shown.clear();keys.clear();
            Set<String> found=new HashSet<>();
            if(!search.isEmpty())for(Map.Entry<String,String> line:custom.entrySet()){
                String id=line.getKey(), value=line.getValue();
                if(catalog.exact.containsKey(id)&&value.toLowerCase(Locale.ROOT).contains(search)){
                    shown.add(value.replace('\n',' ').trim()+"\n"+id);
                    keys.add("p:"+id); found.add(id);
                }
            }
            LinkedHashSet<String> groups=new LinkedHashSet<>(Arrays.asList(QUICK));
            groups.addAll(catalog.events.keySet());
            for(String key:groups){
                if(!catalog.events.containsKey(key))continue;
                String label=eventLabel(key);
                if(search.isEmpty()||key.contains(search)||label.toLowerCase(Locale.ROOT).contains(search)){
                    shown.add(label); keys.add("g:"+key);
                }
            }
            if(deep.isChecked()&&search.length()>=2) {
                int extra=0;
                boolean editRussian=locale.toLowerCase(Locale.ROOT).startsWith("ru");
                for(CoachPhraseCatalog.Phrase p:catalog.exact.values()) {
                    if(p.id.toLowerCase(Locale.ROOT).contains(search)||
                            (editRussian?p.ru:p.en).toLowerCase(Locale.ROOT).contains(search)) {
                        if(found.contains(p.id))continue;
                        if(extra++>=limit[0]){
                            shown.add(getString(R.string.coach_search_more));keys.add("more");break;
                        }
                        shown.add(custom.getOrDefault(p.id,p.original(locale)).replace('\n',' ').trim()+"\n"+p.id);
                        keys.add("p:"+p.id);
                    }
                }
            }
            rows.notifyDataSetChanged();
        };
        android.os.Handler delay=new android.os.Handler(getMainLooper());
        q.addTextChangedListener(watch(()->{limit[0]=100;delay.removeCallbacks(run);delay.postDelayed(run,170);}));
        deep.setOnCheckedChangeListener((v,on)->run.run()); run.run();
        AlertDialog d=new AlertDialog.Builder(this).setTitle(R.string.coach_editor_events).setView(root)
                .setNegativeButton(android.R.string.cancel,null).create();
        list.setOnItemClickListener((parent,view,at,id)->{
            String key=keys.get(at);
            if("more".equals(key)){limit[0]+=100;run.run();list.setSelection(at);return;}
            d.dismiss();
            if(key.startsWith("g:")) variants(key.substring(2)); else phrase(catalog.exact.get(key.substring(2)));
        });
        d.setOnDismissListener(x->delay.removeCallbacks(run));
        d.show();
    }

    private String eventLabel(String key) {
        for(int i=0;i<QUICK.length;i++) if(QUICK[i].equals(key))
            return getString(new int[]{R.string.coach_ev_player_start,R.string.coach_ev_computer_start,
                    R.string.coach_ev_castle,R.string.coach_ev_check,R.string.coach_ev_draw}[i]);
        List<CoachPhraseCatalog.Phrase> samples=catalog.events.get(key);
        if(samples!=null&&!samples.isEmpty()) {
            String sample=samples.get(0).original(locale).replace('\n',' ').trim();
            if(sample.length()>72) sample=sample.substring(0,sample.offsetByCodePoints(0,Math.min(68,sample.codePointCount(0,sample.length()))))+"…";
            if(!sample.isEmpty()) return sample;
        }
        String s=key.replace("botchat-","").replace('_',' ').trim();
        return s.isEmpty()?key:Character.toUpperCase(s.charAt(0))+s.substring(1);
    }
    private void variants(String key) {
        List<CoachPhraseCatalog.Phrase> all=catalog.events.get(key);
        if(all==null||all.isEmpty())return;
        String[] previews=new String[all.size()];
        for(int i=0;i<all.size();i++) {
            CoachPhraseCatalog.Phrase p=all.get(i);
            String current=get("lines",p.id,p.original(locale)).replace('\n',' ');
            previews[i]=(i+1)+". "+current;
        }
        new AlertDialog.Builder(this).setTitle(eventLabel(key)).setItems(previews,(d,n)->phrase(all.get(n)))
                .setNegativeButton(R.string.coach_editor_events,(d,w)->browse()).show();
    }

    private void phrase(CoachPhraseCatalog.Phrase item) {
        if(item==null)return;
        LinearLayout box=column();box.setPadding(dp(18),dp(6),dp(18),dp(8));
        TextView original=text(0,13,true);original.setText(getString(R.string.coach_editor_original,item.original(locale)));box.addView(original);
        EditText field=new EditText(this);field.setMinLines(2);field.setMaxLines(5);
        field.setHint(R.string.coach_editor_change_hint);
        field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(1600)});
        if(item.id.matches("botchat-(computer|player)_starts-[0-9]+"))
            field.setText(get("lines",item.id,draft.optString("greeting","")));
        else field.setText(get("lines",item.id,""));
        palette.field(field);box.addView(field);
        if(item.id.equals(pendingVoice)&&pendingLine!=null)field.setText(pendingLine);
        String oldClip=get("voice",item.id,"");
        String clip=item.id.equals(pendingVoice)&&pendingClip!=null?pendingClip:oldClip;
        clearPending();
        Button voice=button(box,R.string.coach_editor_voice,0,true);
        voice.setText(clip.isEmpty()?getText(R.string.coach_editor_voice):getText(R.string.coach_editor_voice_replace));
        ScrollView scroll=new ScrollView(this);scroll.addView(box);
        AlertDialog d=new AlertDialog.Builder(this).setTitle(R.string.coach_editor_phrase).setView(scroll)
                .setPositiveButton(R.string.patcher_save,null).setNegativeButton(android.R.string.cancel,null).create();
        activePhraseId=item.id;activeLine=field;activeClip=clip;
        d.setOnDismissListener(dialog->{
            stopPreview();
            if(activeLine==field){activePhraseId=null;activeLine=null;activeClip=null;}
        });
        voice.setOnClickListener(v->{
            String value=field.getText().toString().trim();
            if(!validLine(item,field,value))return;
            if(matchingIds(item,value).isEmpty()){
                field.setError(getText(R.string.coach_editor_voice_plain));
                return;
            }
            pendingVoice=item.id;pendingLine=value;pendingClip=clip;
            if(pick("audio/*",VOICE))d.dismiss();else clearPending();
        });
        if(!clip.isEmpty()) {
            LinearLayout actions=new LinearLayout(this);box.addView(actions);
            button(actions,R.string.coach_editor_voice_preview,0,false).setOnClickListener(v->preview(clip));
            button(actions,R.string.coach_editor_voice_remove,0,false).setOnClickListener(v->{
                pendingVoice=item.id;pendingLine=field.getText().toString();pendingClip="";
                d.dismiss();phrase(item);
            });
        }
        d.show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String value=field.getText().toString().trim();
            if(!validLine(item,field,value))return;
            boolean changed=!clip.equals(oldClip);
            List<String> ids=Collections.singletonList(item.id);
            if(!clip.isEmpty()||changed){
                ids=matchingIds(item,clip.isEmpty()?get("lines",item.id,""):value);
                if(ids.isEmpty()){
                    if(!clip.isEmpty()){field.setError(getText(R.string.coach_editor_voice_plain));return;}
                    ids=Collections.singletonList(item.id);
                }
            }
            final List<String> group=ids;
            boolean needsGroup=group.size()>1&&(changed||(!clip.isEmpty()
                    &&group.stream().anyMatch(id->!clip.equals(get("voice",id,"")))));
            Runnable apply=()->{
                try {
                    put("lines",item.id,value);
                    if(changed||needsGroup)for(String id:group)put("voice",id,clip);
                    d.dismiss();
                }catch(Exception e){error();}
            };
            if(needsGroup)new AlertDialog.Builder(this)
                    .setMessage(getString(clip.isEmpty()?R.string.coach_voice_group_remove:R.string.coach_voice_group_set,group.size()))
                    .setNegativeButton(android.R.string.cancel,null)
                    .setPositiveButton(R.string.patcher_save,(dialog,which)->apply.run()).show();
            else apply.run();
        });
    }
    private void clearPending(){pendingVoice=null;pendingLine=null;pendingClip=null;}
    private static String matchVoice(String value) {
        if(value.length()==0||value.length()>1200)return "";
        StringBuilder b=new StringBuilder();
        boolean space=false;
        for(int i=0;i<value.length();i++){
            char x=value.charAt(i);
            if(x=='%'||x=='<'||x=='>'||x=='*')return "";
            if(Character.isWhitespace(x)||Character.isSpaceChar(x)){space=b.length()>0;continue;}
            if(Character.isISOControl(x))return "";
            if(space){b.append(' ');space=false;}
            b.append(x);
        }
        return java.text.Normalizer.normalize(b,java.text.Normalizer.Form.NFC);
    }
    private Map<String,String> effectivePhrases(String omitLocalId) {
        Map<String,String> result=new LinkedHashMap<>();
        JSONObject all=draft.optJSONObject("lines");
        if(all==null)return result;
        for(String tag:MyCoaches.languageOrder(locale)){
            JSONObject lines=all.optJSONObject(tag);
            if(lines==null) continue;
            for(Iterator<String> it=lines.keys();it.hasNext();){
                String id=it.next();
                if(tag.equals(locale)&&id.equals(omitLocalId))continue;
                result.put(id,lines.optString(id));
            }
        }
        return result;
    }
    private List<String> matchingIds(CoachPhraseCatalog.Phrase selected,String value) {
        Map<String,String> overrides=effectivePhrases(selected.id);
        if(!value.isEmpty())overrides.put(selected.id,value);
        String target=matchVoice(overrides.getOrDefault(selected.id,selected.original(locale)));
        List<String> ids=new ArrayList<>();
        if(target.isEmpty())return ids;
        for(CoachPhraseCatalog.Phrase p:catalog.exact.values())
            if(target.equals(matchVoice(overrides.getOrDefault(p.id,p.original(locale)))))ids.add(p.id);
        return ids;
    }

    private boolean validLine(CoachPhraseCatalog.Phrase item,EditText field,String value) {
        if(CoachPhraseCatalog.valid(item,locale,value))return true;
        field.setError(getText(R.string.coach_editor_tokens));return false;
    }
    private String get(String root,String id,String def) {
        JSONObject all=draft.optJSONObject(root);
        JSONObject lang=all==null?null:all.optJSONObject(locale);
        return lang==null?def:lang.optString(id,def);
    }
    private void put(String root,String id,String value) throws Exception {
        JSONObject lang=MyCoaches.object(MyCoaches.object(draft,root),locale);
        if(value.isEmpty()) lang.remove(id); else lang.put(id,value);
        dirty=true;
    }

    private void preview(String blob){
        stopPreview();
        try {
            preview=new MediaPlayer();
            preview.setDataSource(CoachMedia.file(this,blob).getAbsolutePath());
            preview.setOnCompletionListener(x->stopPreview());
            preview.setOnPreparedListener(MediaPlayer::start);
            preview.setOnErrorListener((p,a,b)->{stopPreview();error();return true;});
            preview.prepareAsync();
        }catch(Exception e){stopPreview();error();}
    }
    private void stopPreview(){if(preview!=null){preview.release();preview=null;}}
    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setMessage(getString(R.string.coach_delete_named,name.getText().toString()))
                .setNegativeButton(android.R.string.cancel,null)
                .setPositiveButton(R.string.coach_delete,(d,w)->{
                    try { if(MyCoaches.delete(this,new MyCoaches.Profile(draft))) exit(); else error(); }
                    catch(Exception e) { error(); }
                }).show();
    }
    private void beginExport() {
        String current=name.getText().toString().trim();
        if(current.isEmpty()){name.setError(getText(R.string.coach_name_required));return;}
        try{
            draft.put("name",current);
            Intent target=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType(CoachTransfer.MIME)
                    .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,CoachTransfer.filename(current));
            startActivityForResult(target,EXPORT_COACH);
        }catch(Exception e){error();}
    }
    private void export(Uri uri){
        try {
            JSONObject frozen=new JSONObject(draft.toString());
            android.content.Context app=getApplicationContext();
            new Thread(()->{
                int message=R.string.coach_transfer_exported;
                try(OutputStream stream=app.getContentResolver().openOutputStream(uri,"wt")){
                    CoachTransfer.exportFile(app,frozen,stream);
                }catch(Exception|OutOfMemoryError e){message=R.string.coach_transfer_export_failed;}
                int result=message;
                runOnUiThread(()->{
                    if(!isFinishing()&&!isDestroyed())Toast.makeText(this,result,Toast.LENGTH_LONG).show();
                });
            },"export-coach-card").start();
        }catch(Exception e){error();}
    }

    private boolean pick(String mime,int id) {
        try{ startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType(mime)
                .addCategory(Intent.CATEGORY_OPENABLE),id);return true; }catch(RuntimeException e){error();return false;}
    }
    @Override protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data);
        if(request==EXPORT_COACH){
            if(result==RESULT_OK&&data!=null&&data.getData()!=null)export(data.getData());
            return;
        }
        if(request!=AVATAR&&request!=VOICE)return;
        if(result!=RESULT_OK||data==null||data.getData()==null){ if(request==VOICE&&pendingVoice!=null)loadEvents(pendingVoice); return; }
        importMedia(request,data.getData());
    }
    private void setMediaBusy(boolean busy){
        importing=busy;
        if(!busy)importingUri=null;
        moreButton.setEnabled(!busy);saveButton.setEnabled(!busy);avatarButton.setEnabled(!busy);
        mediaStatus.setVisibility(busy?View.VISIBLE:View.GONE);
        for(int i=0;i<settings.getChildCount();i++){
            ViewGroup group=(ViewGroup)settings.getChildAt(i);
            for(int j=0;j<group.getChildCount();j++)group.getChildAt(j).setEnabled(!busy);
        }
    }
    private void importMedia(int request,Uri uri){
        final String id=pendingVoice;
        importingUri=uri;importingRequest=request;setMediaBusy(true);
        new Thread(()->{
            try {
                InputStream stream=getContentResolver().openInputStream(uri);
                byte[] bin=request==AVATAR?CoachMedia.avatar(stream):CoachMedia.read(stream,CoachMedia.MAX_VOICE);
                String blob=CoachMedia.save(this,bin,request==AVATAR?"png":CoachMedia.voiceExtension(bin));
                if(request==VOICE)CoachMedia.validateDuration(this,blob);
                runOnUiThread(()->{
                    if(isFinishing()||isDestroyed())return;
                    setMediaBusy(false);
                    try{
                        if(request==AVATAR){draft.put("avatarBlob",blob);dirty=true;refreshAvatar();}
                        else if(id!=null){pendingClip=blob;loadEvents(id);}
                    }catch(Exception e){error();}
                });
            }catch(Exception|OutOfMemoryError e){
                runOnUiThread(()->{
                    if(isFinishing()||isDestroyed())return;
                    setMediaBusy(false);
                    Toast.makeText(this,request==VOICE?R.string.coach_editor_audio_bad:R.string.coach_save_error,Toast.LENGTH_LONG).show();
                    if(request==VOICE&&id!=null)loadEvents(id);
                });
            }
        },"coach-local-media").start();
    }
    private void refreshAvatar(){
        Bitmap bitmap=null;
        try{
            String blob=draft.optString("avatarBlob","");
            if(!blob.isEmpty())bitmap=BitmapFactory.decodeFile(CoachMedia.file(this,blob).getAbsolutePath());
        }catch(Exception ignored){}
        String v=name.getText().toString().trim();
        image.setArt(bitmap,v.isEmpty()?"?":v.substring(0,v.offsetByCodePoints(0,1)));
    }
    private void save(){
        try{
            String n=name.getText().toString().trim();
            if(n.isEmpty()){name.setError(getText(R.string.coach_name_required));return;}
            draft.put("name",n);
            if(MyCoaches.save(this,draft))exit();else error();
        }catch(Exception e){error();}
    }
    private File temporaryDraft(){return new File(getCacheDir(),"coach-editor-"+draftToken+".json");}
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);
        if(draft==null||name==null)return;
        try{
            draft.put("name",name.getText().toString().trim());
            byte[] data=draft.toString().getBytes(StandardCharsets.UTF_8);
            if(data.length<=MyCoaches.MAX_PROFILE_BYTES){
                try(FileOutputStream file=new FileOutputStream(temporaryDraft())){file.write(data);}
                out.putString("token",draftToken);out.putString("locale",locale);out.putString("voice",pendingVoice);
                out.putBoolean("dirty",dirty);
                out.putString("pendingLine",pendingLine);out.putString("pendingClip",pendingClip);
                if(importingUri!=null){out.putString("mediaUri",importingUri.toString());out.putInt("mediaRequest",importingRequest);}
                else if(activeLine!=null&&pendingVoice==null){
                    out.putBoolean("reopenLine",true);out.putString("voice",activePhraseId);
                    out.putString("pendingLine",activeLine.getText().toString());out.putString("pendingClip",activeClip);
                }else if(loading&&pendingVoice!=null)out.putBoolean("reopenLine",true);
            }
        }catch(Exception ignored){}
    }
    @Override protected void onStop(){stopPreview();super.onStop();}
    @Override public void onBackPressed(){
        if(importing){Toast.makeText(this,R.string.coach_media_loading,Toast.LENGTH_SHORT).show();return;}
        if(!dirty){exit();return;}
        new AlertDialog.Builder(this).setMessage(R.string.coach_editor_discard)
                .setNegativeButton(android.R.string.cancel,null)
                .setPositiveButton(R.string.coach_editor_discard_yes,(d,w)->exit()).show();
    }
    private void exit(){temporaryDraft().delete();finish();}
    private LinearLayout column(){LinearLayout x=new LinearLayout(this);x.setOrientation(LinearLayout.VERTICAL);return x;}
    private int dp(int value){return PatcherChrome.dp(this,value);}
    private Button button(LinearLayout root,int text,int kind,boolean full){
        Button b=new Button(this);if(text!=0)b.setText(text);palette.button(b,kind);
        root.addView(b,new LinearLayout.LayoutParams(full?-1:-2,-2));return b;
    }
    private TextView text(int resource,int size,boolean quiet){
        TextView field=new TextView(this);if(resource!=0)field.setText(resource);
        field.setTextSize(size);palette.text(field,quiet);return field;
    }
    private void error(){Toast.makeText(this,R.string.coach_save_error,Toast.LENGTH_LONG).show();}
    private TextWatcher watch(Runnable action){return new TextWatcher(){
        public void beforeTextChanged(CharSequence s,int st,int c,int a){}
        public void onTextChanged(CharSequence s,int st,int b,int c){action.run();}
        public void afterTextChanged(Editable s){}
    };}
}
