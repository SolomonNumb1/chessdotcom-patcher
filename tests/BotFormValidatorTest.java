package local.botpatcher;

import java.util.Collections;
import java.util.function.Consumer;
import local.botpatcher.BotFormValidator.Field;
import local.botpatcher.BotFormValidator.Input;
import local.botpatcher.BotFormValidator.Values;

public final class BotFormValidatorTest {
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    private static Input valid() {
        Input in = new Input();
        in.name = "  Bot  ";
        in.rating = " 1500 ";
        return in;
    }

    private static void reject(Field field, Consumer<Input> change) {
        Input in = valid();
        change.accept(in);
        try {
            BotFormValidator.validate(in);
            throw new AssertionError("Accepted invalid " + field);
        } catch (BotFormValidator.Invalid invalid) {
            check(invalid.field == field);
        }
    }

    public static void main(String[] args) throws Exception {
        Input in = valid();
        Values defaults = BotFormValidator.validate(in);
        check(defaults.name.equals("Bot") && defaults.ruName.isEmpty() && defaults.rating == 1500);
        check(defaults.country.equals("xx") && defaults.skill == 0 && defaults.white.isEmpty());
        String forty = String.join("", Collections.nCopies(40, "a"));
        String sixHundred = String.join("", Collections.nCopies(15, forty));
        in.name = forty;
        in.aboutEn = sixHundred;
        in.aboutRu = "  Hi!  ";
        in.country = " Fi ";
        in.style = 7;
        in.adapt = true;
        in.skill = "25";
        in.rating = "3200";
        in.white = "  4k3/8/8/8/8/8/8/4K3   w - - 0 1 ";
        Values parsed = BotFormValidator.validate(in);
        check(parsed.name.equals(forty) && parsed.aboutRu.equals("Hi!") && parsed.country.equals("fi"));
        check(parsed.style == 7 && parsed.adapt && parsed.skill == 25 && parsed.rating == 3200);
        check(parsed.white.equals("4k3/8/8/8/8/8/8/4K3 w - - 0 1"));
        in.rating = "200";
        in.country = "XX";
        in.skill = "1";
        check(BotFormValidator.validate(in).country.equals("xx"));
        check(parsed.rating == 3200 && defaults.name.equals("Bot"));
        reject(Field.NAME, i -> i.name = "  ");
        reject(Field.NAME, i -> i.name = "bad\tname");
        reject(Field.RU_NAME, i -> i.ruName = forty + "x");
        reject(Field.ABOUT_EN, i -> i.aboutEn = sixHundred + "x");
        reject(Field.ABOUT_RU, i -> i.aboutRu = sixHundred + "x");
        reject(Field.RATING, i -> i.rating = "199");
        reject(Field.RATING, i -> i.rating = "3201");
        reject(Field.RATING, i -> i.rating = "999999999999");
        reject(Field.SKILL, i -> i.skill = "0");
        reject(Field.SKILL, i -> i.skill = "26");
        reject(Field.SKILL, i -> i.skill = "not-a-number");
        reject(Field.WHITE, i -> i.white = "8/8/8/8/8/8/8/8 w - - 0 1");
        reject(Field.BLACK, i -> i.black = "not FEN");
        reject(Field.LABEL, i -> i.label = "A\u2066B");
        reject(Field.LABEL, i -> i.label = "A\u202eB");
        reject(Field.COUNTRY, i -> i.country = "ZZ");
        System.out.println("BotFormValidatorTest passed");
    }
}
