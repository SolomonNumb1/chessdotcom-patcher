package local.botpatcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.*;
import java.util.*;
import java.util.regex.*;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

final class CoachMedia {
    private static final Pattern NAME=Pattern.compile("[a-f0-9]{64}\\.(?:png|wav|mp3|ogg|m4a)");
    static final int MAX_VOICE=3_000_000;
    static final int MAX_AVATAR=1_200_000;
    private CoachMedia() {}

    static boolean validName(String name) { return name!=null&&NAME.matcher(name).matches(); }
    static byte[] read(InputStream is,int limit) throws IOException {
        if(is==null) throw new IOException("missing media");
        try(InputStream in=is; ByteArrayOutputStream out=new ByteArrayOutputStream()) {
            byte[] buf=new byte[32768];
            for(int n;(n=in.read(buf))!=-1;) {
                if(n<=0||n>limit-out.size()) throw new IOException("media size");
                out.write(buf,0,n);
            }
            if(out.size()==0) throw new IOException("missing media");
            return out.toByteArray();
        }
    }
    static byte[] avatar(InputStream in) throws IOException {
        byte[] source=read(in,12_000_000);
        BitmapFactory.Options size=new BitmapFactory.Options();
        size.inJustDecodeBounds=true;
        BitmapFactory.decodeByteArray(source,0,source.length,size);
        if(size.outWidth<=0||size.outHeight<=0||size.outWidth>20000||size.outHeight>20000)
            throw new IOException("invalid avatar bounds");
        BitmapFactory.Options opts=new BitmapFactory.Options();
        opts.inSampleSize=1;
        while(Math.max(size.outWidth,size.outHeight)/opts.inSampleSize>1024) opts.inSampleSize*=2;
        Bitmap original=BitmapFactory.decodeByteArray(source,0,source.length,opts);
        if(original==null) throw new IOException("invalid avatar");
        int side=Math.min(original.getWidth(),original.getHeight());
        Bitmap crop=Bitmap.createBitmap(original,(original.getWidth()-side)/2,(original.getHeight()-side)/2,side,side);
        Bitmap scaled=side>512?Bitmap.createScaledBitmap(crop,512,512,true):crop;
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        if(!scaled.compress(Bitmap.CompressFormat.PNG,100,out)||out.size()>MAX_AVATAR) throw new IOException("avatar output");
        return out.toByteArray();
    }
    static String voiceExtension(byte[] b) throws IOException {
        if(b.length<24) throw new IOException("short audio");
        if(ascii(b,0,"RIFF")&&ascii(b,8,"WAVE")) return "wav";
        if(ascii(b,0,"OggS")) return "ogg";
        if(ascii(b,0,"ID3")||((b[0]&255)==255&&(b[1]&224)==224&&(b[1]&6)!=0)) return "mp3";
        if(ascii(b,4,"ftyp")&&(ascii(b,8,"M4A ")||ascii(b,8,"isom")||ascii(b,8,"mp42"))) return "m4a";
        throw new IOException("unknown audio");
    }
    static void validateDuration(Context c,String blob) throws Exception {
        validateDurationFile(file(c,blob));
    }
    static void validateDurationFile(File file) throws Exception {
        android.media.MediaMetadataRetriever audio=new android.media.MediaMetadataRetriever();
        try {
            audio.setDataSource(file.getAbsolutePath());
            String present=audio.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO);
            String duration=audio.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION);
            if(!"yes".equalsIgnoreCase(present)||duration==null||Long.parseLong(duration)<=0
                    ||Long.parseLong(duration)>30_000) throw new IOException("invalid clip length or track");
        } finally { audio.release(); }
    }
    private static boolean ascii(byte[] b,int at,String s) {
        if(at+s.length()>b.length)return false;
        for(int i=0;i<s.length();i++) if(b[at+i]!=(byte)s.charAt(i)) return false;
        return true;
    }
    static File file(Context c,String name) throws IOException {
        if(!validName(name)) throw new IOException("invalid media reference");
        return new File(new File(c.getFilesDir(),"coach-media-v1"),name);
    }
    // One conservative pass per process, based on the first successful profile read.
    // Pin blobs touched by concurrent media imports and restored editors until it ends.
    private static Set<String> pinned=new HashSet<>();
    private static boolean sweeping;
    private static void references(String json,Set<String> keep){
        Matcher match=NAME.matcher(json);
        while(match.find())keep.add(match.group());
    }
    static synchronized void retainDraft(JSONObject draft){
        if(pinned!=null)references(draft.toString(),pinned);
    }
    private static synchronized void retain(String name){
        if(pinned!=null)pinned.add(name);
    }
    static synchronized void sweepOnce(Context c,String saved) {
        if(sweeping||pinned==null)return;
        final Context app=c.getApplicationContext();
        if(app==null)return;
        sweeping=true;
        new Thread(()->{
            try {
                Set<String> keep=new HashSet<>();
                references(saved,keep);
                File[] drafts=app.getCacheDir().listFiles((dir,n)->n.startsWith("coach-editor-")&&n.endsWith(".json"));
                if(drafts==null)return;
                for(File file:drafts){
                    String raw=new String(read(new FileInputStream(file),MyCoaches.MAX_PROFILE_BYTES),StandardCharsets.UTF_8);
                    references(new JSONObject(raw).toString(),keep);
                }
                File dir=new File(app.getFilesDir(),"coach-media-v1");
                File[] media=dir.listFiles();
                if(media==null)return;
                long cutoff=System.currentTimeMillis()-24L*60*60*1000;
                for(File file:media){
                    String name=file.getName();
                    if(!validName(name)||keep.contains(name)||!file.isFile())continue;
                    long modified=file.lastModified();
                    if(modified<=0||modified>=cutoff)continue;
                    synchronized(CoachMedia.class){
                        if(!pinned.contains(name))file.delete();
                    }
                }
            }catch(Exception ignored){ /* unreadable draft: leave its media alone */ }
            finally { synchronized(CoachMedia.class){pinned=null;} }
        },"coach-media-cleanup").start();
    }
    static String save(Context c,byte[] content,String ext) throws Exception {
        String name=ApkRepacker.digest(content)+"."+ext;
        retain(name);
        File dest=file(c,name), parent=dest.getParentFile();
        if(!parent.isDirectory()&&!parent.mkdirs()) throw new IOException("media directory");
        if(!dest.isFile()) {
            File tmp=File.createTempFile("coach-media-",".tmp",parent);
            try {
                try(FileOutputStream out=new FileOutputStream(tmp)){out.write(content);out.getFD().sync();}
                if(!tmp.renameTo(dest)&&!dest.isFile()) throw new IOException("save media");
            } finally { if(tmp.exists())tmp.delete(); }
        }
        return name;
    }
    static byte[] verified(Context c,String name) throws Exception {
        byte[] bin=read(new FileInputStream(file(c,name)),name.endsWith(".png")?MAX_AVATAR:MAX_VOICE);
        if(!name.substring(0,64).equals(ApkRepacker.digest(bin))) throw new IOException("media checksum");
        return bin;
    }
}
