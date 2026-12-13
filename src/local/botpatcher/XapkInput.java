package local.botpatcher;

import java.io.*;
import java.util.*;
import java.util.regex.*;
import java.util.zip.*;

/** Imports only the three supported signed Chess.com splits; archive names are never paths. */
final class XapkInput {
    private static final long FILE_LIMIT = 250_000_000L;
    private static final long ARCHIVE_LIMIT = 420_000_000L;
    private static final Pattern NAME = Pattern.compile(
            "(com[.]chess|base|config[.]arm64_v8a|config[.]xxhdpi)(?:-([0-9]{1,10}))?[.]apk");
    private static final String[] NAMES={"com.chess.apk","config.arm64_v8a.apk","config.xxhdpi.apk"};

    private XapkInput() {}

    static long extract(InputStream source, File dir, File[] output) throws IOException {
        if(source==null || output.length!=NAMES.length) throw new IOException("xapk missing file");
        for(int i=0;i<output.length;i++) {
            if(!dir.equals(output[i].getParentFile()) || !NAMES[i].equals(output[i].getName())
                    || output[i].exists()) throw new IOException("xapk staging");
        }
        File packageZip=new File(dir,"source.xapk");
        try {
            try(InputStream in=source; OutputStream out=new FileOutputStream(packageZip)) {
                copy(in,out,ARCHIVE_LIMIT);
            }
            try(ZipFile zip=new ZipFile(packageZip)) {
                if(zip.size()>128) throw new IOException("xapk too many entries");
                ZipEntry[] selected=new ZipEntry[NAMES.length];
                String version=null;
                for(Enumeration<? extends ZipEntry> rows=zip.entries();rows.hasMoreElements();) {
                    ZipEntry e=rows.nextElement();
                    Matcher name=NAME.matcher(e.getName());
                    if(e.isDirectory()||!name.matches()) continue;
                    String type=name.group(1), suffix=name.group(2);
                    int i="config.arm64_v8a".equals(type)?1:"config.xxhdpi".equals(type)?2:0;
                    if(selected[i]!=null) throw new IOException("xapk duplicate split");
                    if(e.getSize()<=0||e.getSize()>FILE_LIMIT) throw new IOException("xapk split size");
                    if(suffix!=null) {
                        if(version!=null && !version.equals(suffix)) throw new IOException("xapk split versions");
                        version=suffix;
                    }
                    selected[i]=e;
                }
                for(ZipEntry e:selected) if(e==null) throw new IOException("xapk missing arm64 or xxhdpi split");
                for(int i=0;i<output.length;i++) {
                    try(InputStream in=zip.getInputStream(selected[i]); OutputStream out=new FileOutputStream(output[i])) {
                        if(copy(in,out,FILE_LIMIT)!=selected[i].getSize()) throw new IOException("xapk split length");
                    }
                }
                return version==null?-1:Long.parseLong(version);
            }
        } catch(IOException ex) {
            for(File f:output) if(f.isFile()) f.delete();
            throw ex;
        } finally { if(packageZip.isFile()) packageZip.delete(); }
    }

    private static long copy(InputStream in,OutputStream out,long max) throws IOException {
        byte[] bytes=new byte[65536];
        long total=0;
        for(int n;(n=in.read(bytes))!=-1;) {
            if(n<=0||n>max-total) throw new IOException("xapk size limit");
            out.write(bytes,0,n);
            total+=n;
        }
        if(total==0) throw new IOException("xapk empty file");
        return total;
    }
}
