package local.botpatcher;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.security.*;
import java.nio.file.*;
import com.android.tools.smali.dexlib2.*;
import com.android.tools.smali.dexlib2.iface.*;
import com.android.tools.smali.dexlib2.immutable.*;
import com.android.tools.smali.dexlib2.dexbacked.*;
import com.android.tools.smali.dexlib2.writer.pool.*;
import com.android.tools.smali.dexlib2.writer.io.*;

public class AdaptiveSpeechProof {
    static final Opcodes api=Opcodes.forApi(28);
    static final String hook="Llocal/botru/Overlay;";
    static final String speech="Lcom/chess/features/versusbots/game/BotHandler$prepareSpeechAssets$assetsSingle$1;";
    static String normalized(File where,DexFile dex,Set<String> skip)throws Exception {
        File output=File.createTempFile("proof-",".dex",where);
        try{
            Set<ClassDef> kept=new LinkedHashSet<>();int removed=0;
            for(ClassDef c:dex.getClasses())if(!skip.contains(c.getType()))kept.add(c);else removed++;
            if(removed!=skip.size())throw new AssertionError(skip);
            DexPool.writeTo(output.getAbsolutePath(),new DexFile(){ public Opcodes getOpcodes(){return dex.getOpcodes();} public Set<? extends ClassDef> getClasses(){return kept;}});
            return SpeechTransform.hex(Files.readAllBytes(output.toPath()));
        }finally{output.delete();}
    }
    static String classShape(ClassDef c,String skip)throws Exception{
        List<Method> keep=new ArrayList<>();int removed=0;
        for(Method m:c.getMethods()) {
            if(m.getName().equals(skip)&&m.getImplementation()!=null){removed++;continue;}
            keep.add(m);
        }
        if(skip!=null&&removed!=1)throw new AssertionError();
        ClassDef stripped=new ImmutableClassDef(c.getType(),c.getAccessFlags(),c.getSuperclass(),c.getInterfaces(),c.getSourceFile(),c.getAnnotations(),c.getFields(),keep);
        MemoryDataStore out=new MemoryDataStore();DexPool.writeTo(out,new ImmutableDexFile(api,Collections.singletonList(stripped)));
        return SpeechTransform.hex(out.getData());
    }
    static String methodCode(ClassDef c,String name)throws Exception {
        Method m=null;for(Method x:c.getMethods())if(name.equals(x.getName())){if(m!=null)throw new AssertionError("ambiguous");m=x;}
        if(m==null)throw new AssertionError("missing");
        MethodImplementation src=m.getImplementation();
        MethodImplementation pure=new ImmutableMethodImplementation(src.getRegisterCount(),src.getInstructions(),src.getTryBlocks(),Collections.emptyList());
        Method only=new ImmutableMethod(c.getType(),m.getName(),m.getParameters(),m.getReturnType(),m.getAccessFlags(),m.getAnnotations(),m.getHiddenApiRestrictions(),pure);
        MemoryDataStore out=new MemoryDataStore();ClassDef shell=new ImmutableClassDef(c.getType(),1,"Ljava/lang/Object;",Collections.emptyList(),null,Collections.emptyList(),Collections.emptyList(),Collections.singletonList(only));
        DexPool.writeTo(out,new ImmutableDexFile(api,Collections.singletonList(shell)));return SpeechTransform.hex(out.getData());
    }
    static ClassDef named(DexFile f,String type) {
        for(ClassDef c:f.getClasses())if(c.getType().equals(type))return c;
        throw new AssertionError("missing class "+type);
    }
    static DexFile read(ZipFile z,String n)throws Exception {
        try(InputStream s=z.getInputStream(z.getEntry(n))){return new DexBackedDexFile(null,s.readAllBytes());}
    }
    public static void main(String[] args)throws Exception{
        File stock=new File(args[0]),out=new File(args[1]),helper=new File(args[2]);
        File gold=args.length>3?new File(args[3]):null;
        try(ZipFile z=new ZipFile(stock);ZipFile oracle=gold==null?null:new ZipFile(gold)){
            int high=1;while(z.getEntry("classes"+(high+1)+".dex")!=null)high++;
            String tailName="classes"+(high+1)+".dex";
            DexFile tail=DexFileFactory.loadDexFile(new File(out,tailName),null);
            if(tail.getClasses().size()!=3)throw new AssertionError();
            if(!classShape(named(tail,hook),null).equals(classShape(named(DexFileFactory.loadDexFile(helper,null),hook),null)))throw new AssertionError("overlay modified");
            int count=0,moved=0;
            for(File f:Objects.requireNonNull(out.listFiles())){
                if(!f.getName().matches("classes([0-9]+)?[.]dex")||f.getName().equals(tailName))continue;
                DexFile old=read(z,f.getName());
                Set<String> absent=new HashSet<>();
                for(ClassDef c:old.getClasses())for(ClassDef post:tail.getClasses())if(c.getType().equals(post.getType())){
                    String method=c.getType().equals(speech)?"invokeSuspend":"<init>";
                    if(!classShape(c,method).equals(classShape(post,method)))throw new AssertionError("other methods/metadata changed "+c.getType());
                    if(methodCode(c,method).equals(methodCode(post,method)))throw new AssertionError("no inject");
                    if(oracle!=null){
                        ClassDef reference=named(read(oracle,f.getName()),c.getType());
                        if(!methodCode(reference,method).equals(methodCode(post,method)))throw new AssertionError("does not match independent smali implementation: "+c.getType());
                    }
                    absent.add(c.getType());moved++;
                }
                int left=old.getClasses().size()-absent.size();
                if(!normalized(out,old,absent).equals(normalized(out,DexFileFactory.loadDexFile(f,null),Collections.emptySet())))throw new AssertionError("unrelated class mutated");
                count+=left;
            }
            if(moved!=2)throw new AssertionError("unexpected moved classes");
            System.out.println("Verified "+count+" unrelated class definitions; 2 moved classes preserve every other method, field and metadata; helper remains identical. Independent instruction oracle: "+(oracle!=null));
        }
    }
}
