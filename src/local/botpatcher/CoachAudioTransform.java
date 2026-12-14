package local.botpatcher;

import com.android.tools.smali.dexlib2.Opcode;
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction3rc;
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.iface.instruction.*;
import com.android.tools.smali.dexlib2.iface.reference.*;
import com.android.tools.smali.dexlib2.immutable.ImmutableClassDef;
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod;
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference;
import com.android.tools.smali.dexlib2.writer.io.MemoryDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import java.io.*;
import java.util.*;
import java.util.zip.*;

/** A validated insert before the existing Play Coach pronunciation/cancel dispatches. */
final class CoachAudioTransform {
    private static final String ENGINE="Lcom/chess/features/versusbots/game/BotGameEngine";
    private static final String PREFIX=ENGINE+"$applySideEffect$";
    private static final String PLAY=PREFIX+"11$1;";
    private static final String VOICE="Lcom/chess/coach/VoicePhrase;";
    private static final String COACH="Lcom/chess/coach/Coach;";
    private static final String LIST="Ljava/util/List;";
    private static final String LONG="Ljava/lang/Long;";
    private static final String STR="Ljava/lang/String;";
    private static final String OBJECT="Ljava/lang/Object;";
    private static final List<String> AUDIO_ARGS=Arrays.asList(LIST,LONG,LONG,COACH);
    private static final MethodReference HOOK=new ImmutableMethodReference(
            "Llocal/chesscoach/CoachAudio;","dispatched",AUDIO_ARGS,"V");
    private CoachAudioTransform() {}
    private static void must(boolean pass,String failure) throws IOException {
        if(!pass)throw new IOException("incompatible custom coach audio: "+failure);
    }
    private static void layout(boolean pass, String failure) throws IOException {
        if (!pass) throw new FeatureOperations.UnsupportedLayout("coach audio incompatible: " + failure);
    }
    private static boolean same(CharSequence got,String expected) {return expected.contentEquals(got);}
    private static boolean requiredClass(String desc) {
        return PLAY.equals(desc) || (PREFIX+"9;").equals(desc) || (PREFIX+"10;").equals(desc);
    }
    private static boolean matchesNative(MethodReference call) {
        String owner=call.getDefiningClass();
        List<? extends CharSequence> p=call.getParameterTypes();
        if(!(owner.equals("Lcom/chess/coach/n0;")&&call.getName().equals("c5"))
                && !(owner.equals("Lcom/chess/coach/f0;")&&call.getName().equals("R4")))return false;
        if(!OBJECT.equals(call.getReturnType())||p.size()!=8||!same(p.get(0),owner))return false;
        for(int i=0;i<4;i++)if(!same(p.get(i+1),AUDIO_ARGS.get(i)))return false;
        return same(p.get(5),"Lkotlin/jvm/functions/Function1;")&&same(p.get(7),"I")
                && p.get(6).toString().matches("Lcom/google/android/[a-z][a-z0-9]{0,5};");
    }
    private static void assertTextField(ClassDef voice) throws IOException {
        int found=0;
        for(Method m:voice.getMethods()) {
            List<? extends CharSequence> p=m.getParameterTypes();
            if(!m.getName().equals("<init>")||m.getImplementation()==null||p.size()!=2
                    ||!same(p.get(0),STR)||!same(p.get(1),STR)) continue;
            boolean text=false, stores=false;
            int first=m.getImplementation().getRegisterCount()-2;
            for(Instruction x:m.getImplementation().getInstructions()) {
                if(!(x instanceof ReferenceInstruction)) continue;
                Reference r=((ReferenceInstruction)x).getReference();
                if(r instanceof StringReference && ((StringReference)r).getString().equals("text")) text=true;
                if(x.getOpcode()==Opcode.IPUT_OBJECT && r instanceof FieldReference
                        && x instanceof TwoRegisterInstruction) {
                    FieldReference f=(FieldReference)r;
                    TwoRegisterInstruction regs=(TwoRegisterInstruction)x;
                    if(VOICE.equals(f.getDefiningClass())&&f.getName().equals("a")&&STR.equals(f.getType())
                            && regs.getRegisterA()==first && regs.getRegisterB()==first-1) stores=true;
                }
            }
            if(text&&stores)found++;
        }
        layout(found==1,"native VoicePhrase text changed");
    }
    private static ClassDef patch(ClassDef cls) throws Exception {
        List<Method> methods=new ArrayList<>();
        int count=0;
        for(Method m:cls.getMethods()) {
            if(!m.getName().equals("invokeSuspend")||m.getImplementation()==null) {
                methods.add(m);
                continue;
            }
            MutableMethodImplementation build=new MutableMethodImplementation(m.getImplementation());
            List<? extends Instruction> code=build.getInstructions();
            int insert=-1, begin=-1;
            for(int i=1;i<code.size()-1;i++) {
                Instruction x=code.get(i);
                if(!(x instanceof ReferenceInstruction))continue;
                Reference r=((ReferenceInstruction)x).getReference();
                if(r instanceof MethodReference && HOOK.equals(r)) must(false,"audio hook already present");
                if(!(r instanceof MethodReference)||!matchesNative((MethodReference)r))continue;
                layout(insert<0&&x.getOpcode()==Opcode.INVOKE_STATIC_RANGE&&x instanceof RegisterRangeInstruction
                        &&code.get(i+1).getOpcode()==Opcode.MOVE_RESULT_OBJECT,"dispatch call shape");
                RegisterRangeInstruction regs=(RegisterRangeInstruction)x;
                layout(regs.getRegisterCount()==8&&regs.getStartRegister()+8<=build.getRegisterCount(),"dispatch arguments");
                if(PLAY.equals(cls.getType())) {
                    // In both tested versions the final MOVE_OBJECT_FROM16 supplies the non-null phrases argument.
                    Instruction prev=code.get(i-1);
                    layout(prev.getOpcode()==Opcode.MOVE_OBJECT_FROM16&&prev instanceof TwoRegisterInstruction
                            &&((TwoRegisterInstruction)prev).getRegisterA()==regs.getStartRegister()+1,"phrase register");
                }
                insert=i;
                begin=regs.getStartRegister()+1;
            }
            if(insert<0) methods.add(m);
            else {
                build.addInstruction(insert,new BuilderInstruction3rc(Opcode.INVOKE_STATIC_RANGE,begin,4,HOOK));
                methods.add(new ImmutableMethod(m.getDefiningClass(),m.getName(),m.getParameters(),
                        m.getReturnType(),m.getAccessFlags(),m.getAnnotations(),m.getHiddenApiRestrictions(),build));
                count++;
            }
        }
        layout(count==1,"playback or cancellation seam changed");
        return new ImmutableClassDef(cls.getType(),cls.getAccessFlags(),cls.getSuperclass(),
                cls.getInterfaces(),cls.getSourceFile(),cls.getAnnotations(),cls.getFields(),methods);
    }
    private static byte[] read(ZipFile zip, ZipEntry e) throws IOException {
        must(e!=null&&!e.isDirectory()&&e.getSize()>112&&e.getSize()<32_000_000,"DEX member size");
        byte[] b=new byte[(int)e.getSize()];
        try(DataInputStream in=new DataInputStream(zip.getInputStream(e))) {in.readFully(b);}
        return b;
    }

    /** Rewrites only the containing DEX (classes4 on both builds), preserving earlier overlays. */
    static void apply(File stock, Map<String,byte[]> result) throws Exception {
        Map<String,byte[]> staged=new LinkedHashMap<>();
        Set<String> sites=new HashSet<>();
        int voices=0;
        try(ZipFile zip=new ZipFile(stock)) {
            List<String> dex=new ArrayList<>();
            for(Enumeration<? extends ZipEntry> it=zip.entries();it.hasMoreElements();) {
                String n=it.nextElement().getName();
                if(n.matches("classes(?:[2-9]|[1-9][0-9])?[.]dex")) dex.add(n);
            }
            layout(!dex.isEmpty()&&dex.size()<=28,"DEX count");
            for(String slot:dex) {
                byte[] src=result.get(slot);
                if(src==null) src=read(zip,zip.getEntry(slot));
                DexBackedDexFile source=new DexBackedDexFile(null,src);
                Map<String,ClassDef> changed=new HashMap<>();
                for(ClassDef cls:source.getClasses()) {
                    String type=cls.getType();
                    if(VOICE.equals(type)) { assertTextField(cls); voices++; }
                    if(requiredClass(type)) {
                        must(sites.add(type),"duplicate game side effect");
                        changed.put(type,patch(cls));
                    }
                }
                if(changed.isEmpty()) continue;
                DexPool pool=new DexPool(source.getOpcodes());
                for(ClassDef cls:source.getClasses())pool.internClass(changed.getOrDefault(cls.getType(),cls));
                MemoryDataStore out=new MemoryDataStore(); try {
                    pool.writeTo(out);
                    staged.put(slot,out.getData());
                } finally { out.close(); }
            }
        }
        layout(voices==1&&sites.size()==3&&!staged.isEmpty(),"required gameplay anchors not found");
        result.putAll(staged);
    }
}
