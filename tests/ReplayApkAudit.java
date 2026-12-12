import java.io.*;
import java.util.*;
import java.util.zip.*;
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.*;
import com.android.tools.smali.dexlib2.iface.instruction.*;
import com.android.tools.smali.dexlib2.iface.reference.*;

public class ReplayApkAudit {
  static boolean dexName(String s) { return s.matches("classes(?:[2-9]|[1-9][0-9])?[.]dex"); }
  static String refOwner(Reference r) {
    if (r instanceof MethodReference m) return m.getDefiningClass();
    if (r instanceof FieldReference f) return f.getDefiningClass();
    if (r instanceof TypeReference t) return t.getType();
    return "";
  }
  static boolean networkOwner(String owner) {
    return owner.startsWith("Ljava/net/") || owner.startsWith("Lokhttp3/") ||
      owner.startsWith("Lretrofit2/") || owner.startsWith("Landroid/webkit/") ||
      owner.startsWith("Lcom/chess/internal/network/");
  }
  static void must(boolean v, String why) { if (!v) throw new AssertionError(why); }
  static Set<String> names(ZipFile apk, boolean post) throws Exception {
    Set<String> report = new HashSet<>();
    List<String> slots = new ArrayList<>();
    Set<String> helperCalls = new TreeSet<>();
    for (ZipEntry z : Collections.list(apk.entries())) {
      if (!dexName(z.getName())) continue;
      slots.add(z.getName());
      byte[] raw;
      try (var in=apk.getInputStream(z)) { raw=in.readAllBytes(); }
      var dex = new DexBackedDexFile(null,raw);
      for (ClassDef c : dex.getClasses()) {
        String name=c.getType();
        must(report.add(name), "Duplicate definition: "+name);
        if (!post || !name.startsWith("Llocal/bothistory/")) continue;
        for (Method m : c.getMethods()) {
          if (m.getImplementation()==null) continue;
          for (Instruction i : m.getImplementation().getInstructions()) {
            if (!(i instanceof ReferenceInstruction ref)) continue;
            Reference r=ref.getReference();
            must(!networkOwner(refOwner(r)), "Networking reference in the private history helper: " + r);
            if (r instanceof MethodReference call)
              helperCalls.add(call.getDefiningClass()+"->"+call.getName());
          }
        }
      }
    }
    if (post) {
      must(helperCalls.contains("Landroid/content/Context;->getNoBackupFilesDir"), "No app-private history location");
      must(helperCalls.stream().anyMatch(x->x.contains("->openOutputStream")), "PGN export path missing");
      System.out.println("Private-history helpers use app-private storage and retain PGN export; no direct network API.");
      System.out.println(slots.size()+" DEX slots contain unique class definitions.");
    }
    return report;
  }
  public static void main(String[] args) throws Exception {
    Set<String> old, now;
    try (ZipFile a=new ZipFile(args[0])) { old=names(a,false); }
    try (ZipFile b=new ZipFile(args[1])) { now=names(b,true); }
    must(now.containsAll(old),"Original stock classes were removed");
    now.removeAll(old);
    must(!now.isEmpty() && now.stream().allMatch(n->n.startsWith("Llocal/")), "Unknown new classes: "+now);
    System.out.println("All "+old.size()+" stock classes remain present and "+now.size()+" new classes belong to the patch.");
  }
}
