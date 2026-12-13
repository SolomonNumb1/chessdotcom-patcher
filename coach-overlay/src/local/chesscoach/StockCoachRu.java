package local.chesscoach;

import android.content.Context;
import android.os.LocaleList;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Device-local Russian text only. Never changes the selected coach or audio locale. */
final class StockCoachRu {
    private static final java.util.regex.Pattern REQUEST = java.util.regex.Pattern.compile(
            "com[.]chess[.]features[.]versusbots[.]chat[.][a-z][a-z0-9]{0,5}[$]a[$]b");
    static boolean isCoachRequest(Object request) {
        return request != null && REQUEST.matcher(request.getClass().getName()).matches();
    }
    private static final java.util.regex.Pattern LOCALE = java.util.regex.Pattern.compile(
            "[a-zA-Z]{2,3}(?:[-_][a-zA-Z0-9]{2,8}){0,3}");
    private static final java.util.regex.Pattern ID = java.util.regex.Pattern.compile(
            "(?:[A-Za-z0-9]{1,32}_coach|Local_MyCoach(?:_[0-9a-f]{32})?)");

    private static String value(Object request,String member) throws ReflectiveOperationException {
        Class<?> type=request.getClass();
        try { return (String)type.getMethod(member).invoke(request); }
        catch(NoSuchMethodException absent) {
            java.lang.reflect.Field field=type.getDeclaredField(member);
            field.setAccessible(true);
            return (String)field.get(request);
        }
    }

    /** The optimizer can replace accessors with fields and change their order. */
    static String[] requestParts(Object request) throws ReflectiveOperationException {
        if(!isCoachRequest(request)) return null;
        String a=value(request,"a"), b=value(request,"b");
        if(a==null||b==null) return null;
        if(ID.matcher(a).matches()&&LOCALE.matcher(b).matches()) return new String[]{a,b};
        if(ID.matcher(b).matches()&&LOCALE.matcher(a).matches()) return new String[]{b,a};
        return null;
    }
    private static final String DIRECTORY = "local-coach/v1/stock-ru/";
    private static final int MAX_BYTES = 8_000_000;
    private static final Set<String> STOCK_IDS = new HashSet<>(Arrays.asList(
            "Anand_coach", "Anna_coach", "Ben_coach", "Botez_coach", "Calvin_coach",
            "Canty_coach", "Danny_coach", "Drwolf_coach", "Generic_coach", "Hikaru_coach",
            "Judit_coach", "Levy_coach", "Magnus_coach", "Mittens_coach", "Ruben_coach",
            "Sloane_coach", "Tania_coach"));
    private static Context cachedContext;
    private static String cachedId;
    private static String cachedText;

    private StockCoachRu() {}

    static String speech(Context app, Object request) {
        if (app == null || !isCoachRequest(request)) return null;
        try {
            LocaleList locales = app.getResources().getConfiguration().getLocales();
            if (locales.isEmpty() || !"ru".equals(locales.get(0).getLanguage())) return null;
            // Celebrity entries can request English even in a Russian UI. Don't override
            // an explicitly requested third language, bots, or user-created trainer IDs.
            String[] parts=requestParts(request);
            if(parts==null) return null;
            String language = Locale.forLanguageTag(parts[1].replace('_', '-')).getLanguage();
            if (!"en".equals(language) && !"ru".equals(language)) return null;
            String textId=parts[0];
            return STOCK_IDS.contains(textId) ? load(app, textId) : null;
        } catch (IOException | ReflectiveOperationException | RuntimeException ex) {
            return null;
        }
    }

    private static synchronized String load(Context app, String id) throws IOException {
        if (app == cachedContext && id.equals(cachedId)) return cachedText;
        try (InputStream input = app.getAssets().open(DIRECTORY + id + ".bzp");
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buf = new byte[32768];
            for (int n; (n = input.read(buf)) != -1; ) {
                if (n <= 0 || output.size() > MAX_BYTES - n) return null;
                output.write(buf, 0, n);
            }
            if (output.size() < 24 || output.size() % 4 != 0) return null;
            String value = output.toString(StandardCharsets.US_ASCII.name());
            int padding = value.endsWith("==") ? 2 : (value.endsWith("=") ? 1 : 0);
            for (int i = 0; i < value.length() - padding; i++) {
                char c = value.charAt(i);
                if (!(c >= 'A' && c <= 'Z' || c >= 'a' && c <= 'z'
                        || c >= '0' && c <= '9' || c == '+' || c == '/')) return null;
            }
            cachedContext = app;
            cachedId = id;
            cachedText = value;
            return value;
        }
    }
}
