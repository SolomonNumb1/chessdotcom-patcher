package local.botpatcher;

import com.android.tools.smali.dexlib2.Opcode;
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
import java.util.*;
import java.util.zip.*;

/** The locally verified 280171 coach integration. Changes are staged atomically. */
final class CoachCardTransform {
    private static final String COACH = "Lcom/chess/coach/Coach;";
    private static final String REPO = "Lcom/chess/coach/CoachRepositoryImpl;";
    private static final String SELECT = "Lcom/chess/coach/CoachRepositoryImpl$selectCoach$1;";
    private static final String SERVICE = "Lcom/chess/coach/CoachServiceImpl;";
    private static final String CHOOSE = "Lcom/chess/features/settings/coach/";
    private static final String SPEECH = "Lcom/chess/features/versusbots/chat/SpeechAssetsRepositoryImpl;";
    private static final String REQUEST_PREFIX = "Lcom/chess/features/versusbots/chat/";
    private static boolean coachRequest(CharSequence p) {
        return p.toString().matches(REQUEST_PREFIX+"[a-z][a-z0-9]{0,5}[$]a;");
    }
    private static final String CONT = "Lkotlin/coroutines/jvm/internal/ContinuationImpl;";
    private static final String LOCAL = "Llocal/chesscoach/LocalCoach;";
    private static final String CTX = "Landroid/content/Context;";
    private static final String OBJ = "Ljava/lang/Object;", STR = "Ljava/lang/String;", LIST = "Ljava/util/List;";
    private static final FieldReference UNIT = new ImmutableFieldReference("Lkotlin/Unit;", "a", "Lkotlin/Unit;");

    private static void require(boolean ok, String m) throws IOException {
        if (!ok) throw new IOException("local coach incompatible: " + m);
    }
    private static void layout(boolean ok, String m) throws IOException {
        if (!ok) throw new FeatureOperations.UnsupportedLayout("local coach incompatible: " + m);
    }
    private static Reference ref(Instruction i) {
        return i instanceof ReferenceInstruction ? ((ReferenceInstruction)i).getReference() : null;
    }
    private static boolean sig(MethodReference m, String n, String ret, String... p) {
        if (!m.getName().equals(n) || !m.getReturnType().equals(ret) || m.getParameterTypes().size()!=p.length) return false;
        for(int i=0;i<p.length;i++) if(!p[i].contentEquals(m.getParameterTypes().get(i))) return false;
        return true;
    }
    private static boolean refs(Instruction i,String owner,String name,String ret,String... p) {
        Reference r=ref(i);
        return r instanceof MethodReference && owner.equals(((MethodReference)r).getDefiningClass())
                && sig((MethodReference)r,name,ret,p);
    }
    private static int firstParam(Method m) {
        int n=m.getImplementation().getRegisterCount();
        for(CharSequence t:m.getParameterTypes()) n-=("J".contentEquals(t)||"D".contentEquals(t))?2:1;
        return n;
    }
    private static BuilderInstruction invoke(String name,String ret,String p,int v) {
        MethodReference r=new ImmutableMethodReference(LOCAL,name,
                p == null ? Collections.emptyList() : Collections.singletonList(p),ret);
        return p==null ? new BuilderInstruction35c(Opcode.INVOKE_STATIC,0,0,0,0,0,0,r)
                : new BuilderInstruction3rc(Opcode.INVOKE_STATIC_RANGE,v,1,r);
    }
    private static void add(MutableMethodImplementation mut,int at,BuilderInstruction... code) {
        for(BuilderInstruction i:code) mut.addInstruction(at++,i);
    }
    private static boolean picker(String c) {
        return c.startsWith(CHOOSE+"SelectCoachViewModel$stateMachine$1$")
                || c.startsWith(CHOOSE+"ChooseYourCoachDialogV2ViewModel$stateMachine$1$");
    }
    private static boolean baseIdConsumer(String c) {
        return c.startsWith("Lcom/chess/features/versusbots/archive/")
                || c.equals("Lcom/chess/features/versusbots/n;")
                || c.startsWith("Lcom/chess/coach/interactions/CoachInteractionsSyncImpl")
                || c.equals("Lcom/chess/home/play/data/service/HomePlayServiceImpl;")
                || c.equals("Lcom/chess/coach/content/CoachNudgeContentAdapterImpl;")
                || c.startsWith("Lcom/chess/welcome/impl/SignupViewModel$onAccountCreation");
    }
    private static boolean wants(String c) {
        return c.equals(REPO)||c.equals(SELECT)||c.equals(SERVICE)||c.equals(SPEECH)
                ||picker(c)||baseIdConsumer(c);
    }
    private static final class Counts {
        int attach, cards, select, selectLocal, pushGate, sync, speech, outboundIds, requests;
        void check() throws IOException {
            layout(attach==1&&cards==4&&select==1&&selectLocal==1&&pushGate==1&&sync==1
                    &&speech==3&&outboundIds>=6&&requests==1,"unexpected hook coverage "
                    +attach+","+cards+","+select+","+selectLocal+","+pushGate+","+sync+","+speech+","+outboundIds+","+requests);
        }
    }

    private static void localGuard(MutableMethodImplementation mut,int at,String name,String arg,int input,int scratch) {
        Label original=mut.newLabelForIndex(at);
        add(mut,at,invoke(name,"Z",arg,input),new BuilderInstruction11x(Opcode.MOVE_RESULT,scratch),
                new BuilderInstruction21t(Opcode.IF_EQZ,scratch,original),
                new BuilderInstruction21c(Opcode.SGET_OBJECT,scratch,UNIT),
                new BuilderInstruction11x(Opcode.RETURN_OBJECT,scratch));
    }
    private static Method method(Method m,Counts counts) throws IOException {
        if(m.getImplementation()==null)return m;
        String c=m.getDefiningClass(),n=m.getName();
        int p=firstParam(m);
        ArrayList<Instruction> a=new ArrayList<>();
        for(Instruction x:m.getImplementation().getInstructions())a.add(x);
        MutableMethodImplementation b=null;
        if(c.equals(SERVICE)&&n.equals("<init>")&&m.getParameterTypes().size()==2
                &&CTX.contentEquals(m.getParameterTypes().get(0))) {
            layout(a.get(a.size()-1).getOpcode()==Opcode.RETURN_VOID,"coach context initialization");
            b=new MutableMethodImplementation(m.getImplementation());
            add(b,a.size()-1,invoke("attach","V",CTX,p)); counts.attach++;
        } else if(c.equals(REPO)&&n.equals("h")&&"V".equals(m.getReturnType())
                &&m.getParameterTypes().size()==2&&COACH.contentEquals(m.getParameterTypes().get(0))) {
            b=new MutableMethodImplementation(m.getImplementation());
            add(b,0,invoke("onSelect","V",COACH,p)); counts.select++;
        } else if(c.equals(SELECT)&&sig(m,"invokeSuspend",OBJ,OBJ)) {
            int at=-1;
            for(int i=0;i<a.size();i++) if(refs(a.get(i),SERVICE,"d",OBJ,STR,CONT)) {
                layout(at<0&&i>=4&&refs(a.get(i-3),COACH,"getId",STR)
                        &&a.get(i-3) instanceof FiveRegisterInstruction
                        &&((FiveRegisterInstruction)a.get(i-3)).getRegisterC()==1
                        &&a.get(i-2).getOpcode()==Opcode.MOVE_RESULT_OBJECT,"local selection guard");
                at=i-3;
            }
            layout(at>=0,"coach selection network seam");
            b=new MutableMethodImplementation(m.getImplementation());
            // v2 is dead between the completed local state write and its next new-instance.
            localGuard(b,at,"isLocal",COACH,1,2); counts.selectLocal++;
        } else if(c.equals(SERVICE)&&sig(m,"d",OBJ,STR,CONT)) {
            layout(p>=1,"server coach selection registers");
            b=new MutableMethodImplementation(m.getImplementation());
            localGuard(b,0,"isLocalId",STR,p,0); counts.pushGate++;
        } else if(c.equals(REPO)&&sig(m,"i",OBJ,REPO,CONT)) {
            layout(p>=1,"local coach override registers");
            b=new MutableMethodImplementation(m.getImplementation());
            localGuard(b,0,"active",null,0,0); counts.sync++;
        } else if(c.equals(SPEECH)&&(n.equals("b")||n.equals("c")||n.equals("d"))&&m.getParameterTypes().size()==2&&coachRequest(m.getParameterTypes().get(0))
                &&CONT.contentEquals(m.getParameterTypes().get(1))&&OBJ.equals(m.getReturnType())) {
            layout(p>=1,"local coach speech registers");
            b=new MutableMethodImplementation(m.getImplementation());
            Label original=b.newLabelForIndex(0);
            add(b,0,invoke("speech",STR,OBJ,p),new BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT,0),
                    new BuilderInstruction21t(Opcode.IF_EQZ,0,original),new BuilderInstruction11x(Opcode.RETURN_OBJECT,0));
            counts.speech++;
        } else if(picker(c)||baseIdConsumer(c)) {
            boolean pick=picker(c);
            for(int i=a.size()-2;i>=0;i--) {
                boolean call=pick ? refs(a.get(i),"Lcom/chess/coach/CoachState;","getCoachCategories",LIST)
                        : refs(a.get(i),COACH,"getId",STR);
                if(!call)continue;
                layout(a.get(i+1).getOpcode()==Opcode.MOVE_RESULT_OBJECT,"coach model result");
                int v=((OneRegisterInstruction)a.get(i+1)).getRegisterA();
                if(b==null)b=new MutableMethodImplementation(m.getImplementation());
                String t=pick?LIST:STR;
                add(b,i+2,invoke(pick?"cards":"serviceId",t,t,v),
                        new BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT,v));
                if(pick)counts.cards++;else counts.outboundIds++;
            }
        }
        return b==null?m:new ImmutableMethod(c,n,m.getParameters(),m.getReturnType(),m.getAccessFlags(),
                m.getAnnotations(),m.getHiddenApiRestrictions(),b);
    }
    private static void validateCoachRequest(ClassDef c,Counts counts) throws IOException {
        boolean id=false, locale=false;
        for(Method m:c.getMethods()) if(sig(m,"<init>","V",STR,STR)&&m.getImplementation()!=null) {
            for(Instruction i:m.getImplementation().getInstructions()) {
                Reference r=ref(i);
                if(r instanceof StringReference) {
                    String value=((StringReference)r).getString();
                    if("coachTextId".equals(value)) id=true;
                    if("coachLocale".equals(value)) locale=true;
                }
            }
        }
        boolean a=false,b=false;
        for(Field f:c.getFields()) if(STR.equals(f.getType())) {
            if("a".equals(f.getName())) a=true;
            if("b".equals(f.getName())) b=true;
        }
        for(Method m:c.getMethods()) {
            if(sig(m,"a",STR)) a=true;
            if(sig(m,"b",STR)) b=true;
        }
        layout(id&&locale&&a&&b,"coach request fields changed");
        counts.requests++;
    }
    private static ClassDef klass(ClassDef c,Counts counts) throws IOException {
        if(c.getType().matches(REQUEST_PREFIX+"[a-z][a-z0-9]{0,5}[$]a[$]b;")) validateCoachRequest(c,counts);
        if(!wants(c.getType()))return c;
        ArrayList<Method> all=new ArrayList<>();
        boolean modified=false;
        for(Method m:c.getMethods()) {
            Method x=method(m,counts);
            modified|=x!=m;all.add(x);
        }
        return !modified?c:new ImmutableClassDef(c.getType(),c.getAccessFlags(),c.getSuperclass(),
                c.getInterfaces(),c.getSourceFile(),c.getAnnotations(),c.getFields(),all);
    }
    static void apply(File stock,Map<String,byte[]> entries,byte[] helper) throws Exception {
        require(helper.length>112&&helper.length<192_000,"helper DEX");
        DexBackedDexFile helperDex=new DexBackedDexFile(null,helper);
        boolean entryPoint=false;
        for(ClassDef klass : helperDex.getClasses()) {
            String name=klass.getType();
            if(LOCAL.equals(name)) entryPoint=true;
            else require(name.matches("Llocal/chesscoach/(?:LocalCoach|StockCoachRu|CoachText|CoachAudio|CoachAudioHooks)(?:[$][A-Za-z0-9_$]+)?;"),"helper contents");
        }
        require(entryPoint&&helperDex.getClasses().size()<=18,"helper contents");
        Map<String,byte[]> staged=new LinkedHashMap<>();
        Counts counts=new Counts();
        try(ZipFile z=new ZipFile(stock)) {
            int max=0;
            for (Enumeration<? extends ZipEntry> it=z.entries();it.hasMoreElements();) {
                String name=it.nextElement().getName();
                if (name.matches("classes(?:[2-9]|[1-9][0-9])?[.]dex"))
                    max=Math.max(max,"classes.dex".equals(name)?1:Integer.parseInt(name.substring(7,name.length()-4)));
            }
            for(String n:entries.keySet()) {
                if(n.matches("classes(?:[2-9]|[1-9][0-9])?[.]dex"))
                    max=Math.max(max,"classes.dex".equals(n)?1:Integer.parseInt(n.substring(7,n.length()-4)));
            }
            layout(max>0&&max<=28,"DEX count");
            for(int i=1;i<=max;i++) {
                String slot=i==1?"classes.dex":"classes"+i+".dex";
                byte[] src=entries.get(slot);
                if(src==null) {
                    ZipEntry e=z.getEntry(slot);
                    require(e!=null&&e.getSize()>112&&e.getSize()<32_000_000,"stock "+slot);
                    src=new byte[(int)e.getSize()];
                    try(DataInputStream s=new DataInputStream(z.getInputStream(e))){s.readFully(src);}
                }
                DexBackedDexFile dex=new DexBackedDexFile(null,src);
                Map<String,ClassDef> changed=new HashMap<>();
                for(ClassDef c:dex.getClasses()) {
                    require(!c.getType().startsWith("Llocal/chesscoach/"),"coach helper already present");
                    ClassDef next=klass(c,counts);
                    if(next!=c)changed.put(c.getType(),next);
                }
                if (changed.isEmpty()) continue;
                DexPool pool=new DexPool(dex.getOpcodes());
                for(ClassDef c:dex.getClasses()) pool.internClass(changed.getOrDefault(c.getType(),c));
                MemoryDataStore out=new MemoryDataStore(); try{
                    pool.writeTo(out);
                    staged.put(slot,out.getData());
                } finally { out.close(); }
            }
            String slot="classes"+(max+1)+".dex";
            require(z.getEntry(slot)==null&&!entries.containsKey(slot),"auxiliary DEX slot");
            staged.put(slot,helper);
        }
        counts.check();
        entries.putAll(staged);
    }
}
