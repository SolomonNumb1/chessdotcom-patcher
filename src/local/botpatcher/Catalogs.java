package local.botpatcher;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class Catalogs {
    static final int CAP = 512 * 1024;
    private static final Pattern REPO =
            Pattern.compile("[A-Za-z0-9][A-Za-z0-9-]{0,38}/[A-Za-z0-9_.-]{1,100}");
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]{0,80}");
    private static final Pattern SAFE_RAW =
            Pattern.compile(
                    "/[A-Za-z0-9][A-Za-z0-9-]{0,38}/[A-Za-z0-9_.-]{1,100}/[A-Za-z0-9_.-]+(?:/[A-Za-z0-9_.-]+)+[.]json");

    static final class Item {
        final String id, en, ru;
        final Set<Long> builds;

        Item(String id, String en, String ru, Set<Long> builds) {
            this.id = id;
            this.en = en;
            this.ru = ru;
            this.builds = builds;
        }

        String title(Locale lang) {
            return "ru".equals(lang.getLanguage()) ? ru : en;
        }

        boolean supports(long build) {
            return builds.contains(build);
        }
    }

    static URI source(String input, String kind) {
        String t = input.trim();
        if (t.startsWith("https://github.com/")) t = t.substring(19);
        if (t.endsWith(".git") && !t.startsWith("https://")) t = t.substring(0, t.length() - 4);
        if (t.endsWith("/") && !t.startsWith("https://")) t = t.substring(0, t.length() - 1);
        if (REPO.matcher(t).matches())
            t = "https://raw.githubusercontent.com/" + t + "/HEAD/" + kind + ".json";
        URI u = URI.create(t);
        if (!"https".equals(u.getScheme())
                || !"raw.githubusercontent.com".equals(u.getHost())
                || u.getPort() != -1
                || u.getUserInfo() != null
                || u.getRawQuery() != null
                || u.getRawFragment() != null
                || !SAFE_RAW.matcher(u.getRawPath()).matches()
                || u.getRawPath().contains("/../")
                || u.getRawPath().contains("/./")) throw new IllegalArgumentException("source");
        return u;
    }

    static String read(InputStream is) throws IOException {
        try (InputStream input = is;
                ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = input.read(buf)) != -1) {
                if (n <= 0 || bytes.size() > CAP - n) throw new IOException("size");
                bytes.write(buf, 0, n);
            }
            return new String(bytes.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    static String fetch(URI source) throws IOException {
        HttpsURLConnection c = (HttpsURLConnection) source.toURL().openConnection();
        c.setConnectTimeout(6000);
        c.setReadTimeout(6000);
        c.setInstanceFollowRedirects(false);
        c.setRequestProperty("Accept", "application/json, text/plain");
        try {
            if (c.getResponseCode() != 200 || c.getContentLengthLong() > CAP)
                throw new IOException("response");
            return read(c.getInputStream());
        } finally {
            c.disconnect();
        }
    }

    static List<Item> parse(String json, String kind) throws JSONException {
        JSONObject o = new JSONObject(json);
        if (o.getInt("schema") != 1 || !kind.equals(o.getString("kind")))
            throw new JSONException("schema");
        JSONArray all = o.getJSONArray("items");
        if (all.length() > 2500) throw new JSONException("rows");
        Set<String> seen = new HashSet<>();
        List<Item> items = new ArrayList<>();
        for (int i = 0; i < all.length(); i++) {
            JSONObject row = all.getJSONObject(i);
            String key = row.getString("id");
            if (!ID.matcher(key).matches() || !seen.add(key.toLowerCase(Locale.ROOT)))
                throw new JSONException("id");
            JSONObject names = row.getJSONObject("name");
            String en = label(names.getString("en")), ru = label(names.getString("ru"));
            JSONArray supported = row.getJSONArray("builds");
            if (supported.length() == 0 || supported.length() > 64)
                throw new JSONException("builds");
            Set<Long> builds = new HashSet<>();
            for (int j = 0; j < supported.length(); j++) {
                Object val = supported.get(j);
                if (!(val instanceof Integer || val instanceof Long))
                    throw new JSONException("build type");
                long b = ((Number) val).longValue();
                if (b <= 0 || !builds.add(b)) throw new JSONException("build");
            }
            items.add(new Item(key, en, ru, builds));
        }
        return items;
    }

    private static String label(String label) throws JSONException {
        String s = label.trim();
        if (s.isEmpty()
                || s.length() > 140
                || s.codePoints()
                        .anyMatch(
                                x ->
                                        Character.isISOControl(x)
                                                || x == 0x202e
                                                || x == 0x202d
                                                || x == 0x202a
                                                || x == 0x202b
                                                || x == 0x202c
                                                || x >= 0x2066 && x <= 0x2069))
            throw new JSONException("name");
        return s;
    }

    static JSONObject export(long build, Set<String> local, Set<String> ru) throws JSONException {
        JSONObject result = new JSONObject();
        result.put("schema", 1);
        result.put("versionCode", build);
        result.put("localBots", new JSONArray(new java.util.TreeSet<>(local)));
        result.put("translations", new JSONArray(new java.util.TreeSet<>(ru)));
        return result;
    }
}
