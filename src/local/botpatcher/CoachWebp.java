package local.botpatcher;

import java.io.*;
import java.util.Arrays;

/** Minimal WebP animation mux for full-canvas, lossless frames produced by Android. */
final class CoachWebp {
    private CoachWebp(){}
    private static void le(ByteArrayOutputStream out,int v,int size) {
        for(int i=0;i<size;i++)out.write(v >>> (8*i) & 255);
    }
    private static boolean tag(byte[] b,int at,String s) {
        if(at<0||at+s.length()>b.length)return false;
        for(int i=0;i<s.length();i++)if(b[at+i]!=(byte)s.charAt(i))return false;
        return true;
    }
    private static void four(ByteArrayOutputStream out,String s) {
        for(int i=0;i<4;i++)out.write(s.charAt(i));
    }
    private static void chunk(ByteArrayOutputStream out,String type,byte[] content) throws IOException {
        four(out,type);le(out,content.length,4);out.write(content);
        if((content.length&1)!=0)out.write(0);
    }
    static byte[] turn(byte[] b) throws IOException {
        if(b.length<26||!tag(b,0,"RIFF")||!tag(b,8,"WEBP"))throw new IOException("invalid still");
        for(int i=12;i<=b.length-8;){
            long n=0; for(int j=0;j<4;j++)n|=(b[i+4+j]&255L)<<(8*j);
            long next=i+8L+n+(n&1);
            if(next>b.length||n==0)throw new IOException("invalid chunk");
            if(tag(b,i,"VP8L")&&b[i+8]==0x2f)return Arrays.copyOfRange(b,i,(int)next);
            i=(int)next;
        }
        throw new IOException("no lossless frame");
    }
    static byte[] build(int side,byte[][] stills) throws IOException {
        if(side<32||side>256||stills.length<2||stills.length>24)throw new IOException("animation limits");
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        four(out,"WEBP");
        ByteArrayOutputStream config=new ByteArrayOutputStream();
        le(config,0x12,4);le(config,side-1,3);le(config,side-1,3);
        chunk(out,"VP8X",config.toByteArray());
        chunk(out,"ANIM",new byte[]{0,0,0,0,1,0});
        for(int i=0;i<stills.length;i++){
            ByteArrayOutputStream frame=new ByteArrayOutputStream();
            le(frame,0,3);le(frame,0,3);le(frame,side-1,3);le(frame,side-1,3);
            le(frame,i==stills.length-1?2000:70,3);le(frame,2,1);
            frame.write(turn(stills[i]));
            chunk(out,"ANMF",frame.toByteArray());
            if(out.size()>800_000)throw new IOException("animation budget");
        }
        ByteArrayOutputStream file=new ByteArrayOutputStream();
        four(file,"RIFF");le(file,out.size(),4);out.writeTo(file);
        return file.toByteArray();
    }
}
