package local.botpatcher;

import java.io.*;
import java.util.*;
import java.util.zip.*;

/** Small versioned archive container. No ZIP entry is ever used as a filesystem path. */
final class CoachArchive {
    static final int MAX_MANIFEST=4_100_000, MAX_MEDIA=36_000_000, MAX_FILES=1025;
    private static final String MANIFEST="manifest.json", MEDIA="media/";
    private CoachArchive() {}
    static final class Contents {
        final byte[] manifest;
        final Map<String,byte[]> media;
        Contents(byte[] manifest,Map<String,byte[]> media){this.manifest=manifest;this.media=media;}
    }
    static void write(OutputStream destination,byte[] manifest,Map<String,byte[]> media) throws Exception {
        if(destination==null||manifest.length==0||manifest.length>MAX_MANIFEST||media.size()>MAX_FILES)
            throw new IOException("coach archive limit");
        long total=0;
        for(Map.Entry<String,byte[]> data:media.entrySet()){
            checkMedia(data.getKey(),data.getValue());
            total+=data.getValue().length;
            if(total>MAX_MEDIA)throw new IOException("coach archive media limit");
        }
        try(ZipOutputStream zip=new ZipOutputStream(destination)){
            zip.setLevel(5);
            entry(zip,MANIFEST,manifest);
            for(Map.Entry<String,byte[]> file:new TreeMap<>(media).entrySet()) entry(zip,MEDIA+file.getKey(),file.getValue());
        }
    }
    static Contents read(InputStream source) throws Exception {
        if(source==null)throw new IOException("missing coach archive");
        Map<String,byte[]> files=new LinkedHashMap<>();
        long total=0;
        try(ZipInputStream zip=new ZipInputStream(new BufferedInputStream(source))){
            ZipEntry manifest=zip.getNextEntry();
            if(manifest==null||manifest.isDirectory()||!MANIFEST.equals(manifest.getName()))
                throw new IOException("invalid coach archive header");
            byte[] metadata=readEntry(zip,MAX_MANIFEST);
            zip.closeEntry();
            ZipEntry entry;
            while((entry=zip.getNextEntry())!=null){
                String full=entry.getName();
                if(entry.isDirectory()||!full.startsWith(MEDIA)||files.size()>=MAX_FILES)
                    throw new IOException("unexpected coach archive entry");
                String name=full.substring(MEDIA.length());
                if(!CoachMedia.validName(name)||files.containsKey(name))
                    throw new IOException("invalid or duplicate coach media path");
                int cap=name.endsWith(".png")?CoachMedia.MAX_AVATAR:CoachMedia.MAX_VOICE;
                byte[] data=readEntry(zip,(int)Math.min(cap,MAX_MEDIA-total));
                zip.closeEntry();
                checkMedia(name,data);
                total+=data.length;
                files.put(name,data);
            }
            return new Contents(metadata,files);
        }
    }
    private static void checkMedia(String name,byte[] data) throws Exception {
        if(!CoachMedia.validName(name)||data==null||data.length<=0
                ||data.length>(name.endsWith(".png")?CoachMedia.MAX_AVATAR:CoachMedia.MAX_VOICE)
                ||!name.substring(0,64).equals(ApkRepacker.digest(data)))
            throw new IOException("coach media checksum or limit");
    }
    private static void entry(ZipOutputStream zip,String path,byte[] data)throws IOException {
        ZipEntry entry=new ZipEntry(path);
        entry.setTime(0L);
        zip.putNextEntry(entry);zip.write(data);zip.closeEntry();
    }
    private static byte[] readEntry(InputStream in,int max)throws IOException {
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        byte[] buffer=new byte[32768];
        for(int n;(n=in.read(buffer))!=-1;){
            if(n<=0||n>max-out.size())throw new IOException("coach archive entry too large");
            out.write(buffer,0,n);
        }
        if(out.size()==0)throw new IOException("empty coach archive entry");
        return out.toByteArray();
    }
}
