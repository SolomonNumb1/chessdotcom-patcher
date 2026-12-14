package local.botpatcher;

import com.android.tools.smali.dexlib2.*;
import com.android.tools.smali.dexlib2.rewriter.*;
import com.android.tools.smali.dexlib2.builder.*;
import com.android.tools.smali.dexlib2.builder.instruction.*;
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.*;
import com.android.tools.smali.dexlib2.iface.instruction.*;
import com.android.tools.smali.dexlib2.iface.reference.*;
import com.android.tools.smali.dexlib2.immutable.*;
import com.android.tools.smali.dexlib2.immutable.reference.*;
import com.android.tools.smali.dexlib2.writer.io.MemoryDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import java.io.*;
import java.security.*;
import java.util.*;
import java.util.regex.*;
import java.util.zip.*;

final class SpeechTransform {
    private static final String PKG="Lcom/chess/features/versusbots/";
    private static final String SPEECH=PKG+"game/BotHandler$prepareSpeechAssets$assetsSingle$1;";
    private static final String STORE=PKG+"CachingBotsStore$loadDataFromLocalCache$1;";
    private static final String BOT=PKG+"Bot;", PERSON=PKG+"Bot$PersonalityBot;", COACH=PKG+"Bot$CoachBot;";
    private static final String OVER="Llocal/botru/Overlay;", STR="Ljava/lang/String;", OBJ="Ljava/lang/Object;", CTX="Landroid/content/Context;";
    private static final Pattern SLOT=Pattern.compile("classes([2-9]|[1-9][0-9])?[.]dex");
    // The pinned legacy and source-assembled DEX differ only in serialization.
    private static final String ASSEMBLED_HELPER="56c44aa776ede68c7ac38e5373a536195c5a74e19e18a85e37ee4f5c587981cb";
    private static final String HELPER="4a7991483d40667b7cf822d6c6a97fa5b13dc0d9db4d28c5bca0d82500b2e84a";
    private static final String SPEECH_METHOD="856dab637dc72816feb90cf13454c0da0c5791f296a2ec8f7601eba86f094f65";
    private static final Opcodes API=Opcodes.forApi(28);
    private static IOException bad(String s){return new IOException("incompatible speech: "+s);}
    private static void must(boolean b,String why)throws IOException{if(!b)throw bad(why);}
    // A changed target shape may omit dialogue. Malformed input, duplicate classes,
    // a bad helper, output validation and I/O must still fail the entire build.
    private static void compatible(boolean matches,String reason) throws IOException {
        if (!matches) throw new AdaptiveFeatures.UnsupportedSpeech(reason);
    }
    static String hex(byte[] b)throws Exception{
        byte[] h=MessageDigest.getInstance("SHA-256").digest(b);char[] v=new char[64];
        for(int i=0;i<32;i++){v[2*i]=Character.forDigit((h[i]&255)>>>4,16); v[2*i+1]=Character.forDigit(h[i]&15,16);}
        return new String(v);
    }
    private static byte[] read(ZipFile z, ZipEntry e)throws IOException{
        must(e!=null && e.getSize()>0&&e.getSize()<=32*1024*1024,"DEX size");
        byte[] b=new byte[(int)e.getSize()]; try(DataInputStream s=new DataInputStream(z.getInputStream(e))){s.readFully(b);must(s.read()==-1,"DEX length");}
        return b;
    }
    private static DexBackedDexFile dex(byte[] b)throws IOException {
        must(b.length>=112&&b[0]=='d'&&b[1]=='e'&&b[2]=='x'&&b[3]==10&&b[7]==0,"DEX format");
        int ver=Integer.parseInt(new String(b,4,3,java.nio.charset.StandardCharsets.US_ASCII));
        must(ver>=35&&ver<=39,"DEX version");
        return new DexBackedDexFile(null,b);
    }
    private static boolean signature(MethodReference m,String name,String value,String... params) {
        if(!m.getName().equals(name)||!m.getReturnType().equals(value)||m.getParameterTypes().size()!=params.length)return false;
        for(int i=0;i<params.length;i++) if(!params[i].contentEquals(m.getParameterTypes().get(i)))return false;
        return true;
    }
    private static Reference ref(Instruction i){return i instanceof ReferenceInstruction?((ReferenceInstruction)i).getReference():null;}
    private static String type(Instruction i){Reference r=ref(i);return r instanceof TypeReference?((TypeReference)r).getType():"";}
    private static String cacheOwner(ClassDef c)throws IOException{
        String result=null;
        Method anchor=anchor(c,true);
        for(Instruction x:anchor.getImplementation().getInstructions()){
            if (x.getOpcode()!=Opcode.INVOKE_VIRTUAL || !(ref(x) instanceof MethodReference)) continue;
            MethodReference f=(MethodReference)ref(x);
            if(f.getParameterTypes().isEmpty() && f.getReturnType().equals("Lchesscom/bots/v1/ListBotGroupsResponse;")
                    && f.getDefiningClass().matches("Lcom/chess/features/versusbots/[A-Za-z0-9_$]+;")){
                must(result==null,"multiple cache owners");result=f.getDefiningClass();
            }
        }
        compatible(result!=null,"missing cache owner");return result;
    }
    private static Method anchor(ClassDef c,boolean speech)throws IOException {
        Method match=null;
        for(Method m:c.getMethods()){
            boolean yes=speech ? signature(m,"invokeSuspend",OBJ,OBJ) :
                    m.getName().equals("<init>")&&m.getParameterTypes().contains(CTX);
            if(yes){must(match==null&&m.getImplementation()!=null,"nonunique method");match=m;}
        }
        compatible(match!=null,"missing method");return match;
    }
    private static Method with(Method m,MethodImplementation impl){
        return new ImmutableMethod(m.getDefiningClass(),m.getName(),m.getParameters(),m.getReturnType(),
                m.getAccessFlags(),m.getAnnotations(),m.getHiddenApiRestrictions(),impl);
    }
    private static byte[] single(ClassDef c)throws Exception {
        MemoryDataStore mem=new MemoryDataStore();
        try {DexPool.writeTo(mem,new ImmutableDexFile(API,Collections.singletonList(c)));return mem.getData();}
        finally{mem.close();}
    }
    private static String fingerprint(Method m)throws Exception {
        MethodImplementation code=m.getImplementation();
        MethodImplementation stripped=new ImmutableMethodImplementation(code.getRegisterCount(),code.getInstructions(),
                code.getTryBlocks(),Collections.emptyList());
        ClassDef sole=new ImmutableClassDef(m.getDefiningClass(),1,OBJ,Collections.emptyList(),null,Collections.emptySet(),
                Collections.emptyList(),Collections.singletonList(with(m,stripped)));
        return hex(single(sole));
    }
    private static List<Instruction> instructions(Method m) {
        List<Instruction> out=new ArrayList<>();for(Instruction i:m.getImplementation().getInstructions())out.add(i);return out;
    }
    private static MethodReference callee(String n,String ret,String... args){return new ImmutableMethodReference(OVER,n,Arrays.asList(args),ret);}
    private static BuilderInstruction invoke(Opcode op,MethodReference r,int... args){
        return new BuilderInstruction35c(op,args.length,args.length>0?args[0]:0,args.length>1?args[1]:0,0,0,0,r);
    }
    private static Method speech(Method m)throws IOException {
        int regs=m.getImplementation().getRegisterCount(),self=regs-2,arg=regs-1;
        compatible(self>=3&&arg<=15,"registers");
        List<Instruction> a=instructions(m);int branch=0,at=-1;MethodReference username=null;
        for(int i=0;i<a.size();i++){
            Instruction ins=a.get(i);Reference r=ref(ins);
            if(ins.getOpcode()==Opcode.INSTANCE_OF && type(ins).equals(COACH))branch=1;
            if(ins.getOpcode()==Opcode.INSTANCE_OF && type(ins).equals(PERSON)){compatible(branch==1,"personality branch");branch=2;}
            if(branch==2&&ins.getOpcode()==Opcode.INVOKE_VIRTUAL && r instanceof MethodReference){
                MethodReference call=(MethodReference)r;
                if(call.getDefiningClass().equals(BOT)&&call.getParameterTypes().isEmpty()&&call.getReturnType().equals(STR)){
                    must(username==null,"bot ID accessor");username=call;
                }
            }
            if(branch==2 && ins.getOpcode()==Opcode.CHECK_CAST && type(ins).equals(STR)){
                compatible(at<0&&i+3<a.size()&&((OneRegisterInstruction)ins).getRegisterA()==arg
                        &&a.get(i+1).getOpcode()==Opcode.NEW_INSTANCE&&((OneRegisterInstruction)a.get(i+1)).getRegisterA()==0
                        &&a.get(i+2).getOpcode()==Opcode.INVOKE_DIRECT&&a.get(i+3).getOpcode()==Opcode.RETURN_OBJECT,"return seam");
                MethodReference wrapper=(MethodReference)ref(a.get(i+2));
                compatible(wrapper.getDefiningClass().equals(type(a.get(i+1)))&&signature(wrapper,"<init>","V",OBJ),"result wrapper");
                at=i+1;
            }
        }
        compatible(at>0&&username!=null,"speech seam absent");
        MutableMethodImplementation mut=new MutableMethodImplementation(m.getImplementation());
        Label next=mut.newLabelForIndex(at);
        BuilderInstruction[] add={
            new BuilderInstruction22c(Opcode.IGET_OBJECT,0,self,new ImmutableFieldReference(SPEECH,"$bot",BOT)),
            new BuilderInstruction22c(Opcode.INSTANCE_OF,1,0,new ImmutableTypeReference(PERSON)),
            new BuilderInstruction21t(Opcode.IF_EQZ,1,next),
            invoke(Opcode.INVOKE_VIRTUAL,username,0),
            new BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT,1),
            invoke(Opcode.INVOKE_STATIC,callee("choose",STR,STR,STR),1,arg),
            new BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT,arg)};
        for(BuilderInstruction b:add)mut.addInstruction(at++,b);
        return with(m,mut);
    }
    private static Method attach(Method m)throws IOException {
        List<Instruction> a=instructions(m);int at=-1,ctx=-1;int words=0,offset=-1;
        for(CharSequence seq:m.getParameterTypes()){String t=seq.toString();if(t.equals(CTX)){must(offset<0,"duplicate Context parameter");offset=words;}words+=(t.equals("D")||t.equals("J"))?2:1;}
        int self=m.getImplementation().getRegisterCount()-words-1;
        compatible(words==2 && self==1 && offset==1 && a.size()==14
                && m.getImplementation().getTryBlocks().isEmpty(),"context constructor shape");
        String[] ops={"const-string","invoke-static","const-string","invoke-static","invoke-direct",
                "iput-object","iput-object","new-instance","","invoke-direct",
                "invoke-static","move-result-object","iput-object","return-void"};
        for(int i=0;i<ops.length;i++) if(i!=8)compatible(a.get(i).getOpcode().name.equals(ops[i]),"context op sequence");
        compatible(a.get(8).getOpcode()==Opcode.CONST_4 || a.get(8).getOpcode()==Opcode.CONST_16 || a.get(8).getOpcode()==Opcode.CONST,"closure tag");
        for(int i=0;i<=2;i+=2){
            compatible(((StringReference)ref(a.get(i))).getString().equals(i==0?"fileManager":"context")
                    && ((OneRegisterInstruction)a.get(i)).getRegisterA()==0,"parameter guards");
            MethodReference f=(MethodReference)ref(a.get(i+1));
            FiveRegisterInstruction call=(FiveRegisterInstruction)a.get(i+1);
            compatible(f.getDefiningClass().equals("Lkotlin/jvm/internal/Intrinsics;")
                    && signature(f,"checkNotNullParameter","V",OBJ,STR)
                    && call.getRegisterCount()==2&&call.getRegisterC()==(i==0?2:3)&&call.getRegisterD()==0,"Kotlin parameter guard");
        }
        MethodReference superInit=(MethodReference)ref(a.get(4)); FiveRegisterInstruction sup=(FiveRegisterInstruction)a.get(4);
        compatible(superInit.getDefiningClass().equals(OBJ)&&signature(superInit,"<init>","V")
                &&sup.getRegisterC()==self&&sup.getRegisterCount()==1,"context super constructor");
        FieldReference manager=(FieldReference)ref(a.get(5));TwoRegisterInstruction write=(TwoRegisterInstruction)a.get(5);
        compatible(manager.getDefiningClass().equals(m.getDefiningClass())
                && manager.getType().contentEquals(m.getParameterTypes().get(0))
                && write.getRegisterA()==2&&write.getRegisterB()==1,"file manager owner");
        MethodReference closure=(MethodReference)ref(a.get(9));
        MethodReference lazy=(MethodReference)ref(a.get(10));
        FieldReference last=(FieldReference)ref(a.get(12));
        compatible(closure.getDefiningClass().equals(type(a.get(7)))&&signature(closure,"<init>","V",OBJ,"I")
                &&lazy.getReturnType().equals("Lkotlin/Lazy;")&&lazy.getParameterTypes().size()==1
                &&"Lkotlin/jvm/functions/Function0;".contentEquals(lazy.getParameterTypes().get(0))
                &&last.getType().equals("Lkotlin/Lazy;")&&last.getDefiningClass().equals(m.getDefiningClass()),"lazy initializer");
        for(int i=0;i<a.size();i++){
            Instruction x=a.get(i);Reference r=ref(x);
            if(x.getOpcode()!=Opcode.IPUT_OBJECT||!(r instanceof FieldReference))continue;
            FieldReference f=(FieldReference)r;
            if(!f.getDefiningClass().equals(m.getDefiningClass())||!f.getType().equals(CTX))continue;
            TwoRegisterInstruction regs=(TwoRegisterInstruction)x;
            compatible(at<0 && regs.getRegisterB()==self && regs.getRegisterA()==self+1+offset,"context assignment");
            at=i+1;ctx=regs.getRegisterA();
        }
        compatible(at>0&&offset>=0&&ctx<=15,"context seam absent");
        MutableMethodImplementation mut=new MutableMethodImplementation(m.getImplementation());
        mut.addInstruction(at,invoke(Opcode.INVOKE_STATIC,callee("attach","V",CTX),ctx));
        return with(m,mut);
    }
    private static ClassDef patchedClass(ClassDef c,boolean voice)throws Exception{
        Method original=anchor(c,voice);Method changed=voice?speech(original):attach(original);
        List<Method> all=new ArrayList<>();
        for(Method m:c.getMethods())all.add(m.equals(original)?changed:m);
        return new ImmutableClassDef(c.getType(),c.getAccessFlags(),c.getSuperclass(),c.getInterfaces(),c.getSourceFile(),c.getAnnotations(),c.getFields(),all);
    }

    private static final String CHAT=PKG+"chat/", UTILS="Lcom/chess/internal/utils/";
    private static final String[] CANONICAL={UTILS+"h;",CHAT+"a$a;",CHAT+"a$a$b;",CHAT+"a$a$a;"};
    private static final String[] ROLE_PROOFS={"e2b83771227cce94e64e44b0c797a33a59ab3ef31b5c2ac95e6a9994a99204f3","4369217c142ea831ff34db142f7a593ee9d441ea76b32b96c8b0ad66ef8ad938","afd314f30adcd094e90a2d8eb8d5671cc74bf915b33c86e832e18baf020f147e","f5f3ab656c27dcef039babccac4d66749d655f1637e05c5a2d49983645900156"};

    private static final class Roles {
        final String[] actual=new String[4];
        final int[] seen=new int[4];
        final Map<String,String> aliases=new HashMap<>();
        DexRewriter names;
        void bind(int i,String t)throws IOException {
            must(actual[i]==null||actual[i].equals(t),"inconsistent speech type role");
            actual[i]=t; seen[i]++;
        }
        Roles(Method speech)throws IOException {
            for(Instruction x:speech.getImplementation().getInstructions()){
                Reference r=ref(x);
                if(!(r instanceof MethodReference))continue;
                MethodReference call=(MethodReference)r;
                String t=call.getDefiningClass();
                if(x.getOpcode()==Opcode.INVOKE_DIRECT && signature(call,"<init>","V",OBJ)
                        &&t.matches(UTILS+"[a-z][a-z0-9]{0,5};")) bind(0,t);
                if(x.getOpcode()==Opcode.INVOKE_VIRTUAL && t.equals(CHAT+"SpeechAssetsRepositoryImpl;")
                        && call.getParameterTypes().size()==2
                        && call.getParameterTypes().get(0).toString().matches(CHAT+"[a-z][a-z0-9]{0,5}[$][a-z][a-z0-9]{0,5};"))
                    bind(1,call.getParameterTypes().get(0).toString());
                if(x.getOpcode()==Opcode.INVOKE_DIRECT && t.startsWith(CHAT)){
                    if(signature(call,"<init>","V",STR,STR))bind(2,t);
                    if(signature(call,"<init>","V",STR))bind(3,t);
                }
            }
            compatible(Arrays.equals(seen,new int[]{2,2,1,1}),"incomplete speech type roles");
            String prefix=actual[1].substring(0,actual[1].length()-1)+"$";
            for(int i=2;i<4;i++)compatible(actual[i].startsWith(prefix)
                    && actual[i].substring(prefix.length()).matches("[a-z][a-z0-9]{0,5};"),"speech key family");
            for(int i=0;i<4;i++)must(aliases.put(actual[i],CANONICAL[i])==null,"overlapping speech type roles");
            names=new DexRewriter(new RewriterModule(){
                @Override public Rewriter<String> getTypeRewriter(Rewriters rewriters){
                    return t->{
                        String a=aliases.get(t);
                        if(a!=null)return a;
                        if(Arrays.asList(CANONICAL).contains(t))
                            throw new IllegalArgumentException("inconsistent old/new speech role reference");
                        return t;
                    };
                }
            });
        }
        String digest(Method m)throws Exception {return fingerprint(names.getMethodRewriter().rewrite(m));}
        void verify(ClassDef c,int i)throws Exception {
            String[] params= i==0?new String[]{OBJ}:i==1?new String[]{}:i==2?new String[]{STR,STR}:new String[]{STR};
            compatible((i<2?OBJ:actual[1]).equals(c.getSuperclass()),"speech role hierarchy");
            int flags=c.getAccessFlags();
            compatible((flags&1)!=0&&(i==1?(flags&0x400)!=0:(flags&0x10)!=0),"speech role type flags");
            Method chosen=null;
            for(Method m:c.getDirectMethods())if(signature(m,"<init>","V",params)){
                must(chosen==null&&m.getImplementation()!=null,"nonunique speech role constructor");chosen=m;
            }
            compatible(chosen!=null,"missing speech role constructor");
            String got=digest(chosen);
            compatible(ROLE_PROOFS[i].equals(got),"changed speech role constructor");
        }
    }

    private static class Location{Roles roles;String speechSlot,ctxSlot,ctx,first,second;int count; final List<String> slots=new ArrayList<>();}
    private static Location locate(ZipFile z)throws Exception{
        Location p=new Location();Set<String> names=new HashSet<>();Map<String,String> owners=new HashMap<>(), roleSlots=new HashMap<>();
        long size=0;
        for(Enumeration<? extends ZipEntry> it=z.entries();it.hasMoreElements();){
            ZipEntry e=it.nextElement();String n=e.getName();must(names.add(n),"duplicate ZIP entry");
            if(n.startsWith("assets/bot-ru-overlay/")||n.startsWith("assets/patcher-selection/"))throw bad("not a clean game");
            if(!n.endsWith(".dex")||n.indexOf('/')>=0)continue;
            must(SLOT.matcher(n).matches()&&(size+=e.getSize())<=240*1024*1024L,"unsupported dex layout");p.count++;
        }
        must(p.count>0&&p.count<=24,"DEX count");
        for(int i=1;i<=p.count;i++){
            String slot=i==1?"classes.dex":"classes"+i+".dex";p.slots.add(slot);
            DexBackedDexFile d=dex(read(z,z.getEntry(slot)));
            for(ClassDef c:d.getClasses()){
                String t=c.getType();must(!OVER.equals(t),"overlay already present");
                if(t.startsWith(PKG)&&t.indexOf('/',PKG.length())<0)
                    must(owners.put(t,slot)==null,"duplicate cache owner");
                if(t.startsWith(UTILS)||t.startsWith(CHAT))
                    must(roleSlots.put(t,slot)==null,"duplicate speech role class");
                if(t.equals(STORE)){must(p.ctx==null,"duplicate store");p.ctx=cacheOwner(c);}
                if(t.equals(SPEECH)){must(p.speechSlot==null,"duplicate speech");p.speechSlot=slot;Method m=anchor(c,true);p.roles=new Roles(m);p.first=p.roles.digest(m);}
            }
        }
        p.ctxSlot=owners.get(p.ctx);compatible(p.speechSlot!=null&&p.ctxSlot!=null,"missing speech/store");
        Map<String,List<Integer>> checks=new LinkedHashMap<>();
        for(int i=0;i<4;i++){
            String slot=roleSlots.get(p.roles.actual[i]);compatible(slot!=null,"missing speech role");
            List<Integer> ids=checks.get(slot);
            if(ids==null){ids=new ArrayList<>();checks.put(slot,ids);}ids.add(i);
        }
        for(Map.Entry<String,List<Integer>> e:checks.entrySet()){
            DexBackedDexFile part=dex(read(z,z.getEntry(e.getKey())));
            int verified=0;
            for(ClassDef c:part.getClasses())for(int i:e.getValue())if(p.roles.actual[i].equals(c.getType())){
                p.roles.verify(c,i);verified++;
            }
            must(verified==e.getValue().size(),"incomplete speech class inventory");
        }
        DexBackedDexFile d=dex(read(z,z.getEntry(p.ctxSlot)));
        for(ClassDef c:d.getClasses())if(c.getType().equals(p.ctx))p.second=fingerprint(anchor(c,false));
        compatible(p.second!=null,"context method absent");
        return p;
    }
    static String inspect(File apk)throws Exception {
        try(ZipFile z=new ZipFile(apk)){Location p=locate(z);return p.first+":"+p.second;}
    }
    static Map<String,byte[]> transform(File officialBase,File cacheDir,byte[] helper)throws Exception {
        must(cacheDir.isDirectory(),"missing private work directory");
        String helperDigest = helper == null ? null : hex(helper);
        must(HELPER.equals(helperDigest) || ASSEMBLED_HELPER.equals(helperDigest),"unrecognized overlay");
        DexBackedDexFile hd=dex(helper);must(hd.getClasses().size()==1&&hd.getClasses().iterator().next().getType().equals(OVER),"overlay descriptor");
        Map<String,byte[]> changes=new LinkedHashMap<>();
        try(ZipFile z=new ZipFile(officialBase)){
            Location p=locate(z);
            compatible(SPEECH_METHOD.equals(p.first),"unknown speech method");
            Set<String> selectedSlots=new LinkedHashSet<>(Arrays.asList(p.speechSlot,p.ctxSlot));
            Set<ClassDef> tail=new LinkedHashSet<>();
            tail.add(hd.getClasses().iterator().next());
            for(String slot:selectedSlots){
                DexBackedDexFile orig=dex(read(z,z.getEntry(slot)));
                Set<ClassDef> all=new LinkedHashSet<>();
                for(ClassDef c:orig.getClasses()){
                    String t=c.getType();
                    if(t.equals(SPEECH) || t.equals(p.ctx)) {
                        must(tail.add(patchedClass(c,t.equals(SPEECH))),"duplicate migrated class");
                    } else all.add(c);
                }
                File out=File.createTempFile("speech-only-",".dex",cacheDir);
                try {
                    DexPool.writeTo(out.getAbsolutePath(),new DexFile(){ public Set<? extends ClassDef> getClasses(){return all;} public Opcodes getOpcodes(){return orig.getOpcodes();}});
                    must(out.length()>0&&out.length()<=32*1024*1024L,"rebuilt dex size");
                    byte[] data=new byte[(int)out.length()];try(DataInputStream in=new DataInputStream(new FileInputStream(out))){in.readFully(data);}
                    must(dex(data).getClasses().size()==all.size(),"class inventory changed");
                    changes.put(slot,data);
                } finally{out.delete();}
            }
            must(tail.size()==3,"expected two moved classes and one overlay");
            MemoryDataStore tiny=new MemoryDataStore();
            try {
                DexPool.writeTo(tiny,new ImmutableDexFile(API,tail));
                byte[] bundle=tiny.getData();
                Set<String> definitions=new HashSet<>();
                for(ClassDef c:dex(bundle).getClasses()) definitions.add(c.getType());
                must(definitions.equals(new HashSet<>(Arrays.asList(SPEECH,p.ctx,OVER))),"output classes");
                changes.put("classes"+(p.count+1)+".dex",bundle);
            } finally{tiny.close();}
        }
        return changes;
    }
}
