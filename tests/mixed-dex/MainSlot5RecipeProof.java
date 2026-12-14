package local.botpatcher;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;

public final class MainSlot5RecipeProof {
    static void reject(File base, byte[] helper) throws Exception {
        try {
            MainSlot5Recipe.rebuild(base, helper);
            throw new AssertionError("Invalid helper accepted");
        } catch (IOException expected) {
            if (!expected.getMessage().contains("Gotham") && !expected.getMessage().contains("gotham-"))
                throw expected;
        }
    }

    public static void main(String[] args) throws Exception {
        File base = new File(args[0]);
        byte[] helper = Files.readAllBytes(Path.of(args[1]));
        reject(base, null);
        reject(base, new byte[128]);
        helper[0] ^= 1;
        reject(base, helper);
        helper[0] ^= 1;
        byte[] result = MainSlot5Recipe.rebuild(base, helper);
        String digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(result));
        if (result.length != 12_259_336 ||
                !digest.equals("00f971a3571f30e35fa725fed20829f1c1c60b8e57113ca6382a774644e3b62b"))
            throw new AssertionError(digest);
        System.out.println("PASS: missing, truncated, corrupt rejected; " + result.length + " bytes; " + digest);
    }
}
