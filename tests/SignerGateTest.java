package local.botpatcher;
import java.io.*;
public final class SignerGateTest {
 public static void main(String[] args) throws Exception {
   File stock = new File(args[0]);
   String[] names={"com.chess.apk","config.arm64_v8a.apk","config.xxhdpi.apk"};
   File[] real=new File[]{new File(stock,names[0]),new File(stock,names[1]),new File(stock,names[2])};
   OnDeviceBuilder.verifyVendor(real);
   File[] fixture=new File[]{new File(args[1],"match0.apk"),new File(args[1],"match1.apk"),new File(args[1],"match2.apk")};
   for(File f:fixture) if(!f.isFile()) throw new AssertionError("missing unsigned fixture");
   if(!new File(args[2]).isFile()) throw new AssertionError("missing signed fixture");
   try { OnDeviceBuilder.verifyVendor(fixture); throw new AssertionError("unsigned accepted"); }
   catch (IOException expected) {}
   try { OnDeviceBuilder.verifyVendor(new File[]{new File(args[2]),real[1],real[2]}); throw new AssertionError("test signer accepted"); }
   catch (IOException expected) {}
   System.out.println("Official release verified on all three APKs; unsigned and locally re-signed future fixture refused.");
 }
}
