package local.botpatcher;

import android.content.Context;
import android.graphics.BitmapFactory;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

final class CoachTransfer {
    static final String EXT=".chesscoach", MIME="application/x-chesscoach";
    private CoachTransfer(){}
    static String filename(String name){
        String safe=name.replaceAll("[^\\p{L}\\p{N}_. -]","_").replaceAll("^[. ]+|[. ]+$","").trim();
        if(safe.isEmpty())safe="coach";
        return safe+EXT;
    }

    static void exportFile(Context c,JSONObject draft,OutputStream sink) throws Exception {
        CoachPhraseCatalog index=CoachPhraseCatalog.read(c);
        Set<String> media=new LinkedHashSet<>();
        JSONObject profile=validated(draft,index,media);
        Map<String,byte[]> blobs=new LinkedHashMap<>();
        long total=0;
        for(String name:media) {
            byte[] b=CoachMedia.verified(c,name);
            total+=b.length;
            if(total>CoachArchive.MAX_MEDIA)throw new IOException("coach archive media limit");
            blobs.put(name,b);
        }
        byte[] manifest=new JSONObject().put("format","chesscoach").put("schema",1).put("profile",profile)
                .toString().getBytes(StandardCharsets.UTF_8);
        CoachArchive.write(sink,manifest,blobs);
    }

    static MyCoaches.Profile importFile(Context c,InputStream source) throws Exception {
        CoachArchive.Contents content=CoachArchive.read(source);
        JSONObject manifest=new JSONObject(new String(content.manifest,StandardCharsets.UTF_8));
        if(!"chesscoach".equals(manifest.getString("format"))||manifest.getInt("schema")!=1)
            throw new IOException("unsupported coach archive");
        CoachPhraseCatalog index=CoachPhraseCatalog.read(c);
        Set<String> files=new LinkedHashSet<>();
        JSONObject profile=validated(manifest.getJSONObject("profile"),index,files);
        if(!files.equals(content.media.keySet()))throw new IOException("missing or unreferenced media");
        for(String file:files){
            byte[] data=content.media.get(file);
            String ext=file.substring(65);
            if("png".equals(ext))checkAvatar(data);
            else {
                if(!ext.equals(CoachMedia.voiceExtension(data)))throw new IOException("voice format mismatch");
                File temporary=File.createTempFile("coach-import-","."+ext,c.getCacheDir());
                try {
                    try(FileOutputStream write=new FileOutputStream(temporary)){write.write(data);}
                    CoachMedia.validateDurationFile(temporary);
                } finally { temporary.delete(); }
            }
        }
        // Every referenced file passed validation before making the configuration visible.
        for(String file:files)
            if(!file.equals(CoachMedia.save(c,content.media.get(file),file.substring(65))))
                throw new IOException("coach media checksum mismatch");
        return MyCoaches.saveImported(c,profile);
    }
    static JSONObject validated(JSONObject src,CoachPhraseCatalog catalog,Set<String> media)throws Exception {
        String name=src.getString("name").trim();
        if(name.isEmpty()||name.length()>40||name.chars().anyMatch(Character::isISOControl))
            throw new IOException("coach file name");
        String locale=src.optString("lang","auto");
        if(!"auto".equals(locale)&&!locale.equals(MyCoaches.tag(locale)))throw new IOException("coach locale");
        String greeting=src.optString("greeting","").trim();
        if(greeting.length()>240||greeting.matches("(?s).*[<>%*].*")
                ||greeting.chars().anyMatch(c->Character.isISOControl(c)&&c!='\n'&&c!='\t'))
            throw new IOException("coach greeting");
        JSONObject normalized=new JSONObject().put("name",name).put("lang",locale).put("greeting",greeting);
        String avatar=src.optString("avatarBlob","");
        if(!avatar.isEmpty()){
            if(!CoachMedia.validName(avatar)||!avatar.endsWith(".png"))throw new IOException("invalid avatar reference");
            normalized.put("avatarBlob",avatar);
            media.add(avatar);
        }
        for(String type:Arrays.asList("lines","voice")){
            JSONObject out=new JSONObject(), all=src.optJSONObject(type);
            boolean audio="voice".equals(type);
            if(src.has(type)&&all==null)throw new IOException("invalid profile section");
            if(all!=null){
                if(all.length()>MyCoaches.LANG_LIMIT)throw new IOException("too many coach languages");
                int voiceCount=0;
                for(Iterator<String> lang=all.keys();lang.hasNext();){
                    String tag=lang.next();
                    if(!tag.equals(MyCoaches.tag(tag)))throw new IOException("invalid language tag");
                    JSONObject lines=all.getJSONObject(tag);
                    if(lines.length()>8000)throw new IOException("too many coach entries");
                    JSONObject verified=new JSONObject();
                    for(Iterator<String> rest=lines.keys();rest.hasNext();){
                        String key=rest.next();
                        CoachPhraseCatalog.Phrase phrase=catalog.exact.get(key);
                        Object element=lines.get(key);
                        if(phrase==null||!(element instanceof String))throw new IOException("unknown coach phrase");
                        String value=(String)element;
                        if(audio){
                            if(++voiceCount>1024||!CoachMedia.validName(value)||value.endsWith(".png"))
                                throw new IOException("invalid voice reference");
                            media.add(value);
                        }else if(!CoachPhraseCatalog.valid(phrase,tag,value)||value.trim().isEmpty())
                            throw new IOException("invalid phrase formatting");
                        verified.put(key,value);
                    }
                    out.put(tag,verified);
                }
            }
            normalized.put(type,out);
        }
        return normalized;
    }

    private static void checkAvatar(byte[] data)throws IOException {
        if(data.length<24||data[0]!=(byte)0x89||data[1]!='P'||data[2]!='N'||data[3]!='G')throw new IOException("avatar must be PNG");
        BitmapFactory.Options options=new BitmapFactory.Options();
        options.inJustDecodeBounds=true;
        BitmapFactory.decodeByteArray(data,0,data.length,options);
        if(options.outWidth<=0||options.outHeight<=0||options.outWidth>512||options.outHeight>512)
            throw new IOException("invalid avatar dimensions");
    }
}
