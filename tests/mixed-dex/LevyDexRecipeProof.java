package local.botpatcher;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;

public final class LevyDexRecipeProof {
    static void reject(File base, byte[] helper) throws Exception {
        try {
            LevyDexRecipe.rebuild(base, helper);
            throw new AssertionError("Invalid helper accepted");
        } catch (IOException expected) {
            if (!expected.getMessage().contains("Levy") && !expected.getMessage().contains("levy-"))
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
        byte[] result = LevyDexRecipe.rebuild(base, helper);
        String digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(result));
        if (result.length != 12_391_896 ||
                !digest.equals("fc6e1fa2becb541a4e05f92df4c4bd2dd22cd22ea375035b18bc34481f26e6cd"))
            throw new AssertionError(digest);
        System.out.println("PASS: missing, truncated, corrupt rejected; " + result.length + " bytes; " + digest);
    }
}
