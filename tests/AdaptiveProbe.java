package local.botpatcher;
import java.io.*;
import java.nio.file.*;
import java.util.*;
public class AdaptiveProbe {
 public static void main(String[] args)throws Exception{
  if(args[0].equals("inspect")){System.out.println(SpeechTransform.inspect(new File(args[1])));return;}
  File dest=new File(args[2]);dest.mkdirs();
  Map<String,byte[]> r=SpeechTransform.transform(new File(args[1]),dest,Files.readAllBytes(Paths.get(args[3])));
  for(Map.Entry<String,byte[]> e:r.entrySet()){Files.write(new File(dest,e.getKey()).toPath(),e.getValue());System.out.println(e.getKey()+" "+SpeechTransform.hex(e.getValue()));}
 }
}
