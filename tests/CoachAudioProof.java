package local.botpatcher;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import com.android.tools.smali.dexlib2.Opcode;
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.instruction.*;
public class CoachAudioProof {
 public static void main(String[] args) throws Exception {
   verify(new File(args[0]),Collections.emptyMap());
   verify(new File(args[1]),Collections.emptyMap());
   Map<String,byte[]> prepared=new LinkedHashMap<>();
   try(ZipFile zip=new ZipFile(args[2])) {
     for(String n:List.of("classes3.dex","classes4.dex","classes5.dex","classes9.dex","classes10.dex")) {
       ZipEntry e=zip.getEntry(n);
       if(e!=null)prepared.put(n,zip.getInputStream(e).readAllBytes());
     }
   }
   verify(new File(args[1]),prepared);
 }
 private static void verify(File app, Map<String,byte[]> prior) throws Exception {
   Map<String,byte[]> result=new LinkedHashMap<>(prior);
   CoachAudioTransform.apply(app,result);
   int hooks=0,nativeCalls=0, priorCoachCalls=0;
   for(var e:result.entrySet()) {
     var d=new DexBackedDexFile(null,e.getValue());
     for(var c:d.getClasses()) {
       boolean target=c.getType().startsWith("Lcom/chess/features/versusbots/game/BotGameEngine$applySideEffect$");
       for(var m:c.getMethods()) {
         if(m.getImplementation()==null)continue;
         Instruction pending=null;
         for(var i:m.getImplementation().getInstructions()) {
           if(pending instanceof RegisterRangeInstruction hook) {
             if(!(i instanceof RegisterRangeInstruction nativeCall)||i.getOpcode()!=Opcode.INVOKE_STATIC_RANGE
                  ||!(i instanceof ReferenceInstruction ref)||!ref.getReference().toString().contains("Ljava/util/List;Ljava/lang/Long;Ljava/lang/Long;Lcom/chess/coach/Coach;")
                  ||hook.getStartRegister()!=nativeCall.getStartRegister()+1||hook.getRegisterCount()!=4) throw new AssertionError("incorrect stock call/registers");
             nativeCalls++;
             pending=null;
           }
           if(i instanceof ReferenceInstruction ref) {
             String r=ref.getReference().toString();
             if(r.startsWith("Llocal/chesscoach/LocalCoach;->"))priorCoachCalls++;
             if(r.startsWith("Llocal/chesscoach/CoachAudio;->dispatched(")) {
               hooks++;
               if(!target||i.getOpcode()!=Opcode.INVOKE_STATIC_RANGE)throw new AssertionError("wrong class or opcode");
               pending=i;
             }
           }
         }
         if(pending!=null)throw new AssertionError("missing native invoke after hook");
       }
     }
   }
   if(hooks!=3||nativeCalls!=3||!prior.isEmpty()&&priorCoachCalls==0) throw new AssertionError("audio="+hooks+" native="+nativeCalls+" existing="+priorCoachCalls);
   Map<String,byte[]> before=new LinkedHashMap<>(result);
   try { CoachAudioTransform.apply(app,result); throw new AssertionError("duplicate injection accepted"); }
   catch(IOException expected) { if(!before.equals(result))throw new AssertionError("partial mutation"); }
   System.out.println(app.getName()+": three gameplay hooks, original native dispatch retained, duplicate refused atomically");
 }
}
