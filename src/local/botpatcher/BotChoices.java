package local.botpatcher;

import java.util.Set;

final class BotChoices {
    private BotChoices() {}

    static void change(Set<String> local, Set<String> ru, String id, boolean translation,
            boolean restored, boolean enabled) {
        Set<String> target = translation ? ru : local;
        if (enabled) target.add(id);
        else target.remove(id);
        if (!restored) return;
        if (translation && enabled) local.add(id);
        if (!translation && !enabled) ru.remove(id);
    }
}
