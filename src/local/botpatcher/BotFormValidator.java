package local.botpatcher;

import java.util.Arrays;
import java.util.Locale;
import local.botpatcher.core.BotProfile;

/** Pure parsing and validation. No views, persistence or changes to a live bot. */
final class BotFormValidator {
    static final int MIN_RATING = 200, MAX_RATING = 3200;

    enum Field { NAME, RU_NAME, ABOUT_EN, ABOUT_RU, RATING, SKILL, WHITE, BLACK, LABEL, COUNTRY }

    static final class Invalid extends Exception {
        final Field field;
        Invalid(Field field) {
            super(field.name());
            this.field = field;
        }
    }

    static final class Input {
        String name = "", ruName = "", aboutEn = "", aboutRu = "";
        String rating = "", skill = "", white = "", black = "", label = "", country = "";
        boolean adapt;
        int style;
    }

    static final class Values {
        final String name, ruName, aboutEn, aboutRu, white, black, label, country;
        final int rating, skill, style;
        final boolean adapt;

        private Values(Input in) throws Invalid {
            name = in.name.trim();
            ruName = in.ruName.trim();
            aboutEn = in.aboutEn.trim();
            aboutRu = in.aboutRu.trim();
            if (name.isEmpty() || invalidName(name)) throw new Invalid(Field.NAME);
            if (invalidName(ruName)) throw new Invalid(Field.RU_NAME);
            if (aboutEn.length() > 600) throw new Invalid(Field.ABOUT_EN);
            if (aboutRu.length() > 600) throw new Invalid(Field.ABOUT_RU);
            rating = number(in.rating.trim(), MIN_RATING, MAX_RATING, Field.RATING);
            String level = in.skill.trim();
            skill = level.isEmpty() ? 0 : number(level, 1, BotProfile.MAX_LEVEL, Field.SKILL);
            white = fen(in.white, Field.WHITE);
            black = fen(in.black, Field.BLACK);
            label = in.label.trim();
            if (invalidName(label) || label.chars().anyMatch(c ->
                    c >= 0x202a && c <= 0x202e || c >= 0x2066 && c <= 0x2069))
                throw new Invalid(Field.LABEL);
            String code = in.country.trim().toUpperCase(Locale.ROOT);
            if (!code.isEmpty() && !"XX".equals(code)
                    && !Arrays.asList(Locale.getISOCountries()).contains(code))
                throw new Invalid(Field.COUNTRY);
            country = code.isEmpty() ? "xx" : code.toLowerCase(Locale.ROOT);
            adapt = in.adapt;
            style = in.style;
        }
    }

    private BotFormValidator() {}

    static Values validate(Input input) throws Invalid {
        return new Values(input);
    }

    private static boolean invalidName(String value) {
        return value.length() > 40 || value.chars().anyMatch(Character::isISOControl);
    }

    private static int number(String value, int min, int max, Field field) throws Invalid {
        try {
            int n = Integer.parseInt(value);
            if (n >= min && n <= max) return n;
        } catch (NumberFormatException ignored) {
            // Conversion and range errors are both reported on this field.
        }
        throw new Invalid(field);
    }

    private static String fen(String value, Field field) throws Invalid {
        try {
            return BotProfile.normalizeStartFen(value);
        } catch (IllegalArgumentException ex) {
            throw new Invalid(field);
        }
    }
}
