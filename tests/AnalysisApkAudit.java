import java.io.*;
import java.util.*;
import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcode;
import com.android.tools.smali.dexlib2.iface.*;
import com.android.tools.smali.dexlib2.iface.instruction.*;
import com.android.tools.smali.dexlib2.iface.reference.*;
public class AnalysisApkAudit {
  static final String STORE="Llocal/bothistory/HistoryRows;", CFG="Lcom/chess/entities/StandaloneAnalysisGameConfiguration;";
  static void must(boolean v,String why) {if(!v)throw new AssertionError(why);}
  static List<Instruction> code(Method m) {
    var a=new ArrayList<Instruction>();
    if(m.getImplementation()!=null) for(Instruction x:m.getImplementation().getInstructions())a.add(x);
    return a;
  }
  static MethodReference call(Instruction i) {
    return i instanceof ReferenceInstruction x&&x.getReference() instanceof MethodReference m ? m:null;
  }
  static boolean callIs(Instruction i,String owner,String name) {
    MethodReference r=call(i);
    return r!=null&&r.getDefiningClass().equals(owner)&&r.getName().equals(name);
  }
  static int occurrence(List<Instruction> code,String owner,String name) {
    for(int i=0;i<code.size();i++)if(callIs(code.get(i),owner,name))return i;
    return -1;
  }
  static void checkMarker(List<Instruction> code) {
    must(occurrence(code,CFG,"getUseOnlyLocalAnalysis")>=0,"missing local flag in gate");
    Set<String> calls=new HashSet<>();
    for(Instruction i:code) if(call(i)!=null)calls.add(call(i).getName());
    must(calls.containsAll(Set.of("getGameIdAndType","getType","getCompatId","getId","equals")),
        "missing synthetic ID verification");
    boolean sentinel=code.stream().anyMatch(x->x instanceof ReferenceInstruction r
     &&r.getReference() instanceof StringReference s
     &&s.getString().equals("6ff59449-7503-4f4b-8bcc-1cfd9139738f"));
    must(sentinel,"missing reserved anonymous marker");
  }
  static void checkLaunch(List<Instruction> code) {
    int check=occurrence(code,STORE,"isLocal"), read=occurrence(code,STORE,"read");
    int verify=occurrence(code,STORE,"isLocalAnalysis"), action=occurrence(code,"Landroid/app/Activity;","startActivity");
    must(check>=0&&read>check&&verify>read&&action>verify,"launch missing read-and-verify steps");
    boolean explicit=false;
    for(int i=0;i<verify;i++) {
      if(!callIs(code.get(i),CFG,"<init>"))continue;
      var c=call(code.get(i));
      if(c.getParameterTypes().size()!=5)continue;
      must(code.get(i) instanceof RegisterRangeInstruction,"unexpected constructor register format");
      int reg=((RegisterRangeInstruction)code.get(i)).getStartRegister()+3;
      for(int p=i-1;p>=Math.max(0,i-8);p--){
        if(code.get(p).getOpcode()==Opcode.CONST_4 && code.get(p) instanceof OneRegisterInstruction r
           && r.getRegisterA()==reg) {
          must(((NarrowLiteralInstruction)code.get(p)).getNarrowLiteral()==1,"local-only flag not true");
          explicit=true;
          break;
        }
      }
    }
    must(explicit,"full native constructor with true local-only flag absent");
  }
  static void checkTypedOpening(List<Instruction> bytes) {
    final String type="Lcom/chess/features/analysis/standalone/q$c;";
    int at=occurrence(bytes,STORE,"isLocalAnalysis");
    must(at>=0,"opening fetch is not guarded");
    boolean safe=false;
    for(int i=at+1;i<Math.min(at+8,bytes.size()-1);i++){
      if(bytes.get(i).getOpcode()!=Opcode.SGET_OBJECT ||
         !(bytes.get(i) instanceof ReferenceInstruction x) ||
         !(x.getReference() instanceof FieldReference f))continue;
      must(f.getDefiningClass().equals(type)&&f.getType().equals(type),
           "local opening result has the wrong type: "+f);
      must(bytes.get(i+1).getOpcode()==Opcode.RETURN_OBJECT, "local opening still falls through");
      safe=true;break;
    }
    must(safe,"typed no-opening return absent");
  }
  public static void main(String[] args) throws Exception {
    var apk=DexFileFactory.loadDexContainer(new File(args[0]),null);
    int helper=0,marker=0,opening=0;Set<String> entryGuards=new TreeSet<>();
    for(String slot:apk.getDexEntryNames())for(ClassDef c:apk.getEntry(slot).getDexFile().getClasses()){
      String owner=c.getType();
      if(!(owner.equals(STORE)||owner.startsWith("Lcom/chess/features/analysis/standalone/")||
          owner.startsWith("Lcom/chess/features/versusbots/archive/")))continue;
      for(Method m:c.getMethods()) {
        List<Instruction> bytes=code(m);
        if(owner.equals(STORE)&&m.getName().equals("analyze")) {checkLaunch(bytes);helper++;}
        if(owner.equals(STORE)&&m.getName().equals("isLocalAnalysis")) {checkMarker(bytes);marker++;}
        if(owner.endsWith("StandaloneAnalysisViewModel$openingFlow$1$1;")&&m.getName().equals("invokeSuspend")) {checkTypedOpening(bytes);opening++;}
        for(Instruction i:bytes)
          if(!owner.equals(STORE) && (callIs(i,STORE,"isLocalAnalysis")||callIs(i,STORE,"analyze")))
            entryGuards.add(owner+"->"+m.getName());
      }
    }
    must(helper==1&&marker==1&&opening==1,"analysis helper inventory");
    must(entryGuards.size()>=4,"native entry and guards missing "+entryGuards);
    for(String s:entryGuards)System.out.println(s);
    System.out.println("Native local-only launcher and "+entryGuards.size()+" guarded methods verified.");
  }
}
