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

/** A validated insert at the Play Coach setup greeting, never in the card gallery. */
final class CoachSetupTransform {
    private static final String STATE="Lcom/chess/features/versusbots/coach/CoachGameSetupViewModel$a;";
    private static final String COACH="Lcom/chess/coach/Coach;", STR="Ljava/lang/String;";
    private static final String COMPOSE="Landroidx/compose/runtime/a;";
    private static final String BUBBLE="Lcom/chess/palette/compose/component/coach/i;";
    private static final List<String> DRAW=Arrays.asList(COACH,"I",COMPOSE,"I");
    private static final List<String> DISPLAY=Arrays.asList("I","I",COMPOSE,"Landroidx/compose/ui/b;",STR,"Z");
    private static final MethodReference HOOK=new ImmutableMethodReference("Llocal/chesscoach/LocalCoach;",
        "setupGreeting",Arrays.asList(STR,COACH,"I"),STR);
    private CoachSetupTransform(){}
    private static Object ref(Instruction i) {return i instanceof ReferenceInstruction?((ReferenceInstruction)i).getReference():null;}
    private static boolean sig(MethodReference r,List<String> p,String ret){List<? extends CharSequence> got=r.getParameterTypes();
        if(got.size()!=p.size()||!ret.equals(r.getReturnType()))return false;
        for(int i=0;i<p.size();i++)if(!p.get(i).contentEquals(got.get(i)))return false;
        return true;}
    private static Method apply(Method m) throws IOException {
        if(!m.getName().equals("invoke")||m.getImplementation()==null)return m;
        MutableMethodImplementation b=new MutableMethodImplementation(m.getImplementation());
        List<? extends Instruction> code=b.getInstructions();
        int anchor=-1;
        int state=-100;
        for(int i=0;i<code.size();i++){
            Instruction x=code.get(i); Object r=ref(x);
            if(x.getOpcode()==Opcode.CHECK_CAST && r instanceof TypeReference && STATE.equals(((TypeReference)r).getType()))
                state=i;
            if(i-state>35||x.getOpcode()!=Opcode.INVOKE_STATIC||!(x instanceof FiveRegisterInstruction)
                    ||!(r instanceof MethodReference)||!sig((MethodReference)r,DRAW,STR)||i<3||i+6>=code.size()) continue;
            if(code.get(i+1).getOpcode()!=Opcode.MOVE_RESULT_OBJECT||!(code.get(i+1) instanceof OneRegisterInstruction))continue;
            Object display=ref(code.get(i+6));
            if(code.get(i+6).getOpcode()!=Opcode.INVOKE_STATIC_RANGE||!(display instanceof MethodReference)
                    ||!BUBBLE.equals(((MethodReference)display).getDefiningClass())
                    ||!sig((MethodReference)display,DISPLAY,"V"))continue;
            FiveRegisterInstruction str=(FiveRegisterInstruction)x;
            int value=((OneRegisterInstruction)code.get(i+1)).getRegisterA();
            if(value!=((RegisterRangeInstruction)code.get(i+6)).getStartRegister()+4
                    ||value>15||value==str.getRegisterC()||value==str.getRegisterD())continue;
            Object field=ref(code.get(i-3));
            if(!(field instanceof FieldReference)||!STATE.equals(((FieldReference)field).getDefiningClass())
                    ||!COACH.equals(((FieldReference)field).getType())
                    ||!(code.get(i-3) instanceof TwoRegisterInstruction)
                    ||((TwoRegisterInstruction)code.get(i-3)).getRegisterA()!=str.getRegisterC())continue;
            if(anchor!=-1)throw new FeatureOperations.UnsupportedLayout("ambiguous coach setup renderer");
            anchor=i;
        }
        if(anchor<0)return m;
        FiveRegisterInstruction nativeCall=(FiveRegisterInstruction)code.get(anchor);
        int value=((OneRegisterInstruction)code.get(anchor+1)).getRegisterA();
        b.addInstruction(anchor+2,new BuilderInstruction35c(Opcode.INVOKE_STATIC,3,value,
                nativeCall.getRegisterC(),nativeCall.getRegisterD(),0,0,HOOK));
        b.addInstruction(anchor+3,new BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT,value));
        return new ImmutableMethod(m.getDefiningClass(),m.getName(),m.getParameters(),m.getReturnType(),
                m.getAccessFlags(),m.getAnnotations(),m.getHiddenApiRestrictions(),b);
    }
    static boolean install(File stock,Map<String,byte[]> result) throws Exception {
        byte[] replacement=null;String slot=null;
        try(ZipFile zip=new ZipFile(stock)){
            for(Enumeration<? extends ZipEntry> it=zip.entries();it.hasMoreElements();){
                ZipEntry e=it.nextElement();String name=e.getName();
                if(!name.matches("classes(?:[2-9]|[1-9][0-9])?[.]dex"))continue;
                byte[] bytes=result.get(name);
                if(bytes==null){
                    if(e.getSize()<112||e.getSize()>32_000_000)throw new IOException("setup DEX size");
                    bytes=new byte[(int)e.getSize()];
                    try(DataInputStream in=new DataInputStream(zip.getInputStream(e))){in.readFully(bytes);}
                }
                DexBackedDexFile dex=new DexBackedDexFile(null,bytes);
                ClassDef changed=null;
                for(ClassDef c:dex.getClasses()){
                    if(!c.getType().startsWith("Lcom/chess/features/path/ui/")&&!c.getType().startsWith("Lcom/chess/coach/ui/"))continue;
                    ArrayList<Method> members=new ArrayList<>();int n=0;
                    for(Method m:c.getMethods()){
                        Method edit=apply(m);
                        members.add(edit);
                        if(edit!=m)n++;
                    }
                    if(n==0)continue;
                    if(n!=1||changed!=null||slot!=null)throw new FeatureOperations.UnsupportedLayout("ambiguous setup hook");
                    changed=new ImmutableClassDef(c.getType(),c.getAccessFlags(),c.getSuperclass(),c.getInterfaces(),
                            c.getSourceFile(),c.getAnnotations(),c.getFields(),members);
                }
                if(changed==null)continue;
                DexPool pool=new DexPool(dex.getOpcodes());String type=changed.getType();
                for(ClassDef c:dex.getClasses())pool.internClass(type.equals(c.getType())?changed:c);
                MemoryDataStore out=new MemoryDataStore();
                try{pool.writeTo(out);replacement=out.getData();slot=name;}finally{out.close();}
            }
        }
        if(slot==null)return false;
        result.put(slot,replacement);return true;
    }
}
