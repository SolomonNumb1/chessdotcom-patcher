package local.botpatcher;

import java.util.HashSet;
import java.util.Set;

public final class BotChoicesTest {
    private static void expect(boolean ok) {
        if (!ok) throw new AssertionError();
    }
    public static void main(String[] args) {
        Set<String> local = new HashSet<>(), ru = new HashSet<>();
        BotChoices.change(local, ru, "MittensBot", false, true, true);
        expect(local.contains("MittensBot") && ru.isEmpty());
        BotChoices.change(local, ru, "DeadlostBot", true, true, true);
        expect(local.contains("DeadlostBot") && ru.contains("DeadlostBot"));
        BotChoices.change(local, ru, "DeadlostBot", true, true, false);
        expect(local.contains("DeadlostBot") && ru.isEmpty());
        BotChoices.change(local, ru, "DeadlostBot", true, true, true);
        BotChoices.change(local, ru, "DeadlostBot", false, true, false);
        expect(!local.contains("DeadlostBot") && ru.isEmpty());
        BotChoices.change(local, ru, "current", true, false, true);
        expect(!local.contains("current") && ru.contains("current"));
        expect(local.contains("MittensBot"));
        System.out.println("BotChoicesTest passed");
    }
}
