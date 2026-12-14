package local.botpatcher;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import local.botpatcher.SelectorModel.Item;

public final class SelectorModelTest {
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    public static void main(String[] args) {
        Item shared = new Item("retired", "Zebra", "Аист", Collections.singleton(10L));
        Item translation = new Item("live", "Alpha", "Ястреб", Collections.singleton(10L));
        Item unsupported = new Item("other", "Theta", "Сокол", Collections.singleton(9L));
        Item duplicate = new Item("retired", "Old", "Old", Collections.singleton(9L));
        Set<String> prefs = new HashSet<>(Arrays.asList("retired", "stale"));
        SelectorModel m = new SelectorModel(10, Arrays.asList(shared, unsupported),
                Arrays.asList(translation, duplicate), Collections.emptySet(), prefs);
        prefs.clear();
        check(m.local.selected(shared) && m.translations.selected(shared));
        check(m.translations.items.size() == 3 && m.translations.ready(shared));
        check(m.translations.preferences().contains("stale"));
        check(m.translations.compatible().equals(Collections.singleton("retired")));
        m.local.choose(shared, false);
        check(!m.translations.selected(shared));
        List<Item> ru = m.translations.search("  АИСТ  ", Locale.ENGLISH);
        check(ru.size() == 1 && ru.get(0) == shared);
        m.translations.chooseVisible(ru, true);
        check(m.local.selected(shared) && !m.translations.selected(translation));
        m.translations.choose(shared, false);
        check(m.local.selected(shared));
        m.translations.chooseVisible(m.translations.search("", Locale.ENGLISH), true);
        check(m.translations.compatible().size() == 2 && !m.translations.selected(unsupported));
        check(!m.local.selected(translation));
        check(m.translations.search("LiVE", Locale.ENGLISH).get(0) == translation);
        check(m.translations.search("zEb", Locale.ENGLISH).get(0) == shared);
        check(m.translations.search("", Locale.ENGLISH).get(0) == translation);
        check(m.translations.search("", new Locale("ru")).get(0) == shared);
        m.translations.compatible().clear();
        m.local.preferences().clear();
        check(m.translations.selected(shared) && m.local.selected(shared));
        System.out.println("SelectorModelTest passed");
    }
}
