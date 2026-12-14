import android.content.Context;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import local.botpatch.Selection;
import local.retired.Registry;

/** Exercise the actual javac output before D8. No Android or game classes are run. */
public final class RegistryLoadTest {
    private static String hash(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    public static void main(String[] args) throws Exception {
        Context context = new Context();
        var files = context.getAssets().files;
        String id = "40eeee31-484f-42c5-af3c-e0f7827b4835";
        String username = "local-custom-sample-01";
        String root = "retired-bots/v1/sample/";
        StringBuilder row = new StringBuilder("Sample\t" + username + "\t" + id + "\tsample");
        for (String name : new String[]{"en.pb", "ru.pb", "en.bzp", "ru.bzp"}) {
            byte[] data = ("test-" + name).getBytes(StandardCharsets.US_ASCII);
            files.put(root + name, data);
            row.append('\t').append(hash(data));
        }
        String header = args[0].equals("invalid") ? "unknown" : "BOTSLOT1\t280171";
        files.put("patcher-selection/v1/custom-slots.tsv",
                  (header + "\nbad row\n" + row + "\n").getBytes(StandardCharsets.UTF_8));
        if (Registry.knownUuid(id)) throw new AssertionError("Unexpected pre-existing UUID");
        Registry.attach(context);
        if (!Registry.knownUuid("e866756b-4c4a-5a0b-b393-e405ee542c13"))
            throw new AssertionError("Lost original retired roster");
        if (args[0].equals("invalid")) {
            if (Registry.knownUuid(id)) throw new AssertionError("Accepted invalid header");
            System.out.println("PASS: unknown header ignored");
            return;
        }
        if (!Registry.knownUuid(id) || !Registry.pair(username, id) || Registry.pair("other", id))
            throw new AssertionError("Incorrect custom identity lookup");
        if (!"test-en.bzp".equals(Registry.encoded(username, id))) throw new AssertionError("English");
        Selection.enabled = true;
        if (!"test-ru.bzp".equals(Registry.encoded(username, id))) throw new AssertionError("Russian");
        files.get(root + "ru.bzp")[0] ^= 1;
        if (Registry.encoded(username, id) != null) throw new AssertionError("Invalid asset hash accepted");
        System.out.println("PASS: custom row, retired roster, locale selection, corrupt asset rejection");
    }
}
