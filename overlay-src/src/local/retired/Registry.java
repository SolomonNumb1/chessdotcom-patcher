package local.retired;

import android.content.Context;
import android.content.res.AssetManager;
import chesscom.bots.v1.BotGroup;
import chesscom.bots.v1.BotPersonality;
import chesscom.bots.v1.ListBotGroupsResponse;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import local.botpatch.Selection;
import okio.ByteString;

/**
 * Overlay registry: the stock 25 retired bots plus rows loaded from
 * patcher-selection/v1/custom-slots.tsv at runtime.
 *
 * Row layout: {match name, username, uuid, folder, en.pb, ru.pb, en.bzp, ru.bzp}
 */
public final class Registry {
    private static final String GROUP = "c30b541a-4a80-4c43-a6fe-814a37ceb80b";
    private static final String ROOT = "retired-bots/v1/";
    private static final String SLOTS = "patcher-selection/v1/custom-slots.tsv";
    private static final String HEADER = "BOTSLOT1\t280171";
    private static final String[][] IDS = {new String[]{"Duo", "local-retired-duolingo-duo-01", "e866756b-4c4a-5a0b-b393-e405ee542c13", "duolingo-duo", "6e793ab045ef862fe9fcfb9f03328454e4da91a84d740dfa1050bd9388fc88c9", "169595b56ccd67348e21251f88c8d37419eace64e9de669171c613a1b0bb5fa6", "90e26dd046db0d3e7f472078cfa90ffd9accbc0dfbc700df02e4656ab72d88ab", "3120484a5190d0878e61eb4b5f646c9bb5bd7e284f0220e81431be66b2027679"}, new String[]{"duolingo-oscar", "local-retired-duolingo-oscar-01", "3ad64d25-b15a-5e6a-a15a-dfc1e438d6f8", "duolingo-oscar", "9d2b7eff6119a826e56bf9751896be648e05449cf7f131bbefbdba69575bb660", "7c26d2475b7094a0a780b3595b2d3aada9ae817464c62f6d15042a01ebd0a8a9", "5c5dc070a40eec073cb1552aafda114a0f2da8da5b7f9aa8cacad7466f33342d", "d844e4f3644dd3e274c76055a02d15e9a94197e2f6fa6542289f6980ab4fb930"}, new String[]{"duolingo-junior", "local-retired-duolingo-junior-01", "b1b1fab4-b206-58d8-9b8d-af7a76dacc2a", "duolingo-junior", "b2ff64194161683d95319fc232ab7039323d1f47b13f474a83e403839fa5c327", "974889abeab907eadd0280a10c6cfa694c268b5baaf6beea26a6478e2e2269f3", "f3ac9c590bd8ca456f3222c7579eafaeac99b01690dc097689e333f387df3cf5", "cabbdc4417d08793f9dfc08a3252fec3caf8726d70679cd1f0a9e1776415107b"}, new String[]{"duolingo-zari", "local-retired-duolingo-zari-01", "f05cd115-0fc5-50b9-8b66-dbf869d1e37b", "duolingo-zari", "cfc951ce149ac76d0559a640e6836be2c660b2df9dcabdc2b8e850141e99e2f9", "3de3c596aec10a1b2a6ad6a4d08ba3f54259016a8c7a98194e63df2942bda352", "d8028a20f46621183f3c0a8c30fbed249533f2021d11c08716ed47be5b2c9f42", "6e6d646b11f154b01bf4faa9a630add1434587fdcb984fa5bb530176edc26168"}, new String[]{"duolingo-lily", "local-retired-duolingo-lily-01", "ebd7acc5-0c39-5556-8a0b-ab42f50ed618", "duolingo-lily", "c284c5099fcbc6a893ba6eb5d4a6b07f181017ef3a4bfc8efa3228fd171a424b", "c63b059e184b8e6a98d9d16b6b88a4a17c84d348cda82f7a3e9f5e97ecb252cb", "2b7dc569d06394d6e23c1d6c959d466fdb13737e707e433fa46b1c059e633a2a", "91c9ce48dff3e51016231a9b93574fcc0e0cb22d8fe4d54dba57fbe2d140174f"}, new String[]{"Marko-BOT", "local-retired-grand-marko-01", "5836f923-1ac9-5e95-94bb-8eba1d0ffd71", "grand-marko", "75574bd0e583df3e66e47e9197b6a3c3b16bacd7d435833ed58451c08d6ea166", "176968d60dec6fafdfe91c5c29cfada7e747574563446be62c6398dc8bad45df", "8107cd5bf970870c9eee9c8ae958e5d52eeba6695546a1afefe5303a203072a9", "dd203111233de7f5f4ccd63cd583dce4bc5de1c07fe6ee97f0635ea8ad67a7ec"}, new String[]{"Jamie-BOT", "local-retired-grand-jamie-01", "528901ed-ca6a-5743-b2e3-4de28511200f", "grand-jamie", "367be5b42715814d1fd8b07794cfb565007a05307b98d27195a2c0b2afc6d4d8", "00bb95c7e94ed9ca13d01913cdbf494ae4f5d4285e07faea553a0d38c2154edf", "2ca895da622ad9683ff4da84640ab515d025609a56925744e3dcf9189eded4cb", "b45b518aedec46af0fe1ca70218eab088f7efc0721f32066300fb714ac629043"}, new String[]{"Luna-BOT", "local-retired-grand-luna-01", "0c111d73-c612-50dd-9df3-cee9dc1684a7", "grand-luna", "a99d15dd57fd564030f7f6b636ef7c01ca4c00eb126c0f51931aa4a3a673dfe3", "7779a3d6d52c3da41ce4dc5667f41977dae62351e78c5fe2aca0a3579b7dc6db", "e65d9fb9d3339f769b166eb5ba1b2858d1f8e42fb892baf1d3230aa0e9122d68", "4a48971da062affede05bfbd9fc7b9f5366554a9298fc40d656c493c6f708ab4"}, new String[]{"Troy-BOT", "local-retired-grand-troy-01", "069a9519-3e57-5dee-a1d5-069cafd5e52b", "grand-troy", "1b8f73c1321fe4665b886445754c476b27f6c8ba2e97a1667e5398e4adecdd0a", "08fb7affdb8e5b5df9779fc3cb35e23783e7550253c23dbb352f00e3b562fe32", "e5e51fc53b6346800f5a3e0b652d049a54ad53e32c105ba2ee866db53c6b3dec", "ded843f68543ec5e60dd8d219a0f85f6a8bc5c8fc21715e728f496c94c92cb6c"}, new String[]{"TJ-BOT", "local-retired-grand-tj-01", "c2ded402-5ca9-5fb9-8e13-b538b18b352e", "grand-tj", "16bf3c6a31b623c6d7d6d9950838fd295a5aee17d315f78e94b4a74ace595d2c", "eebe8061061e460c4aea2e23df17bf652b101b9e686641fa9239560cd237e206", "0633c226857b5551646e23ffaa252fd08e27f2e70ca031d0c93f2ad4785d3384", "6d793e09b086caea6a982fb51ce2e7145766d5d7222fa2e821929619badf2f66"}, new String[]{"yeti-BOT", "local-retired-holiday-yeti-01", "6670193b-e54e-5dbb-9574-82a1b91e9c4c", "holiday-yeti", "b5254fb68a9df3dd81e7ced86211bd0dc9367c25aaa8b5491e99a479f08356d8", "172506c280a830a479e7af4685a2c1baaa883c9e28906ec7cbf0c7fec1b84a10", "e4346538755b55ad7a4429dcb94f8a19d21d3af2512ce008e0f32f9da3416b2d", "9f5386e7301c9e17aa7a2d15af27ac2a374346f16b48217de7046b50f2d8a31a"}, new String[]{"gingerbread-man-BOT", "local-retired-holiday-gingerbread-01", "a86a75f4-9059-5947-a848-f361524595bf", "holiday-gingerbread", "436be86430fd4d29e390c0a31fe8a1165c7dd742537abe4ef6c9655440eddd67", "91a17a41fd2b43458db35619eb873c3fb67fc237d4815795aca0d5568a7835fa", "d9d1651e0ee9135deea30c3a8c1279a5b712a8d0053eb20f9a80d85ee6a81539", "08415454de8e39f992cc87641dffcb0026c7c1c5c13debc0a352cdc63c43bdc7"}, new String[]{"santa-BOT", "local-retired-holiday-santa-01", "c75d03d3-9ce4-5b26-b17b-0ef62e04a365", "holiday-santa", "30e6539efc34dd9dfce686c4c5347050367fd9dfb26463ada4c43bfdd9b13066", "939db2dca4f4a02e4b4637f3d1c1aeff12723d0e7327f231f9a94f27be4e3407", "8089095767445545024d720e344d9585047eae18ff89ac11d1157f83f252ff01", "fece40b221437f825918798d01d71858546f77848d47525869c249878b0f8e98"}, new String[]{"holly-BOT", "local-retired-holiday-holly-01", "05e53fb0-6d76-51fd-8abd-6d93730483a9", "holiday-holly", "538fdbc3273b9df2172e8c8557fa0e8ea671526e4eb785ba00881af6d6dae336", "9d39389a244d02bedbca2f3d526aacec0369cfd8977e89672718de59fa6b1bfb", "51a8827753bf47ea2992bd9c6437a387675cfafb3bc620a149bc91bef22e5ffd", "99a0a39dfbe2315097a681b35ecaa8131e86cd17d7451c8e68a5e69ab0c769d6"}, new String[]{"penguin-BOT", "local-retired-holiday-penguin-01", "fbe29898-e269-52a2-b8b4-6a9efc91ed67", "holiday-penguin", "70e5440e8a6d27124f684c83046baf005c15c17d859c7613b893ee57a895cdce", "ecc6d7405bef9cf946dee885d1579ec42d4828ad1f26074c273ae922d043a607", "dd89582646f267598f174f43ea26307791f0c00da2d3a9a7c3e5f79c682c8459", "4dc13d646473535486af788e7d507a1d64af2a6b21c4a518d1ff4756c8a702cb"}, new String[]{"sinta-BOT", "local-retired-holiday-sinta-01", "949aefed-6a29-5032-b05e-27cded989015", "holiday-sinta", "31d249bb3322f111f7b78401f74b53f2856b2bdddb4e9514500584193f6d3b87", "550f02c7064b3322ee054ff149c3665edc1fb044b4a2bb01b1535fffc445de17", "96b0ee1584baee9a24b2d56f2102f1caf84da398d9a0f308c9af0250b5eea891", "8fab738d7afcb417e57a134fd33232d96ca545a4e2d5aad37482f29b1a4b8efa"}, new String[]{"sleeping-magnus", "local-retired-magnus-sleep-01", "e12ac5d6-8db7-54a4-8776-d17ea3030e25", "magnus-sleep", "53ccd0738f9fc629d03f71860eb47691c98cc1d3ade5592e917381032b3b14cb", "84a2dfcb168df0860a56dda1f282dcf36026db38166f7b69b91cac35687cf77d", "8f8666bbd76ab9b6684292d88d0387e419ac42513f14c30c22dbd85c68244db5", "8261d546682f88b900031574977445a3971b8fc702eb155e00c25b617bbe2c36"}, new String[]{"ski-magnus", "local-retired-magnus-ski-01", "abc836f1-76d8-516a-839c-079c1e74333b", "magnus-ski", "97f15706c1ce76bdb202f0e65b1b4dfe77103af29a508f54f6e5553feb5fe76e", "4e059d3db907066975795da246542457a8235764c2d5617694670cea5a6c934c", "cd0591e80598e2b7529f87e27f81a91801ab584a77a13ce6d16d553caaaff757", "60e321211a6974091caa86ed366b3b9b841dd19bc44ec6c34fed1a00883c820c"}, new String[]{"soccer-magnus", "local-retired-magnus-soccer-01", "0a37d8d2-8029-54c3-b458-253e3177e67e", "magnus-soccer", "4a94c0fb41977d8fb6c9b170ecac09a13420fea5b8149e0aa1799971da9d2375", "f0e5261ca4e96d7e5c573128b91ff882dbd86c694c78512aeaa8300cb5c08bc5", "6874f864febcdf494bbd0a117092d46488f3b1bfee4b363298a0082f04cbd1af", "f3945ee266711b9b699a7b8e3e1b8e9486a4d95871f306951e78778cd477a3f2"}, new String[]{"chef-magnus", "local-retired-magnus-chef-01", "4f350544-d59d-59d3-94cf-7e1e0b85d1ed", "magnus-chef", "7f940c8d8e0b6ae61c6c020ec33c76355478cf36b5cc7d8f4eff5e0386966cfb", "b3d436eac084c75b31ebaac5df7c7d83088abc037d82e25e3f3d0c25c346863e", "52278ae5d3f75624815be5b8192b7374f949109be95ddc146695e5a86bdbb0be", "7a5ea9506ca85fcc28a89973761f7c63d75bc60a92700422063148a411782f85"}, new String[]{"benjichess-dog", "local-retired-dogs-benji-01", "14419c1e-3e75-50f9-909d-62dfb8375f05", "dogs-benji", "5d51b2db2ba6e0d7fa581aa17ceb821a93b57b92816833f5a99c95f22642cf5d", "66159b1ab1b922af0efcc7c0209234bc0d0de53f96dbee9cf3db7e42ab86eb58", "ab44840f1328a3f2f5fed60f21422bfa647abd1a5055ac1df5fe99b0a2b48047", "70206bf750be0dde5851b42804fa5b8c0c4f323238ce458508547c3960719b3a"}, new String[]{"wishboy-dog", "local-retired-dogs-wishboy-01", "86286997-030e-5f5c-bb95-ba1a50847a2a", "dogs-wishboy", "6a9b394045c44d4ecf8e061ca8df2eea8b2dd5109e65202857a99134f5039236", "fb45aa8030070e0122601f9c2bf8e395104ec815ec26c4e4124fd4a8baeaa341", "a6ff9dfd87892d32d31656bae870400599cd27bbf72ef90ed3f6a98173a530f2", "dd1c52637c2e6ad4e564fd929f7652ede267dec677e67e2b85e3a854a94d9387"}, new String[]{"buddybuckets-dog", "local-retired-dogs-buddybuckets-01", "191f86ec-506b-54af-95fe-b7400cd56191", "dogs-buddybuckets", "6d0634eefd92e696d02a00b4d6921b2ca51ff3a3149f0f15374e2758c0c8e7cb", "2b0e62a492c685bcadb849e0d7e878f1342bc85fbef8dfee24570412b7625a32", "37f03d4a433f668d7d69c8bf82fe2ffe2ce07060152303390da913e2de851510", "0997d6fe2a5e122a47981f95458c7798af6f3ac756fc9b60742049f2b57a2ccb"}, new String[]{"pinky-dog", "local-retired-dogs-pinky-01", "4b03c1c0-84f7-5b15-a788-48205e61509f", "dogs-pinky", "3d01e99f07a0b3740e0f1932f119ebe51d2ce595768a9fc1629cf0c8d4b2b174", "d562de2d94361a0f618e8913d7f403fa66861ce69bab1e62bd2713296db57f83", "c104ec00c9396936c906adeac8f28458174206b25237b2e3360cf6c63b0fe13f", "de10361941924bd877d301f137b9aed7cb11417ef828ae3b66cac9bf83d448ef"}, new String[]{"ponchik-dog", "local-retired-dogs-ponchik-01", "64dae2f3-f7a2-5d7f-8089-0b2ebf269828", "dogs-ponchik", "b68f4482a18902b8daa3b5e00e0e2bf41dad66457c5ae86b2fe78926ca047d37", "a519bf1203df920c0922ce0fabcdc50b5b686daa285caf84ceb10a13927e55d0", "e5a00f8c53384b7c73ed6a12b9c326dc6e9ddee24654bd5ab2184f84c7f02abe", "4d762d3e66575b44a3fb80945e80f6bccff5eb504b9077a6ef112f523085acc9"}};
    private static final List<String[]> all = new ArrayList<String[]>();
    private static volatile AssetManager mgr;

    static {
        all.addAll(Arrays.asList(IDS));
    }

    private Registry() {
    }

    public static void attach(Context context) {
        try {
            if (mgr != null || context == null) {
                return;
            }
            Context applicationContext = context.getApplicationContext();
            if (applicationContext != null) {
                context = applicationContext;
            }
            mgr = context.getAssets();
            load();
        } catch (RuntimeException e) {
        }
    }

    private static void load() {
        AssetManager assetManager = mgr;
        if (assetManager == null) {
            return;
        }
        InputStream stream = null;
        try {
            stream = assetManager.open(SLOTS);
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(stream, StandardCharsets.UTF_8));
            String header = reader.readLine();
            if (header == null || !HEADER.equals(header)) {
                return;
            }
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.length() == 0) {
                    continue;
                }
                String[] row = line.split("\t", -1);
                if (row.length != 8) {
                    continue;
                }
                if (!uuid(row[2]) || !hash(row[4]) || !hash(row[5])
                        || !hash(row[6]) || !hash(row[7])) {
                    continue;
                }
                if (find(row[1], row[2]) != null) {
                    continue;
                }
                all.add(row);
            }
        } catch (Exception e) {
        } finally {
            if (stream != null) {
                try {
                    stream.close();
                } catch (IOException e) {
                }
            }
        }
    }

    private static boolean uuid(String value) {
        if (value == null || value.length() != 36) {
            return false;
        }
        for (int i = 0; i < 36; i++) {
            char c = value.charAt(i);
            boolean dash = i == 8 || i == 13 || i == 18 || i == 23;
            if (dash) {
                if (c != '-') {
                    return false;
                }
            } else if (!((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'))) {
                return false;
            }
        }
        return true;
    }

    private static boolean hash(String value) {
        if (value == null || value.length() != 64) {
            return false;
        }
        for (int i = 0; i < 64; i++) {
            char c = value.charAt(i);
            if (!((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'))) {
                return false;
            }
        }
        return true;
    }

    public static boolean knownUuid(Object id) {
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i)[2].equals(id)) {
                return true;
            }
        }
        return false;
    }

    private static String[] find(String username, String id) {
        for (int i = 0; i < all.size(); i++) {
            String[] row = all.get(i);
            if (row[1].equals(username) && row[2].equals(id)) {
                return row;
            }
        }
        return null;
    }

    public static boolean pair(String username, String id) {
        return find(username, id) != null;
    }

    private static boolean ru() {
        return "ru".equals(Locale.getDefault().getLanguage());
    }

    private static String sha(byte[] body) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(body);
        char[] text = new char[digest.length * 2];
        for (int i = 0; i < digest.length; i++) {
            int value = digest[i] & 255;
            int at = i * 2;
            text[at] = "0123456789abcdef".charAt(value >>> 4);
            text[at + 1] = "0123456789abcdef".charAt(value & 15);
        }
        return new String(text);
    }

    private static byte[] read(String[] row, boolean russian, boolean profile) throws Exception {
        AssetManager assetManager = mgr;
        if (assetManager == null) {
            throw new IOException();
        }
        int limit = profile ? 8192 : 2097152;
        InputStream stream = null;
        try {
            stream = assetManager.open(ROOT + row[3] + "/" + (russian ? "ru" : "en")
                    + (profile ? ".pb" : ".bzp"));
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            while (true) {
                int count = stream.read(chunk);
                if (count == -1) {
                    byte[] body = buffer.toByteArray();
                    if (body.length == 0
                            || !row[(profile ? 4 : 6) + (russian ? 1 : 0)].equals(sha(body))) {
                        throw new IOException();
                    }
                    return body;
                }
                if (count <= 0 || buffer.size() > limit - count) {
                    throw new IOException();
                }
                buffer.write(chunk, 0, count);
            }
        } finally {
            if (stream != null) {
                stream.close();
            }
        }
    }

    public static String encoded(String username, String id) {
        String[] row = find(username, id);
        if (row == null) {
            return null;
        }
        try {
            return new String(read(row, Selection.russian(row[2]), false),
                    StandardCharsets.US_ASCII);
        } catch (Exception e) {
            return null;
        }
    }

    private static void varint(ByteArrayOutputStream stream, int value) {
        while (value >= 128) {
            stream.write(128 | (value & 127));
            value >>>= 7;
        }
        stream.write(value);
    }

    public static ListBotGroupsResponse append(ListBotGroupsResponse response) {
        if (response == null || mgr == null) {
            return response;
        }
        try {
            List groups = response.getBot_groups();
            HashSet names = new HashSet();
            HashSet ids = new HashSet();
            int existing = -1;
            for (int i = 0; i < groups.size(); i++) {
                BotGroup group = (BotGroup) groups.get(i);
                if (GROUP.equals(group.getUuid())) {
                    if (existing >= 0) {
                        return response;
                    }
                    existing = i;
                }
                List<BotPersonality> personalities = group.getBot_personalities();
                for (int j = 0; j < personalities.size(); j++) {
                    BotPersonality bot = personalities.get(j);
                    String username = bot.getUsername();
                    if (username != null) {
                        names.add(username.toLowerCase(Locale.ROOT));
                    }
                    ids.add(bot.getId());
                }
            }
            if (existing < 0) {
                return response;
            }
            BotGroup current = (BotGroup) groups.get(existing);
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            output.write(BotGroup.ADAPTER.encode(current));
            boolean russian = ru();
            int added = 0;
            for (int i = 0; i < all.size(); i++) {
                String[] row = all.get(i);
                if (!names.contains(row[0].toLowerCase(Locale.ROOT))
                        && !names.contains(row[1])
                        && !ids.contains(row[2])) {
                    try {
                        byte[] body = read(row, russian, true);
                        varint(output, 98);
                        varint(output, body.length);
                        output.write(body);
                        added++;
                        ids.add(row[2]);
                        names.add(row[1]);
                    } catch (IOException e) {
                    }
                }
            }
            if (added == 0) {
                return response;
            }
            BotGroup built = (BotGroup) BotGroup.ADAPTER.decode(output.toByteArray());
            if (GROUP.equals(built.getUuid())
                    && built.getBot_personalities().size()
                            == current.getBot_personalities().size() + added
                    && built.getBot_personalities().subList(0,
                            current.getBot_personalities().size())
                            .equals(current.getBot_personalities())) {
                ArrayList copy = new ArrayList(groups);
                copy.set(existing, built);
                return ListBotGroupsResponse.copy$default(response, copy,
                        (String) null, (ByteString) null, 6, (Object) null);
            }
            return response;
        } catch (Exception | LinkageError e) {
            return response;
        }
    }
}
