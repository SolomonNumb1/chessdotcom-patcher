import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.*;
import com.android.tools.smali.dexlib2.iface.instruction.*;
import com.android.tools.smali.dexlib2.iface.debug.*;
import com.android.tools.smali.dexlib2.iface.reference.*;
import java.util.*;
import java.nio.file.*;
import java.io.*;
import java.util.zip.*;

class Inventory {
 static String describe(Instruction i){
  var out=new StringJoiner(" ");
  out.add(i.getOpcode().format.name()).add(i.getOpcode().name());
  if(i instanceof FiveRegisterInstruction a)out.add(a.getRegisterCount()+" "+a.getRegisterC()+" "+a.getRegisterD()+" "+a.getRegisterE()+" "+a.getRegisterF()+" "+a.getRegisterG());
  if(i instanceof RegisterRangeInstruction a)out.add(a.getStartRegister()+" "+a.getRegisterCount());
  if(i instanceof OneRegisterInstruction a)out.add(""+a.getRegisterA());
  if(i instanceof TwoRegisterInstruction a)out.add(""+a.getRegisterB());
  if(i instanceof ThreeRegisterInstruction a)out.add(""+a.getRegisterC());
  if(i instanceof WideLiteralInstruction a)out.add(""+a.getWideLiteral());
  if(i instanceof OffsetInstruction a)out.add(""+a.getCodeOffset());
  if(i instanceof ReferenceInstruction a) {
   var ref=a.getReference();
   if(ref instanceof MethodReference m)out.add("M:"+m.getDefiningClass()+" "+m.getName()+" "+m.getReturnType()+" "+String.join(" ",m.getParameterTypes()));
   else if(ref instanceof FieldReference f)out.add("F:"+f.getDefiningClass()+" "+f.getName()+" "+f.getType());
   else if(ref instanceof TypeReference t)out.add("T:"+t.getType());
   else out.add("S:"+ref.toString().replace("\n","\\n").replace("\r","\\r"));
  }
  if(i instanceof SwitchPayload a)for(var e:a.getSwitchElements())out.add(e.getKey()+":"+e.getOffset());
  return out.toString();
 }
 static List<String> lines(Method m){
  var x=new ArrayList<String>();var a=m.getImplementation();
  if(a==null)return x;
  x.add("R "+a.getRegisterCount());
  for(var i:a.getInstructions())x.add("I "+describe(i));
  for(var d:a.getDebugItems())x.add("D "+d.getCodeAddress()+" "+d.getDebugItemType()+" "+(d instanceof LineNumber l?l.getLineNumber():"-"));
  for(var t:a.getTryBlocks()){
    String s="T "+t.getStartCodeAddress()+" "+t.getCodeUnitCount();
    for(var h:t.getExceptionHandlers())s+=" "+h.getHandlerCodeAddress();
    x.add(s);
  }return x;
 }
 public static void main(String[] args)throws Exception {
  var selected=new TreeMap<String,ClassDef>();
  for(var c:new DexBackedDexFile(null,Files.readAllBytes(Path.of(args[1]))).getClasses())if(c.getType().startsWith("Lcom/chess/"))selected.put(c.getType(),c);
  if(selected.size()!=27)throw new IOException();
  try(var z=new ZipFile(args[0]);var out=new PrintWriter(args[2],"UTF-8")){
   for(String n:List.of("classes3.dex","classes4.dex")){
    var dex=new DexBackedDexFile(null,z.getInputStream(z.getEntry(n)).readAllBytes());
    for(var c:dex.getClasses()){
     var b=selected.remove(c.getType());if(b==null)continue;
     var methods=new TreeMap<String,Method>();
     for(var m:b.getMethods())methods.put(m.toString(),m);
     for(var m:c.getMethods()){
      var a=lines(m);var y=lines(methods.remove(m.toString()));if(a.equals(y))continue;
      out.println("@ "+m);a.forEach(out::println);out.println("=");y.forEach(out::println);
     }
     if(!methods.isEmpty())throw new IOException();
    }
   }
  }
  if(!selected.isEmpty())throw new IOException();
 }
}
