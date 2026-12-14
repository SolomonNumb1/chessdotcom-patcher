package local.botpatcher;

import local.botpatcher.preview.R;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import local.botpatcher.core.Dialogue;
import local.botpatcher.core.EventCatalog;

/**
 * Event-by-event dialogue editor. Events come from the official trigger
 * catalog; each event keeps any number of reply variants and its trigger
 * metadata. Everything is data in {@code spec.json}.
 */
public final class RepliesActivity extends Activity {
    static final String EXTRA_SLUG = "slug";
    static final String EXTRA_LOCALE = "locale";

    private static final Pattern KEY =
            Pattern.compile("botchat-(computer|player)_(.+)");
    private static final Pattern VARIANT = Pattern.compile("(\\d{1,3})");

    private final DialogDraft replyDraft = new DialogDraft(this);
    private Palette palette;
    private CustomBots.Bot bot;
    private Dialogue pack;
    private EventCatalog catalog;
    private String locale = CustomBots.EN;
    private ListView list;
    private TextView empty;
    private final List<Configured> rows = new ArrayList<>();
    private BaseAdapter adapter;

    private static final class Configured {
        final String side, id;

        Configured(String side, String id) {
            this.side = side;
            this.id = id;
        }

        String key() {
            return side + "\t" + id;
        }
    }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        palette = new Palette(this);
        bot = CustomBots.find(this, getIntent().getStringExtra(EXTRA_SLUG));
        if (bot == null) {
            finish();
            return;
        }
        String requested = getIntent().getStringExtra(EXTRA_LOCALE);
        if (requested != null && bot.texts.containsKey(requested)) locale = requested;
        pack = bot.pack(locale);
        try (java.io.InputStream data = getAssets().open("events.tsv")) {
            catalog = EventCatalog.parse(data);
        } catch (IOException ignored) {
            Toast.makeText(this, R.string.bot_events_unavailable, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        LinearLayout root = column();
        root.setPadding(dp(18), dp(10), dp(18), dp(10));
        root.setBackgroundColor(palette.surface);
        LinearLayout top = row(root);
        top.setGravity(Gravity.CENTER_VERTICAL);
        Button back = new Button(this);
        back.setText("\u2039");
        back.setTextSize(25);
        back.setContentDescription(getString(R.string.bot_go_back));
        palette.button(back, 0);
        top.addView(back, new LinearLayout.LayoutParams(dp(44), dp(48)));
        back.setOnClickListener(v -> finish());
        LinearLayout header = column();
        top.addView(header, new LinearLayout.LayoutParams(0, -2, 1));
        TextView title = text(23, false);
        title.setText(R.string.bot_replies);
        title.setTypeface(Typeface.create("sans-serif-medium", 0));
        header.addView(title);
        TextView language = text(13, true);
        language.setText(languageName(locale));
        header.addView(language);
        Button add = new Button(this);
        add.setText(R.string.add_event);
        palette.button(add, 1);
        top.addView(add, new LinearLayout.LayoutParams(-2, -2));
        add.setOnClickListener(v -> pickEvent());

        TextView hint = text(13, true);
        hint.setText(R.string.bot_replies_simple_help);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
        hintParams.topMargin = dp(8);
        hintParams.bottomMargin = dp(10);
        root.addView(hint, hintParams);

        empty = text(15, true);
        empty.setText(R.string.no_events);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(dp(12), dp(30), dp(12), dp(30));
        root.addView(empty);

        list = new ListView(this);
        list.setDivider(new android.graphics.drawable.ColorDrawable(palette.surface));
        list.setDividerHeight(dp(7));
        list.setSelector(palette.listTouch());
        list.setClipToPadding(false);
        list.setBackgroundColor(palette.surface);
        root.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        adapter =
                new BaseAdapter() {
                    public int getCount() {
                        return rows.size();
                    }

                    public Object getItem(int i) {
                        return rows.get(i);
                    }

                    public long getItemId(int i) {
                        return i;
                    }

                    public View getView(int i, View reuse, ViewGroup parent) {
                        return rowView(rows.get(i), reuse);
                    }
                };
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> edit(rows.get(position)));
        setContentView(root);
        palette.window();
        reload();
        ArrayList<String> draft = replyDraft.restore(state);
        if (draft != null && draft.size() >= 6 && draft.size() % 2 == 0
                && (Dialogue.COMPUTER.equals(draft.get(0)) || Dialogue.PLAYER.equals(draft.get(0)))
                && (catalog.find(draft.get(0), draft.get(1)) != null || EventCatalog.positionKey(draft.get(1)))
                && draft.get(5).matches("[0-9]{1,4}") && Integer.parseInt(draft.get(5)) <= (draft.size() - 6) / 2)
            edit(new Configured(draft.get(0), draft.get(1)), null, false, draft);
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        replyDraft.save(state);
    }

    private int dp(int px) {
        return Math.round(px * getResources().getDisplayMetrics().density);
    }

    private LinearLayout column() {
        LinearLayout a = new LinearLayout(this);
        a.setOrientation(LinearLayout.VERTICAL);
        return a;
    }

    private LinearLayout row(LinearLayout parent) {
        LinearLayout a = new LinearLayout(this);
        a.setOrientation(LinearLayout.HORIZONTAL);
        parent.addView(a, new LinearLayout.LayoutParams(-1, -2));
        return a;
    }

    private TextView text(int size, boolean subdued) {
        TextView view = new TextView(this);
        view.setTextSize(size);
        palette.text(view, subdued);
        return view;
    }

    private String languageName(String value) {
        return CustomBots.localeLabel(value);
    }

    private String eventTitle(String id) {
        if (EventCatalog.positionKey(id)) return getString(R.string.bot_exact_position);
        switch (id) {
            case "starts": return getString(R.string.ux_event_starts);
            case "first_move": return getString(R.string.ux_event_first);
            case "idle_banter": return getString(R.string.ux_event_idle);
            case "captures": return getString(R.string.ux_event_capture);
            case "castles": return getString(R.string.ux_event_castle);
            case "gives_check": return getString(R.string.ux_event_check);
            case "draws": return getString(R.string.ux_event_draw);
            case "win_by_checkmate": return getString(R.string.ux_event_mate);
            case "opponent_resignation": return getString(R.string.ux_event_resign);
            default:
                String title = id.replace('_', ' ').trim();
                return title.isEmpty() ? id : Character.toUpperCase(title.charAt(0)) + title.substring(1);
        }
    }

    private String eventLabel(Configured value) {
        return eventTitle(value.id) + "  \u00b7  " + sideName(value.side);
    }

    private TextView explanation(LinearLayout parent, int content) {
        TextView message = text(13, true);
        message.setText(content);
        message.setPadding(0, dp(4), 0, dp(8));
        parent.addView(message);
        return message;
    }

    private String sideName(String side) {
        return Dialogue.COMPUTER.equals(side)
                ? getString(R.string.side_computer)
                : getString(R.string.side_player);
    }

    private void reload() {
        List<Configured> found = new ArrayList<>();
        Map<String, Configured> unique = new LinkedHashMap<>();
        for (String key : pack.lines().keySet()) {
            Configured value = parse(key);
            if (value != null && !unique.containsKey(value.key())) {
                unique.put(value.key(), value);
                found.add(value);
            }
        }
        found.sort(
                (a, b) -> {
                    int side = a.side.compareTo(b.side);
                    return side != 0 ? side : a.id.compareTo(b.id);
                });
        rows.clear();
        rows.addAll(found);
        adapter.notifyDataSetChanged();
        empty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
        list.setVisibility(rows.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private Configured parse(String key) {
        Matcher matcher = KEY.matcher(key);
        if (!matcher.matches()) return null;
        String side = matcher.group(1);
        String rest = matcher.group(2);
        String event = rest;
        if (catalog.find(side, event) == null) {
            event = rest.replaceFirst("-(?:unhinged-)?\\d{1,3}$", "");
        }
        if (event.isEmpty() || (catalog.find(side, event) == null && !EventCatalog.positionKey(event))) return null;
        return new Configured(side, event);
    }

    private final class Row extends LinearLayout {
        final TextView title, note;

        Row() {
            super(RepliesActivity.this);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setMinimumHeight(dp(62));
            setPadding(dp(14), dp(6), dp(12), dp(6));
            palette.tile(this);
            LinearLayout labels = column();
            addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
            title = text(16, false);
            labels.addView(title);
            note = text(13, true);
            labels.addView(note);
            TextView arrow = text(20, true);
            arrow.setText("›");
            addView(arrow);
        }
    }

    private View rowView(Configured value, View reuse) {
        Row view = reuse instanceof Row ? (Row) reuse : new Row();
        view.title.setText(eventLabel(value));
        TreeMap<Integer, String> replies = replies(value, false);
        int alternate = replies(value, true).size();
        view.note.setText(getString(R.string.reply_count, replies.size() + alternate)
                + (EventCatalog.positionKey(value.id) ? "\n" + value.id : ""));
        return view;
    }

    private TreeMap<Integer, String> replies(Configured value, boolean alternate) {
        TreeMap<Integer, String> out = new TreeMap<>();
        String base = Dialogue.baseKey(value.side, value.id);
        for (Map.Entry<String, String> entry : pack.lines().entrySet()) {
            String key = entry.getKey();
            if (!alternate && key.equals(base)) {
                out.put(1, entry.getValue());
                continue;
            }
            String prefix = base + (alternate ? "-unhinged-" : "-");
            if (!key.startsWith(prefix)) continue;
            String tail = key.substring(prefix.length());
            Matcher matcher = VARIANT.matcher(tail);
            if (!matcher.matches()) continue;
            try {
                int variant = Integer.parseInt(tail);
                if (variant > 0) out.put(variant, entry.getValue());
            } catch (NumberFormatException ignored) {
            }
        }
        return out;
    }

    private final class Picker extends BaseAdapter {
        final List<EventCatalog.Event> shown = new ArrayList<>();

        void filter(String query) {
            String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
            shown.clear();
            for (EventCatalog.Event event : catalog.events()) {
                if (!event.isStock()) continue;
                if (q.isEmpty()
                        || event.id.toLowerCase(Locale.ROOT).contains(q)
                        || event.side.toLowerCase(Locale.ROOT).contains(q)
                        || eventTitle(event.id).toLowerCase(Locale.ROOT).contains(q)
                        || sideName(event.side).toLowerCase(Locale.ROOT).contains(q)
                        || event.category().toLowerCase(Locale.ROOT).contains(q)) shown.add(event);
            }
            notifyDataSetChanged();
        }

        public int getCount() {
            return shown.size();
        }

        public Object getItem(int i) {
            return shown.get(i);
        }

        public long getItemId(int i) {
            return i;
        }

        public View getView(int i, View reuse, ViewGroup parent) {
            LinearLayout box =
                    reuse instanceof LinearLayout ? (LinearLayout) reuse : column();
            if (!(reuse instanceof LinearLayout)) {
                box.setPadding(dp(14), dp(7), dp(14), dp(7));
                TextView title = text(15, false);
                title.setTag("title");
                box.addView(title);
                TextView note = text(12, true);
                note.setTag("note");
                box.addView(note);
            }
            EventCatalog.Event event = shown.get(i);
            TextView title = (TextView) box.findViewWithTag("title");
            TextView note = (TextView) box.findViewWithTag("note");
            boolean already = false;
            for (Configured value : rows)
                if (value.side.equals(event.side) && value.id.equals(event.id)) already = true;
            title.setText(eventTitle(event.id));
            note.setText(sideName(event.side) + (already
                    ? "  \u00b7  " + getString(R.string.ux_already) : "")
                    + (event.position ? "\n" + event.id : ""));
            return box;
        }
    }

    private void pickEvent() {
        LinearLayout content = column();
        content.setPadding(dp(16), dp(4), dp(16), dp(4));
        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setHint(R.string.event_search);
        palette.field(search);
        content.addView(search);
        ListView options = new ListView(this);
        options.setDivider(null);
        options.setDividerHeight(0);
        options.setSelector(palette.listTouch());
        content.addView(options, new LinearLayout.LayoutParams(-1, dp(420)));
        Picker picker = new Picker();
        picker.filter("");
        options.setAdapter(picker);
        AlertDialog dialog =
                new AlertDialog.Builder(this)
                        .setTitle(R.string.choose_event)
                        .setView(content)
                        .setNegativeButton(android.R.string.cancel, null)
                        .create();
        search.addTextChangedListener(
                new android.text.TextWatcher() {
                    public void beforeTextChanged(CharSequence s, int a, int c, int d) {}

                    public void onTextChanged(CharSequence s, int a, int b, int c) {
                        picker.filter(s.toString());
                    }

                    public void afterTextChanged(android.text.Editable s) {}
                });
        options.setOnItemClickListener(
                (parent, view, position, id) -> {
                    EventCatalog.Event event = picker.shown.get(position);
                    dialog.dismiss();
                    Configured value = new Configured(event.side, event.id);
                    edit(value, event.trigger(), true);
                });
        dialog.show();
    }

    private void edit(Configured value) {
        edit(value, pack.triggers().get(value.id), false);
    }

    private void edit(
            Configured value,
            Dialogue.Trigger defaultTrigger,
            boolean fresh) {
        edit(value, defaultTrigger, fresh, null);
    }

    private void edit(Configured value, Dialogue.Trigger defaultTrigger, boolean fresh, List<String> draft) {
        TreeMap<Integer, String> existing = replies(value, false);
        TreeMap<Integer, String> alternate = replies(value, true);
        ScrollView scroll = new ScrollView(this);
        LinearLayout content = column();
        content.setPadding(dp(18), dp(4), dp(18), dp(4));
        scroll.addView(content);

        TextView event = text(16, false);
        event.setTypeface(Typeface.create("sans-serif-medium", 0));
        event.setText(eventLabel(value));
        content.addView(event);
        if (EventCatalog.positionKey(value.id)) {
            TextView detail = text(12, true);
            detail.setText(value.id);
            content.addView(detail);
        }
        explanation(content, R.string.ux_replies_plain);

        LinearLayout advanced = column();
        advanced.setVisibility(View.GONE);
        int split = draft == null ? 0 : 6 + 2 * Integer.parseInt(draft.get(5));
        List<ReplyField> regularRows = replyGroup(content, existing, false, advanced,
                draft == null ? null : draft.subList(6, split));
        Button toggle = new Button(this);
        toggle.setText(R.string.ux_advanced);
        palette.button(toggle, 3);
        content.addView(toggle);
        content.addView(advanced);
        toggle.setOnClickListener(v -> {
            boolean open = advanced.getVisibility() != View.VISIBLE;
            advanced.setVisibility(open ? View.VISIBLE : View.GONE);
            toggle.setText(open ? R.string.ux_hide_advanced : R.string.ux_advanced);
            for (ReplyField row : regularRows) row.slot.setVisibility(open ? View.VISIBLE : View.GONE);
        });
        EditText ply = triggerField(advanced, R.string.ux_ply_title, R.string.ux_ply_help);
        EditText tier = triggerField(advanced, R.string.ux_tier_title, R.string.ux_tier_help);
        Dialogue.Trigger trigger = pack.triggers().get(value.id);
        if (trigger == null && fresh) trigger = defaultTrigger;
        if (trigger != null) {
            if (trigger.plyLimit != null) ply.setText(String.valueOf(trigger.plyLimit));
            if (trigger.tier != null) tier.setText(String.valueOf(trigger.tier));
        }
        explanation(advanced, R.string.ux_slot_help);
        explanation(advanced, R.string.ux_alternate_help);
        List<ReplyField> alternateRows = replyGroup(advanced, alternate, true, advanced,
                draft == null ? null : draft.subList(split, draft.size()));
        if (draft != null) {
            ply.setText(draft.get(2));
            tier.setText(draft.get(3));
            if (Boolean.parseBoolean(draft.get(4))) toggle.performClick();
        }

        AlertDialog dialog =
                new AlertDialog.Builder(this)
                        .setTitle(R.string.edit_replies)
                        .setView(scroll)
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(R.string.save, null)
                        .create();
        if (!existing.isEmpty() || !alternate.isEmpty() || !fresh)
            dialog.setButton(
                    DialogInterface.BUTTON_NEUTRAL,
                    getString(R.string.delete_event),
                    (DialogInterface.OnClickListener) null);
        dialog.setOnShowListener(
                d -> {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                            .setOnClickListener(
                                    v -> {
                                        if (apply(value, regularRows, alternateRows, ply, tier)) dialog.dismiss();
                                    });
                    if (dialog.getButton(AlertDialog.BUTTON_NEUTRAL) != null)
                        dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
                                .setOnClickListener(
                                        v -> {
                                            new AlertDialog.Builder(this)
                                                    .setMessage(R.string.ux_remove_event_confirm)
                                                    .setNegativeButton(android.R.string.cancel, null)
                                                    .setPositiveButton(R.string.delete_event,
                                                            (confirm, which) -> {
                                                                if (remove(value)) dialog.dismiss();
                                                            }).show();
                                        });
                });
        replyDraft.watch(dialog, () -> {
            if (!dialog.isShowing()) return null;
            ArrayList<String> values = new ArrayList<>();
            values.add(value.side);
            values.add(value.id);
            values.add(ply.getText().toString());
            values.add(tier.getText().toString());
            values.add(Boolean.toString(advanced.getVisibility() == View.VISIBLE));
            values.add(Integer.toString(regularRows.size()));
            appendRows(values, regularRows);
            appendRows(values, alternateRows);
            return values;
        });
        dialog.show();
    }

    private static void appendRows(List<String> values, List<ReplyField> rows) {
        for (ReplyField row : rows) {
            values.add(row.slot.getText().toString());
            values.add(row.message.getText().toString());
        }
    }

    private EditText triggerField(LinearLayout parent, int label, int detail) {
        TextView title = text(14, false);
        title.setText(label);
        parent.addView(title);
        explanation(parent, detail);
        EditText view = new EditText(this);
        view.setHint(R.string.ux_optional);
        view.setSingleLine(true);
        view.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        palette.field(view);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(12);
        parent.addView(view, lp);
        return view;
    }

    private static final class ReplyField {
        final EditText slot, message;
        ReplyField(EditText slot, EditText message) {
            this.slot = slot;
            this.message = message;
        }
    }

    private List<ReplyField> replyGroup(LinearLayout parent, TreeMap<Integer, String> saved,
            boolean alternate, View advanced, List<String> draft) {
        LinearLayout box = column();
        parent.addView(box);
        List<ReplyField> fields = new ArrayList<>();
        if (draft == null) {
            for (Map.Entry<Integer, String> entry : saved.entrySet())
                addReply(box, fields, entry.getKey(), entry.getValue(), alternate);
            if (!alternate && fields.isEmpty()) addReply(box, fields, 1, "", false);
        } else {
            // Preserve row order, blanks and even temporarily invalid variant numbers.
            for (int i = 0; i < draft.size(); i += 2) {
                addReply(box, fields, 1, draft.get(i + 1), alternate);
                fields.get(fields.size() - 1).slot.setText(draft.get(i));
            }
        }

        Button more = new Button(this);
        more.setText(R.string.add_reply);
        palette.button(more, 0);
        parent.addView(more);
        more.setOnClickListener(v -> {
            if (fields.size() >= CustomBots.MAX_REPLIES) {
                Toast.makeText(this, getString(R.string.reply_limit, CustomBots.MAX_REPLIES),
                        Toast.LENGTH_SHORT).show();
                return;
            }
            java.util.Set<Integer> used = new java.util.HashSet<>();
            for (ReplyField field : fields) used.add(number(field.slot));
            int next = 1;
            while (used.contains(next)) next++;
            addReply(box, fields, next, "", alternate || advanced.getVisibility() == View.VISIBLE);
        });
        return fields;
    }

    private void addReply(LinearLayout box, List<ReplyField> fields, int variant, String message, boolean showSlot) {
        LinearLayout line = row(box);
        line.setGravity(Gravity.CENTER_VERTICAL);
        EditText slot = new EditText(this);
        slot.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        slot.setContentDescription(getString(R.string.reply_slot));
        slot.setText(String.valueOf(variant));
        slot.setVisibility(showSlot ? View.VISIBLE : View.GONE);
        palette.field(slot);
        line.addView(slot, new LinearLayout.LayoutParams(dp(54), -2));
        EditText reply = new EditText(this);
        reply.setHint(R.string.reply_hint);
        reply.setMinLines(2);
        reply.setGravity(Gravity.TOP | Gravity.START);
        reply.setText(message);
        palette.field(reply);
        line.addView(reply, new LinearLayout.LayoutParams(0, -2, 1));
        ReplyField field = new ReplyField(slot, reply);
        fields.add(field);
        Button remove = new Button(this);
        remove.setText("\u00d7");
        remove.setContentDescription(getString(R.string.reply_remove_line));
        palette.button(remove, 0);
        remove.setMinWidth(dp(40));
        line.addView(remove, new LinearLayout.LayoutParams(dp(42), dp(48)));
        remove.setOnClickListener(v -> {
            fields.remove(field);
            box.removeView(line);
        });
    }

    private boolean collect(Dialogue edited, Configured value, List<ReplyField> fields,
            boolean alternate) {
        java.util.Set<Integer> used = new java.util.HashSet<>();
        for (ReplyField field : fields) {
            String message = field.message.getText().toString().trim();
            if (message.isEmpty()) continue;
            Integer slot = number(field.slot);
            if (slot == null || slot < 1 || slot > 999 || !used.add(slot)) {
                field.slot.setError(getString(R.string.reply_slot_invalid));
                return false;
            }
            try {
                if (alternate) edited.setUnhingedLine(value.side, value.id, slot, message);
                else edited.setLine(value.side, value.id, slot, message);
            } catch (IllegalArgumentException ex) {
                field.message.setError(getString(R.string.reply_text_invalid));
                return false;
            }
        }
        return true;
    }

    private boolean apply(Configured value, List<ReplyField> regular, List<ReplyField> alternate,
            EditText ply, EditText tier) {
        Integer plyLimit = number(ply), tierValue = number(tier);
        if ((!ply.getText().toString().trim().isEmpty() && plyLimit == null)
                || (!tier.getText().toString().trim().isEmpty() && tierValue == null)) {
            Toast.makeText(this, R.string.trigger_invalid, Toast.LENGTH_SHORT).show();
            return false;
        }
        Dialogue edited = pack.copy();
        List<String> old = clearEventLines(edited, value);
        if (!collect(edited, value, regular, false) || !collect(edited, value, alternate, true))
            return false;
        for (String key : old) if (!edited.lines().containsKey(key)) edited.actions().remove(key);
        if (hasEvent(edited, value.id)) edited.setTrigger(value.id, plyLimit, tierValue);
        else edited.setTrigger(value.id, null, null);
        return commit(edited);
    }

    private List<String> clearEventLines(Dialogue edited, Configured value) {
        List<String> old = new ArrayList<>();
        for (String key : edited.lines().keySet()) {
            Configured parsed = parse(key);
            if (parsed != null && parsed.key().equals(value.key())) old.add(key);
        }
        for (String key : old) edited.remove(key);
        return old;
    }

    private boolean hasEvent(Dialogue edited, String id) {
        for (String key : edited.lines().keySet()) {
            Configured parsed = parse(key);
            if (parsed != null && id.equals(parsed.id)) return true;
        }
        return false;
    }

    private boolean remove(Configured value) {
        Dialogue edited = pack.copy();
        for (String key : clearEventLines(edited, value)) edited.actions().remove(key);
        if (!hasEvent(edited, value.id)) edited.setTrigger(value.id, null, null);
        return commit(edited);
    }

    private boolean commit(Dialogue edited) {
        if (edited.isEmpty()) {
            Toast.makeText(this, R.string.replies_required, Toast.LENGTH_SHORT).show();
            return false;
        }
        bot.packs.put(locale, edited);
        try {
            CustomBots.save(this, bot);
        } catch (IOException ex) {
            bot.packs.put(locale, pack);
            Toast.makeText(this, R.string.bot_save_failed, Toast.LENGTH_SHORT).show();
            return false;
        }
        pack = edited;
        reload();
        return true;
    }

    private Integer number(EditText field) {
        String value = field.getText().toString().trim();
        if (value.isEmpty()) return null;
        try {
            int parsed = Integer.parseInt(value);
            return parsed < 0 ? null : parsed;
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
