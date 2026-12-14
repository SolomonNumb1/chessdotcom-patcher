package local.botpatcher;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Catalog selection shared by the counters, patch request and profile export. */
final class SelectorModel {
    static final class Item {
        final String id, en, ru;
        private final Set<Long> builds;

        Item(String id, String en, String ru, Set<Long> builds) {
            this.id = id;
            this.en = en;
            this.ru = ru;
            this.builds = new HashSet<>(builds);
        }

        String title(Locale lang) {
            return "ru".equals(lang.getLanguage()) ? ru : en;
        }
    }

    final Section local, translations;

    SelectorModel(long version, List<Item> localItems, List<Item> translatedItems,
            Set<String> selectedLocal, Set<String> selectedRu) {
        Map<String, Item> merged = new LinkedHashMap<>();
        for (Item item : translatedItems) merged.put(item.id, item);
        // Local bots also have Russian dialogue. Their catalog entry takes precedence.
        for (Item item : localItems) merged.put(item.id, item);
        local = new Section(false, version, localItems, selectedLocal);
        translations = new Section(true, version, new ArrayList<>(merged.values()), selectedRu);
        for (String id : selectedRu) if (local.available.contains(id)) local.chosen.add(id);
    }

    final class Section {
        final List<Item> items;
        private final boolean translated;
        private final Set<String> available = new HashSet<>(), chosen;

        private Section(boolean translated, long version, List<Item> items, Set<String> selected) {
            this.translated = translated;
            this.items = Collections.unmodifiableList(new ArrayList<>(items));
            this.chosen = new HashSet<>(selected);
            for (Item item : items) if (item.builds.contains(version)) available.add(item.id);
        }

        boolean ready(Item item) { return available.contains(item.id); }
        boolean selected(Item item) { return chosen.contains(item.id); }

        // Preserve unavailable choices in preferences but never submit them to the patcher.
        Set<String> preferences() { return new HashSet<>(chosen); }

        Set<String> compatible() {
            Set<String> out = preferences();
            out.retainAll(available);
            return out;
        }

        void choose(Item item, boolean enabled) {
            if (ready(item)) BotChoices.change(local.chosen, translations.chosen, item.id,
                    translated, local.available.contains(item.id), enabled);
        }

        void chooseVisible(List<Item> visible, boolean enabled) {
            for (Item item : visible) choose(item, enabled);
        }

        List<Item> search(String query, Locale locale) {
            String q = query.trim().toLowerCase(Locale.ROOT);
            List<Item> result = new ArrayList<>();
            for (Item item : items) {
                if (q.isEmpty() || item.id.toLowerCase(Locale.ROOT).contains(q)
                        || item.en.toLowerCase(Locale.ROOT).contains(q)
                        || item.ru.toLowerCase(Locale.ROOT).contains(q)) result.add(item);
            }
            Collator sorter = Collator.getInstance(locale);
            result.sort((a, b) -> sorter.compare(a.title(locale), b.title(locale)));
            return result;
        }
    }
}
