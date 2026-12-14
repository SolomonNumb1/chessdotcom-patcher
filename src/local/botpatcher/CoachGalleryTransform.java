package local.botpatcher;

import com.android.tools.smali.dexlib2.Opcode;
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction11x;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction35c;
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.*;
import com.android.tools.smali.dexlib2.iface.instruction.*;
import com.android.tools.smali.dexlib2.iface.reference.*;
import com.android.tools.smali.dexlib2.immutable.*;
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference;
import com.android.tools.smali.dexlib2.writer.io.MemoryDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import java.io.*;
import java.util.*;
import java.util.zip.*;

final class CoachGalleryTransform {
    private static final String DIR="Lcom/chess/features/settings/coach/";
    private static final String DIALOG=DIR+"ChooseYourCoachDialogV2ViewModel";
    private static final String SELECT=DIR+"SelectCoachViewModel";
    private static final String COACH="Lcom/chess/coach/Coach;", VOICE="Lcom/chess/coach/VoicePhrase;";
    private static final String RIVE="Lapp/rive/RiveFileSource;", LIST="Ljava/util/List;";
    private static final MethodReference HOOK=new ImmutableMethodReference("Llocal/chesscoach/LocalCoach;",
        "galleryPhrase",Arrays.asList(VOICE,COACH,"Z"),VOICE);
    private static final MethodReference CLOSE=new ImmutableMethodReference("Llocal/chesscoach/CoachAudio;",
        "closeGallery",Collections.emptyList(),"V");
    private static final String SETUP="Lcom/chess/features/versusbots/coach/CoachGameSetupViewModel$";
    private static final String GAME="Lcom/chess/features/versusbots/game/BotGameViewModel$";
    private static final MethodReference PREFERENCE=new ImmutableMethodReference("Llocal/chesscoach/CoachAudio;",
        "voicePreference",Collections.singletonList("Z"),"V");
    private CoachGalleryTransform(){}
    // Observe the actual preference as received by setup and gameplay, including
    // cold starts that skip the picker. Never override the original result.
    private static boolean preference(MutableMethodImplementation b) {
        List<? extends Instruction> code=b.getInstructions();
        boolean found=false;
        for(int i=code.size()-2;i>=0;i--){
            Instruction x=code.get(i), result=code.get(i+1);
            if(x.getOpcode()!=Opcode.INVOKE_VIRTUAL && x.getOpcode()!=Opcode.INVOKE_VIRTUAL_RANGE)continue;
            Object target=ref(x);
            if(!(target instanceof MethodReference)||result.getOpcode()!=Opcode.MOVE_RESULT)continue;
            MethodReference r=(MethodReference)target;
            if(!"Lcom/chess/coach/CoachPreferences;".equals(r.getDefiningClass())
                    ||!"getVoiceEnabled".equals(r.getName())||!r.getParameterTypes().isEmpty()
                    ||!"Z".equals(r.getReturnType()))continue;
            int reg=((OneRegisterInstruction)result).getRegisterA();
            b.addInstruction(i+2,new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction3rc(
                    Opcode.INVOKE_STATIC_RANGE,reg,1,PREFERENCE));
            found=true;
        }
        return found;
    }
    private static Object ref(Instruction i) {return i instanceof ReferenceInstruction?((ReferenceInstruction)i).getReference():null;}
    private static int hook(MutableMethodImplementation b,boolean dialog)throws IOException {
        List<? extends Instruction> code=b.getInstructions();
        int at=-1;
        int nVoice=dialog?2:3,nMute=dialog?8:4;
        for(int i=1;i<code.size()-1;i++){
            Instruction x=code.get(i);Object v=ref(x);
            if(x.getOpcode()!=Opcode.INVOKE_DIRECT_RANGE||!(v instanceof MethodReference))continue;
            MethodReference r=(MethodReference)v;
            List<? extends CharSequence> p=r.getParameterTypes();
            if(!r.getDefiningClass().startsWith("Lcom/chess/settings/ui/coach/")||!r.getName().equals("<init>")
                ||p.size()!=(dialog?11:9)||!COACH.contentEquals(p.get(0))||!RIVE.contentEquals(p.get(1))
                ||!VOICE.contentEquals(p.get(nVoice))||!LIST.contentEquals(p.get(dialog?3:2))
                ||!"Z".contentEquals(p.get(nMute))||code.get(i+1).getOpcode()!=Opcode.RETURN_OBJECT)continue;
            if(at>=0)throw new FeatureOperations.UnsupportedLayout("ambiguous gallery model");
            at=i;
        }
        if(at<0)return 0;
        int from=((RegisterRangeInstruction)code.get(at)).getStartRegister()+1;
        if(from+nVoice>15||from+nMute>15)throw new FeatureOperations.UnsupportedLayout("gallery registers");
        b.addInstruction(at,new BuilderInstruction35c(Opcode.INVOKE_STATIC,3,from+nVoice,from,from+nMute,0,0,HOOK));
        b.addInstruction(at+1,new BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT,from+nVoice));
        return 1;
    }
    private static ClassDef patch(ClassDef cls,int[] counts)throws IOException{
        ArrayList<Method> members=new ArrayList<>();String type=cls.getType();boolean changed=false;
        for(Method m:cls.getMethods()){
            boolean close=(DIALOG+";").equals(type)&&m.getName().equals("onCleared")&&m.getParameterTypes().isEmpty();
            boolean draw=m.getName().equals("invokeSuspend")&&!close&&!(DIALOG+";").equals(type);
            boolean policy=type.startsWith(SETUP)||type.startsWith(GAME);
            if(policy) draw=m.getName().equals("emit")||m.getName().equals("invokeSuspend");
            if(m.getImplementation()==null||(!close&&!draw)){members.add(m);continue;}
            MutableMethodImplementation b=new MutableMethodImplementation(m.getImplementation());
            if(policy){
                if(!preference(b)){members.add(m);continue;}
            }else if(close){
                b.addInstruction(0,new BuilderInstruction35c(Opcode.INVOKE_STATIC,0,0,0,0,0,0,CLOSE));
                counts[2]++;
            }else if(hook(b,type.startsWith(DIALOG))==0){members.add(m);continue;}
            else counts[type.startsWith(DIALOG)?0:1]++;
            changed=true;
            members.add(new ImmutableMethod(m.getDefiningClass(),m.getName(),m.getParameters(),m.getReturnType(),
                m.getAccessFlags(),m.getAnnotations(),m.getHiddenApiRestrictions(),b));
        }
        return changed?new ImmutableClassDef(type,cls.getAccessFlags(),cls.getSuperclass(),cls.getInterfaces(),
                cls.getSourceFile(),cls.getAnnotations(),cls.getFields(),members):null;
    }
    static boolean install(File stock,Map<String,byte[]> result)throws Exception {
        Map<String,byte[]> staged=new LinkedHashMap<>();
        int[] counts=new int[3];
        try(ZipFile zip=new ZipFile(stock)){
            for(Enumeration<? extends ZipEntry> it=zip.entries();it.hasMoreElements();){
                ZipEntry e=it.nextElement();String name=e.getName();
                if(!name.matches("classes(?:[2-9]|[1-9][0-9])?[.]dex"))continue;
                byte[] bytes=result.get(name);
                if(bytes==null){
                    if(e.getSize()<112||e.getSize()>32_000_000)throw new IOException("gallery DEX size");
                    bytes=new byte[(int)e.getSize()];
                    try(DataInputStream in=new DataInputStream(zip.getInputStream(e))){in.readFully(bytes);}
                }
                DexBackedDexFile dex=new DexBackedDexFile(null,bytes);
                Map<String,ClassDef> changed=new HashMap<>();
                for(ClassDef c:dex.getClasses()){
                    String t=c.getType();
                    if(!t.startsWith(SETUP)&&!t.startsWith(GAME)&&!t.equals(DIALOG+";")&&!t.equals(DIALOG+"$uiModel$1;")&&!t.equals(SELECT+"$uiModel$1;"))continue;
                    ClassDef next=patch(c,counts);
                    if(next!=null)changed.put(t,next);
                }
                if(changed.isEmpty())continue;
                DexPool pool=new DexPool(dex.getOpcodes());
                for(ClassDef c:dex.getClasses())pool.internClass(changed.getOrDefault(c.getType(),c));
                MemoryDataStore out=new MemoryDataStore();
                try{pool.writeTo(out);staged.put(name,out.getData());}finally{out.close();}
            }
        }
        if(!Arrays.equals(counts,new int[]{1,1,1}))return false;
        result.putAll(staged);return true;
    }
}
