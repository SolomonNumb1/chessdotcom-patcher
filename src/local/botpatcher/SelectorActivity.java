package local.botpatcher;

import local.botpatcher.preview.R;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.view.Gravity;
import android.view.inputmethod.InputMethodManager;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.IOException;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.Collator;
import java.util.*;

public final class SelectorActivity extends Activity {
    private static final int SAVE = 11, PICK_AVATAR = 12, IMPORT_BOT = 13, PICK_XAPK = 14, EXPORT_XAPK = 15, INSTALL_ACCESS = 16;
    private static final String PROJECT_REPOSITORY = "https://github.com/SolomonNumb1/chessdotcom-patcher";
    private static final long VERSION = Compatibility.VERSION;
    private SharedPreferences prefs;
    private final Set<String> onLocal = new HashSet<>(), onRu = new HashSet<>();
    private List<Catalogs.Item> local = new ArrayList<>(),
            ru = new ArrayList<>(),
            visible = new ArrayList<>();
    private List<CustomBots.Bot> custom = new ArrayList<>();
    private Locale lang;
    private Palette palette;
    private static final int NONE = 0, RU = 1, LOCAL = 2, MINE = 3;
    private int expanded = NONE;
    private boolean suppressSearch, building;
    private Uri sourceXapk;
    private final ExportFlow.Listener exportState = (res, inProgress) -> {
        building = inProgress;
        showState(res);
        refreshCount();
        if(res==R.string.patch_ready) showPrepared();
    };
    private final Map<String, Bitmap> images = new HashMap<>();
    private final Set<String> missingArt = new HashSet<>();
    private final ArrayList<Row> rows = new ArrayList<>();
    private Bitmap pendingAvatar;
    private Avatar avatarPreview;

    private static final class Row {
        final int type, section;
        final Catalogs.Item bot;
        final CustomBots.Bot mine;

        Row(int t, int s, Catalogs.Item i) {
            type = t;
            section = s;
            bot = i;
            mine = null;
        }

        Row(int t, int s, CustomBots.Bot b) {
            type = t;
            section = s;
            bot = null;
            mine = b;
        }
    }

    private LinearLayout searchTools;
    private TextView[] counters = new TextView[4];
    private ListView list;
    private BaseAdapter adapter;
    private TextView state;
    private final List<Catalogs.Item> bundledLocal = new ArrayList<>();
    private final Set<String> readyLocal = new HashSet<>(), readyRu = new HashSet<>();
    private Button save;
    private boolean embeddedResources;
    private EditText search;
    private String pendingDocument;

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        palette = new Palette(this);
        lang = getResources().getConfiguration().getLocales().get(0);
        try (InputStream ignored = getAssets().open("patch-payload.zip")) {
            embeddedResources = true;
        } catch (IOException ignored) {}
        prefs = getSharedPreferences("selector", MODE_PRIVATE);
        onLocal.addAll(prefs.getStringSet("onLocal", Collections.emptySet()));
        onRu.addAll(prefs.getStringSet("onRu", Collections.emptySet()));
        if (b != null) {
            expanded = b.getInt("section", NONE);
            pendingDocument = b.getString("pending");
            String picked=b.getString("sourceXapk");
            if(picked!=null) sourceXapk=Uri.parse(picked);
        }
        try {
            bundledLocal.addAll(
                    Catalogs.parse(Catalogs.read(getAssets().open("local.json")), "local"));
            for (Catalogs.Item i : bundledLocal)
                if (i.supports(VERSION)) readyLocal.add(i.id);
            for (Catalogs.Item i :
                    Catalogs.parse(
                            Catalogs.read(getAssets().open("translations.json")), "translations"))
                readyRu.add(i.id);
        } catch (Exception ignored) {
        }
        try {
            local = Catalogs.parse(Catalogs.read(getAssets().open("local.json")), "local");
            ru = Catalogs.parse(Catalogs.read(getAssets().open("translations.json")), "translations");
        } catch (Exception ignored) {}
        linkCatalogs();
        custom = CustomBots.list(this);
        LinearLayout root = column();
        root.setPadding(dp(18), dp(10), dp(18), dp(8));
        root.setBackgroundColor(palette.surface);
        PatcherChrome.add(this,root,palette,false,
                () -> startActivity(new Intent(this,MyCoachesActivity.class)), this::projectMenu);
        LinearLayout.LayoutParams more = new LinearLayout.LayoutParams(-1, -2);
        more.topMargin = dp(12);
        searchTools = column();
        root.addView(searchTools, more);
        search = new EditText(this);
        search.setSingleLine(true);
        search.setId(View.generateViewId());
        search.setHint(R.string.search);
        palette.field(search);
        searchTools.addView(search, new LinearLayout.LayoutParams(-1, dp(50)));
        search.addTextChangedListener(
                new TextWatcher() {
                    public void beforeTextChanged(CharSequence s, int a, int c, int f) {}

                    public void onTextChanged(CharSequence s, int a, int before, int count) {
                        if (!suppressSearch) {
                            refresh();
                            jump(expanded);
                        }
                    }

                    public void afterTextChanged(Editable s) {}
                });
        LinearLayout controls = row(searchTools);
        button(controls, R.string.select_all).setOnClickListener(v -> bulk(true));
        button(controls, R.string.clear).setOnClickListener(v -> bulk(false));
        list = new ListView(this);
        list.setDivider(new ColorDrawable(Color.TRANSPARENT));
        list.setDividerHeight(dp(4));
        list.setItemsCanFocus(true);
        list.setSelector(new ColorDrawable(Color.TRANSPARENT));
        list.setPadding(0, dp(5), 0, dp(4));
        list.setClipToPadding(false);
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

                    public int getViewTypeCount() {
                        return 5;
                    }

                    public int getItemViewType(int i) {
                        return rows.get(i).type;
                    }

                    public boolean isEnabled(int i) {
                        return false;
                    }

                    public boolean areAllItemsEnabled() {
                        return false;
                    }

                    public View getView(int i, View reuse, ViewGroup parent) {
                        Row row = rows.get(i);
                        if (row.type == 0) return sectionView(row.section, reuse);
                        if (row.type == 1) return botView(row.section, row.bot, reuse);
                        if (row.type == 3) return customView(row.mine, reuse);
                        if (row.type == 4) return customActions();
                        TextView empty =
                                reuse instanceof TextView
                                        ? (TextView) reuse
                                        : new TextView(SelectorActivity.this);
                        empty.setText(
                                row.section == MINE
                                        ? R.string.no_custom_bots
                                        : R.string.no_results);
                        empty.setPadding(dp(18), dp(10), dp(12), dp(12));
                        palette.text(empty, true);
                        return empty;
                    }
                };
        list.setAdapter(adapter);
        state=label(root,"");
        state.setVisibility(View.GONE);
        state.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        if(!embeddedResources) showState(R.string.pack_preview);
        save = new Button(this);
        save.setText(R.string.patcher_apply);
        palette.button(save, 1);
        root.addView(save,new LinearLayout.LayoutParams(-1,dp(54)));
        save.setOnClickListener(v -> {
            if (!embeddedResources || building) return;
            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .setType("*/*").addCategory(Intent.CATEGORY_OPENABLE), PICK_XAPK);
        });
        setContentView(root);
        palette.window();
        refresh();
    }

    private void showState(int res) {
        state.setText(res);
        state.setVisibility(View.VISIBLE);
    }

    private View customActions() {
        LinearLayout actions=new LinearLayout(this);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        actions.setPadding(dp(6),0,dp(6),0);
        button(actions,R.string.create_bot).setOnClickListener(v->createBot());
        button(actions,R.string.bot_transfer_import).setOnClickListener(v->
                startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                        .setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),IMPORT_BOT));
        return actions;
    }

    private void projectMenu() {
        new AlertDialog.Builder(this).setTitle(R.string.patcher_project)
                .setItems(new CharSequence[]{getString(R.string.sources),getString(R.string.patcher_export_profile)},(d,n)->{
                    if(n==0) openRepository(); else exportProfile();
                }).show();
    }

    private int dp(int px) {
        return Math.round(px * getResources().getDisplayMetrics().density);
    }

    private LinearLayout column() {
        LinearLayout a = new LinearLayout(this);
        a.setOrientation(LinearLayout.VERTICAL);
        return a;
    }

    private LinearLayout row(LinearLayout root) {
        LinearLayout a = new LinearLayout(this);
        a.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(a, new LinearLayout.LayoutParams(-1, -2));
        return a;
    }

    private Button button(LinearLayout row, int str) {
        Button b = new Button(this);
        b.setText(str);
        palette.button(b, 0);
        LinearLayout.LayoutParams s = new LinearLayout.LayoutParams(0, -2, 1);
        s.setMargins(dp(2), dp(2), dp(2), dp(2));
        row.addView(b, s);
        return b;
    }

    private TextView label(LinearLayout box, String text) {
        TextView v = new TextView(this);
        v.setText(text);
        palette.text(v, true);
        v.setPadding(0, dp(3), 0, dp(3));
        box.addView(v);
        return v;
    }

    private void linkCatalogs() {
        Map<String, Catalogs.Item> restored = new LinkedHashMap<>();
        for (Catalogs.Item i : local) restored.put(i.id, i);
        for (Catalogs.Item i : bundledLocal) restored.put(i.id, i);
        local = new ArrayList<>(restored.values());

        Map<String, Catalogs.Item> translated = new LinkedHashMap<>();
        for (Catalogs.Item i : ru) translated.put(i.id, i);
        for (Catalogs.Item i : bundledLocal) translated.put(i.id, i);
        ru = new ArrayList<>(translated.values());

        for (String id : onRu)
            if (readyLocal.contains(id)) onLocal.add(id);
    }

    private void choose(Catalogs.Item item, int section, boolean enabled) {
        BotChoices.change(onLocal, onRu, item.id, section == RU,
                readyLocal.contains(item.id), enabled);
    }

    private void persist() {
        prefs.edit()
                .putStringSet("onLocal", new HashSet<>(onLocal))
                .putStringSet("onRu", new HashSet<>(onRu))
                .apply();
    }

    private boolean isReady(Catalogs.Item i, boolean text) {
        return (readyLocal.contains(i.id) || text && readyRu.contains(i.id)) && i.supports(VERSION);
    }

    private Set<String> compatible(List<Catalogs.Item> items, Set<String> chosen) {
        Set<String> output = new HashSet<>();
        for (Catalogs.Item i : items)
            if (chosen.contains(i.id) && isReady(i, items == ru)) output.add(i.id);
        return output;
    }

    private int enabledCount() {
        int count = 0;
        for (CustomBots.Bot bot : custom) if (bot.enabled) count++;
        return count;
    }

    private boolean sameCustom(List<CustomBots.Bot> fresh) {
        if (fresh.size() != custom.size()) return false;
        for (int i = 0; i < fresh.size(); i++) {
            CustomBots.Bot a = fresh.get(i), b = custom.get(i);
            if (!a.slug.equals(b.slug)
                    || !a.name().equals(b.name())
                    || a.rating != b.rating
                    || a.enabled != b.enabled) return false;
        }
        return true;
    }

    private void refreshCount() {
        Set<String> a = compatible(local, onLocal), b = compatible(ru, onRu);
        boolean canSave =
                embeddedResources
                        && !building;
        save.setEnabled(canSave);
        palette.button(save, canSave ? 1 : 3);
        if (counters[LOCAL] != null)
            counters[LOCAL].setText(getString(R.string.section_count, a.size(), local.size()));
        if (counters[RU] != null)
            counters[RU].setText(getString(R.string.section_count, b.size(), ru.size()));
        if (counters[MINE] != null)
            counters[MINE].setText(
                    getString(R.string.custom_count, enabledCount(), custom.size()));
    }

    private void refresh() {
        String q = search.getText().toString().trim().toLowerCase(Locale.ROOT);
        visible = new ArrayList<>();
        if (expanded == RU || expanded == LOCAL)
            for (Catalogs.Item i : (expanded == RU ? ru : local))
                if (q.isEmpty()
                        || i.id.toLowerCase(Locale.ROOT).contains(q)
                        || i.en.toLowerCase(Locale.ROOT).contains(q)
                        || i.ru.toLowerCase(Locale.ROOT).contains(q)) visible.add(i);
        Collator sorter = Collator.getInstance(lang);
        visible.sort((a, b) -> sorter.compare(a.title(lang), b.title(lang)));
        searchTools.setVisibility(
                expanded == NONE || expanded == MINE ? View.GONE : View.VISIBLE);
        rows.clear();
        for (int section : new int[] {RU, LOCAL, MINE}) {
            rows.add(new Row(0, section, (Catalogs.Item) null));
            if (section != expanded) continue;
            if (section == MINE) {
                rows.add(new Row(4, section, (Catalogs.Item) null));
                if (custom.isEmpty()) rows.add(new Row(2, section, (Catalogs.Item) null));
                else for (CustomBots.Bot bot : custom) rows.add(new Row(3, section, bot));
                continue;
            }
            if (visible.isEmpty()) rows.add(new Row(2, section, (Catalogs.Item) null));
            else for (Catalogs.Item i : visible) rows.add(new Row(1, section, i));
        }
        adapter.notifyDataSetChanged();
        refreshCount();
    }

    private void jump(int section) {
        if (section == NONE) {
            list.setSelection(0);
            return;
        }
        for (int i = 0; i < rows.size(); i++)
            if (rows.get(i).type == 0 && rows.get(i).section == section) {
                list.setSelection(i);
                return;
            }
    }

    private void toggle(int section) {
        expanded = expanded == section ? NONE : section;
        suppressSearch = true;
        search.setText("");
        search.clearFocus();
        suppressSearch = false;
        InputMethodManager keyboard = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (keyboard != null) keyboard.hideSoftInputFromWindow(search.getWindowToken(), 0);
        refresh();
        jump(expanded);
    }

    @Override
    public void onBackPressed() {
        if (expanded != NONE) {
            toggle(expanded);
            return;
        }
        super.onBackPressed();
    }

    private void bulk(boolean select) {
        for (Catalogs.Item i : visible)
            if (isReady(i, expanded == RU)) choose(i, expanded, select);
        persist();
        refreshCount();
        adapter.notifyDataSetChanged();
    }

    private Bitmap photo(String id) {
        if (id == null || missingArt.contains(id)) return null;
        if (images.containsKey(id)) return images.get(id);
        try (InputStream f = getAssets().open("avatars/" + id + ".png")) {
            Bitmap b = BitmapFactory.decodeStream(f);
            if (b != null) {
                images.put(id, b);
                return b;
            }
        } catch (Exception ignored) {
        }
        missingArt.add(id);
        return null;
    }

    private String initials(String title) {
        String[] parts = title.trim().split("[ ]+");
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < parts.length && i < 2; i++)
            if (!parts[i].isEmpty()) out.appendCodePoint(parts[i].codePointAt(0));
        return out.toString().toUpperCase(lang);
    }

    private android.graphics.drawable.Drawable background(int color, int radius) {
        GradientDrawable fill = new GradientDrawable();
        fill.setColor(color);
        fill.setCornerRadius(dp(radius));
        return new RippleDrawable(
                ColorStateList.valueOf((palette.primary & 0x00ffffff) | 0x20000000), fill, null);
    }

    private TextView text(int size, boolean secondary) {
        TextView t = new TextView(this);
        t.setTextSize(size);
        palette.text(t, secondary);
        return t;
    }

    private View sectionView(int sec, View recycle) {
        final boolean open = expanded == sec;
        List<Catalogs.Item> data = sec == RU ? ru : sec == LOCAL ? local : null;
        Set<String> chosen = sec == RU ? onRu : sec == LOCAL ? onLocal : null;
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(14), dp(13), dp(14), dp(13));
        card.setMinimumHeight(dp(74));
        card.setBackground(background(open ? palette.active : palette.surfaceVariant, 24));
        String title =
                getString(
                        sec == RU
                                ? R.string.translation_tab
                                : sec == LOCAL ? R.string.local_tab : R.string.custom_tab);
        Bitmap art = null;
        if (data != null) {
            for (Catalogs.Item i : data)
                if (chosen.contains(i.id) && (art = photo(i.id)) != null) break;
            if (art == null) for (Catalogs.Item i : data) if ((art = photo(i.id)) != null) break;
        } else if (!custom.isEmpty()) {
            art = custom.get(0).art;
        }
        Avatar circle = new Avatar(this, palette);
        circle.setArt(art, initials(title));
        card.addView(circle, new LinearLayout.LayoutParams(dp(46), dp(46)));
        LinearLayout labels = column();
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.setMarginStart(dp(14));
        card.addView(labels, lp);
        TextView name = text(17, false);
        name.setTypeface(Typeface.create("sans-serif-medium", 0));
        name.setText(title);
        labels.addView(name);
        TextView countView = text(13, true);
        countView.setText(
                data == null
                        ? getString(R.string.custom_count, enabledCount(), custom.size())
                        : getString(
                                R.string.section_count,
                                compatible(data, chosen).size(),
                                data.size()));
        labels.addView(countView);
        counters[sec] = countView;
        card.addView(
                new Chevron(this, palette.secondaryText, open),
                new LinearLayout.LayoutParams(dp(28), dp(28)));
        card.setFocusable(true);
        card.setClickable(true);
        card.setContentDescription(
                getString(open ? R.string.section_expanded : R.string.section_collapsed, title));
        card.setOnClickListener(v -> toggle(sec));
        return card;
    }

    private final class BotRow extends LinearLayout {
        final Avatar avatar;
        final TextView label;
        final CheckBox check;

        BotRow() {
            super(SelectorActivity.this);
            setGravity(Gravity.CENTER_VERTICAL);
            setMinimumHeight(dp(54));
            setPadding(dp(19), 0, dp(12), 0);
            avatar = new Avatar(SelectorActivity.this, palette);
            addView(avatar, new LinearLayout.LayoutParams(dp(38), dp(38)));
            label = text(16, false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            lp.setMarginStart(dp(14));
            addView(label, lp);
            label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            check = new CheckBox(SelectorActivity.this);
            palette.check(check);
            check.setMinWidth(dp(46));
            addView(check, new LinearLayout.LayoutParams(dp(46), dp(48)));
        }
    }

    private View botView(int sec, Catalogs.Item item, View recycle) {
        BotRow row = recycle instanceof BotRow ? (BotRow) recycle : new BotRow();
        Set<String> choices = sec == RU ? onRu : onLocal;
        String title = item.title(lang);
        boolean ready = isReady(item, sec == RU);
        row.check.setOnCheckedChangeListener(null);
        row.avatar.setArt(photo(item.id), initials(title));
        row.label.setText(ready ? title : getString(R.string.catalog_only, title));
        row.check.setContentDescription(row.label.getText());
        row.check.setEnabled(ready);
        row.check.setChecked(choices.contains(item.id));
        row.setBackground(
                background(choices.contains(item.id) ? palette.active : Color.TRANSPARENT, 16));
        row.setOnClickListener(ready ? v -> row.check.toggle() : null);
        row.check.setOnCheckedChangeListener(
                (btn, on) -> {
                    choose(item, sec, on);
                    row.setBackground(background(on ? palette.active : Color.TRANSPARENT, 16));
                    persist();
                    refreshCount();
                });
        return row;
    }

    private final class CustomRow extends LinearLayout {
        final Avatar avatar;
        final TextView label, note;
        final Button more;
        final CheckBox check;

        CustomRow() {
            super(SelectorActivity.this);
            setGravity(Gravity.CENTER_VERTICAL);
            setMinimumHeight(dp(58));
            setPadding(dp(19), 0, dp(6), 0);
            avatar = new Avatar(SelectorActivity.this, palette);
            addView(avatar, new LinearLayout.LayoutParams(dp(42), dp(42)));
            LinearLayout labels = column();
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            lp.setMarginStart(dp(14));
            addView(labels, lp);
            label = text(16, false);
            labels.addView(label);
            note = text(13, true);
            labels.addView(note);
            more = new Button(SelectorActivity.this);
            more.setText("\u22ee");
            more.setTextSize(20);
            palette.button(more,0);
            more.setMinWidth(dp(46));
            more.setMinimumWidth(dp(46));
            addView(more,new LinearLayout.LayoutParams(dp(46),dp(48)));
            check = new CheckBox(SelectorActivity.this);
            palette.check(check);
            check.setMinWidth(dp(42));
            addView(check, new LinearLayout.LayoutParams(dp(42), dp(48)));
        }
    }

    private View customView(CustomBots.Bot bot, View recycle) {
        CustomRow row = recycle instanceof CustomRow ? (CustomRow) recycle : new CustomRow();
        row.avatar.setArt(bot.art, initials(bot.name()));
        row.label.setText(bot.name());
        row.note.setText(getString(R.string.bot_rating, bot.rating));
        row.setBackground(background(palette.surfaceVariant,16));
        row.setOnClickListener(v->openEditor(bot));
        row.setFocusable(true);
        row.setContentDescription(getString(R.string.edit_bot,bot.name()));
        row.more.setContentDescription(getString(R.string.patcher_bot_actions,bot.name()));
        row.more.setOnClickListener(v->{
            PopupMenu popup=new PopupMenu(this,v);
            popup.getMenu().add(0,1,0,getString(R.string.edit_bot,bot.name()));
            popup.getMenu().add(0,2,1,getString(R.string.delete_bot,bot.name()));
            popup.setOnMenuItemClickListener(it->{
                if(it.getItemId()==1)openEditor(bot); else confirmDelete(bot);
                return true;
            });
            popup.show();
        });
        row.check.setOnCheckedChangeListener(null);
        row.check.setContentDescription(getString(R.string.include_bot, bot.name()));
        row.check.setChecked(bot.enabled);
        row.check.setOnCheckedChangeListener(
                (btn, on) -> {
                    bot.enabled = on;
                    try {
                        CustomBots.save(this, bot);
                    } catch (IOException ignored) {
                    }
                    refreshCount();
                });
        return row;
    }

    private void openEditor(CustomBots.Bot bot) {
        startActivity(
                new Intent(this, BotEditorActivity.class).putExtra(BotEditorActivity.EXTRA_SLUG, bot.slug));
    }

    private EditText botField(LinearLayout form, int hint, int type, int lines) {
        EditText field = new EditText(this);
        field.setHint(hint);
        field.setInputType(type);
        if (lines > 1) {
            field.setMinLines(lines);
            field.setGravity(Gravity.TOP | Gravity.START);
        } else {
            field.setSingleLine(true);
        }
        palette.field(field);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(6);
        form.addView(field, lp);
        return field;
    }

    private void importBot(android.net.Uri uri) {
        android.content.Context context = getApplicationContext();
        AlertDialog progress = new AlertDialog.Builder(this).setMessage(R.string.bot_transfer_importing)
                .setCancelable(false).create();
        progress.show();
        new Thread(() -> {
            try {
                CustomBots.Bot imported;
                try (InputStream input = context.getContentResolver().openInputStream(uri)) {
                    imported = CustomBots.importBot(context, input);
                }
                List<CustomBots.Bot> latest = CustomBots.list(context);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    progress.dismiss();
                    custom = latest;
                    expanded = MINE;
                    suppressSearch = true;
                    search.setText("");
                    search.clearFocus();
                    suppressSearch = false;
                    refresh();
                    jump(MINE);
                    Toast.makeText(this, getString(R.string.bot_transfer_imported, imported.name()),
                            Toast.LENGTH_LONG).show();
                });
            } catch (Exception ex) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    progress.dismiss();
                    new AlertDialog.Builder(this).setTitle(R.string.bot_transfer_import_failed)
                            .setMessage(R.string.bot_transfer_import_failed_help)
                            .setPositiveButton(android.R.string.ok, null).show();
                });
            }
        }, "import-custom-bot").start();
    }

    private void createBot() {
        LinearLayout form = column();
        form.setPadding(dp(20), dp(4), dp(20), dp(4));
        EditText name =
                botField(
                        form,
                        R.string.bot_name,
                        android.text.InputType.TYPE_CLASS_TEXT
                                | android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS,
                        1);
        EditText rating =
                botField(
                        form,
                        R.string.bot_rating_label,
                        android.text.InputType.TYPE_CLASS_NUMBER,
                        1);
        rating.setText(String.valueOf(CustomBots.DEFAULT_RATING));
        LinearLayout art = new LinearLayout(this);
        art.setOrientation(LinearLayout.HORIZONTAL);
        art.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams artParams = new LinearLayout.LayoutParams(-1, -2);
        artParams.topMargin = dp(10);
        form.addView(art, artParams);
        Avatar preview = new Avatar(this, palette);
        preview.setArt(CustomBots.placeholder("?"), "?");
        art.addView(preview, new LinearLayout.LayoutParams(dp(56), dp(56)));
        Button photo = new Button(this);
        photo.setText(R.string.bot_avatar);
        palette.button(photo, 0);
        LinearLayout.LayoutParams photoParams = new LinearLayout.LayoutParams(0, -2, 1);
        photoParams.setMarginStart(dp(12));
        art.addView(photo, photoParams);
        photo.setOnClickListener(v -> pickAvatar());
        avatarPreview = preview;
        pendingAvatar = null;

        AlertDialog dialog =
                new AlertDialog.Builder(this)
                        .setTitle(R.string.create_bot)
                        .setView(form)
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(R.string.create, null)
                        .create();
        dialog.setOnDismissListener(
                d -> {
                    avatarPreview = null;
                    pendingAvatar = null;
                });
        dialog.setOnShowListener(
                d ->
                        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                                .setOnClickListener(
                                        v -> {
                                            int level;
                                            try {
                                                level =
                                                        Integer.parseInt(
                                                                rating.getText()
                                                                        .toString()
                                                                        .trim());
                                            } catch (RuntimeException bad) {
                                                level = 0;
                                            }
                                            try {
                                                CustomBots.Bot bot =
                                                        CustomBots.create(
                                                                this,
                                                                name.getText().toString(),
                                                                level,
                                                                null,
                                                                null,
                                                                pendingAvatar);
                                                custom = CustomBots.list(this);
                                                dialog.dismiss();
                                                expanded = MINE;
                                                suppressSearch = true;
                                                search.setText("");
                                                search.clearFocus();
                                                suppressSearch = false;
                                                refresh();
                                                jump(MINE);
                                                Toast.makeText(
                                                                this,
                                                                getString(
                                                                        R.string.bot_created,
                                                                        bot.name()),
                                                                Toast.LENGTH_SHORT)
                                                        .show();
                                            } catch (Exception ex) {
                                                Toast.makeText(
                                                                this,
                                                                R.string.bot_invalid,
                                                                Toast.LENGTH_SHORT)
                                                        .show();
                                            }
                                        }));
        dialog.show();
    }

    private void confirmDelete(CustomBots.Bot bot) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_bot_title)
                .setMessage(getString(R.string.delete_bot_detail, bot.name()))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(
                        R.string.delete,
                        (d, w) -> {
                            try {
                                CustomBots.delete(this, bot.slug);
                            } catch (IOException ignored) {
                            }
                            custom = CustomBots.list(this);
                            refresh();
                        })
                .show();
    }

    private void pickAvatar() {
        Intent pick =
                new Intent(Intent.ACTION_OPEN_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("image/*");
        try {
            startActivityForResult(pick, PICK_AVATAR);
        } catch (Exception ex) {
            Toast.makeText(this, R.string.bot_avatar_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private Bitmap loadAvatar(Uri uri) {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) return null;
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            for (int n; (n = in.read(buffer)) != -1; ) {
                if (n == 0 || bytes.size() > 16 * 1024 * 1024 - n)
                    throw new IOException("size");
                bytes.write(buffer, 0, n);
            }
            byte[] data = bytes.toByteArray();
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(data, 0, data.length, bounds);
            int sample = 1;
            while (bounds.outWidth / (sample * 2) >= CustomBots.SIZE
                    && bounds.outHeight / (sample * 2) >= CustomBots.SIZE) sample *= 2;
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = sample;
            return BitmapFactory.decodeByteArray(data, 0, data.length, options);
        } catch (Exception | OutOfMemoryError ex) {
            return null;
        }
    }

    private void openRepository() {
        Intent link = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(PROJECT_REPOSITORY));
        try {
            startActivity(link);
        } catch (android.content.ActivityNotFoundException e) {
            Toast.makeText(this, PROJECT_REPOSITORY, Toast.LENGTH_LONG).show();
        }
    }

    private void outputOptions() {
        new AlertDialog.Builder(this).setTitle(R.string.local_xapk_action_title)
                .setItems(new CharSequence[]{getString(R.string.install),getString(R.string.local_xapk_save)},(d,index)->{
                    if(index==0) startLocalInstall();
                    else {
                        Uri selected=sourceXapk;
                        sourceXapk=null;
                        if(selected!=null) ExportFlow.start(this,selected,true,compatible(local,onLocal),compatible(ru,onRu));
                    }
                }).setOnCancelListener(d->sourceXapk=null).show();
    }

    private AlertDialog partialDialog;
    private void showPrepared() {
        if(isFinishing() || isDestroyed() || !ExportFlow.ready() || partialDialog!=null) return;
        String warning=ExportFlow.warning(this);
        if(warning==null) { proceedPrepared(); return; }
        partialDialog=new AlertDialog.Builder(this).setTitle(R.string.patch_partial_title)
                .setMessage(warning)
                .setPositiveButton(ExportFlow.forExport()?R.string.local_xapk_save:R.string.install,
                        (d,w)->proceedPrepared())
                .setNegativeButton(android.R.string.cancel,(d,w)->ExportFlow.cancel(false))
                .setOnCancelListener(d->ExportFlow.cancel(false))
                .setOnDismissListener(d->partialDialog=null).show();
    }
    private void proceedPrepared() {
        if(!ExportFlow.ready()) return;
        ExportFlow.approve(this);
        if(!ExportFlow.forExport()) return;
        Intent target=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE);
        target.setType("application/x-xapk");
        target.putExtra(Intent.EXTRA_TITLE,"ChessCom-patched.xapk");
        try { startActivityForResult(target,EXPORT_XAPK); }
        catch(RuntimeException e) { ExportFlow.cancel(true); }
    }

    private void startLocalInstall() {
        if(sourceXapk==null) return;
        if(!getPackageManager().canRequestPackageInstalls()) {
            new AlertDialog.Builder(this).setTitle(R.string.enable_installs)
                    .setMessage(R.string.local_xapk_install_access)
                    .setNegativeButton(android.R.string.cancel,(d,w)->sourceXapk=null)
                    .setPositiveButton(android.R.string.ok,(d,w)->{
                        Intent settings=new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:"+getPackageName()));
                        try { startActivityForResult(settings,INSTALL_ACCESS); }
                        catch(RuntimeException e) { showState(R.string.install_failed); }
                    }).show();
            return;
        }
        Uri selected=sourceXapk;
        sourceXapk=null;
        ExportFlow.start(this,selected,false,compatible(local,onLocal),compatible(ru,onRu));
    }

    private void exportProfile() {
        try {
            pendingDocument =
                    Catalogs.export(VERSION, compatible(local, onLocal), compatible(ru, onRu))
                                    .toString(2)
                            + "\n";
            Intent i =
                    new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("application/json");
            i.putExtra(Intent.EXTRA_TITLE, "chesscom-patch-profile-" + VERSION + ".json");
            startActivityForResult(i, SAVE);
        } catch (Exception ex) {
            showState(R.string.profile_failed);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_XAPK) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null
                    && embeddedResources && !building) {
                sourceXapk=data.getData();
                outputOptions();
            }
            return;
        }
        if (requestCode == INSTALL_ACCESS) {
            if(getPackageManager().canRequestPackageInstalls()) startLocalInstall();
            else { sourceXapk=null; showState(R.string.install_cancelled); }
            return;
        }
        if (requestCode == EXPORT_XAPK) {
            ExportFlow.save(this,resultCode==RESULT_OK && data!=null?data.getData():null);
            return;
        }
        if (requestCode == IMPORT_BOT) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null)
                importBot(data.getData());
            return;
        }
        if (requestCode == PICK_AVATAR) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                Bitmap art = loadAvatar(data.getData());
                if (art == null) {
                    Toast.makeText(this, R.string.bot_avatar_failed, Toast.LENGTH_SHORT).show();
                } else {
                    pendingAvatar = art;
                    if (avatarPreview != null) avatarPreview.setArt(art, "?");
                }
            }
            return;
        }
        if (requestCode != SAVE) return;
        if (resultCode == RESULT_OK
                && data != null
                && data.getData() != null
                && pendingDocument != null) {
            try (OutputStream output =
                    getContentResolver().openOutputStream(data.getData(), "wt")) {
                if (output == null) throw new IllegalStateException();
                output.write(pendingDocument.getBytes(StandardCharsets.UTF_8));
                showState(R.string.profile_saved);
            } catch (Exception ex) {
                showState(R.string.profile_failed);
            }
        }
        pendingDocument = null;
    }

    @Override protected void onStart() {
        super.onStart();
        ExportFlow.observe(this,exportState);
    }
    @Override protected void onStop() {
        ExportFlow.forget(exportState);
        if(partialDialog!=null) { partialDialog.dismiss(); partialDialog=null; }
        if(isFinishing() && ExportFlow.ready()) ExportFlow.cancel(false);
        super.onStop();
    }
    @Override protected void onResume() {
        super.onResume();
        if (!building) {
            custom=CustomBots.list(this);
            refresh();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putInt("section", expanded);
        b.putString("pending", pendingDocument);
        if(sourceXapk!=null) b.putString("sourceXapk",sourceXapk.toString());
    }
}
