package local.botpatcher;

import local.botpatcher.preview.R;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.inputmethod.InputMethodManager;
import java.io.InputStream;
import java.io.IOException;
import android.os.Build;
import android.os.PatternMatcher;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.io.OutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.text.Collator;
import java.util.*;

public final class SelectorActivity extends Activity {
    private static final int SAVE = 11;
    private static final long VERSION = Compatibility.VERSION;
    private SharedPreferences prefs;
    private final Set<String> onLocal = new HashSet<>(), onRu = new HashSet<>();
    private List<Catalogs.Item> local = new ArrayList<>(),
            ru = new ArrayList<>(),
            visible = new ArrayList<>();
    private Locale lang;
    private Palette palette;
    private long build = -1;
    private Compatibility.Status compatibility = Compatibility.Status.NOT_INSTALLED;
    private boolean versionReceiverRegistered;
    private final BroadcastReceiver packageChanges =
            new BroadcastReceiver() {
                @Override
                public void onReceive(Context c, Intent i) {
                    if (i.getData() != null
                            && Compatibility.PKG.equals(i.getData().getSchemeSpecificPart()))
                        checkInstalled();
                }
            };
    private static final int NONE = 0, RU = 1, LOCAL = 2;
    private int expanded = NONE;
    private boolean busy, suppressSearch, building;
    private InstallFlow installer;
    private final SharedPreferences.OnSharedPreferenceChangeListener installListener =
            (prefs, key) -> {
                if ("status".equals(key) && installer != null) installer.showResult();
            };
    private final Map<String, Bitmap> images = new HashMap<>();
    private final Set<String> missingArt = new HashSet<>();
    private final ArrayList<Row> rows = new ArrayList<>();

    private static final class Row {
        final int type, section;
        final Catalogs.Item bot;

        Row(int t, int s, Catalogs.Item i) {
            type = t;
            section = s;
            bot = i;
        }
    }

    private LinearLayout searchTools;
    private TextView[] counters = new TextView[3];
    private ListView list;
    private BaseAdapter adapter;
    private TextView count, state, installed, versionStatus;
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
        boolean cache = false;
        try {
            String a = prefs.getString("cacheLocal", null), c = prefs.getString("cacheRu", null);
            if (a != null && c != null) {
                local = Catalogs.parse(a, "local");
                ru = Catalogs.parse(c, "translations");
                cache = true;
            }
        } catch (Exception ignored) {
        }
        if (!cache) {
            try {
                local = Catalogs.parse(Catalogs.read(getAssets().open("local.json")), "local");
                ru =
                        Catalogs.parse(
                                Catalogs.read(getAssets().open("translations.json")),
                                "translations");
            } catch (Exception ignored) {
            }
        }
        linkCatalogs();
        LinearLayout root = column();
        root.setPadding(dp(18), dp(10), dp(18), dp(8));
        root.setBackgroundColor(palette.surface);
        LinearLayout top = row(root);
        TextView title = new TextView(this);
        title.setText(R.string.app_name);
        title.setTextSize(24);
        title.setGravity(android.view.Gravity.CENTER_VERTICAL);
        title.setTypeface(android.graphics.Typeface.create("sans-serif-medium", 0));
        palette.text(title, false);
        top.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        Button sources = new Button(this);
        sources.setText(R.string.sources);
        palette.button(sources, 0);
        top.addView(sources, new LinearLayout.LayoutParams(-2, -2));
        sources.setOnClickListener(v -> sources());
        installed = label(root, "");
        installed.setTextSize(15);
        palette.text(installed, false);
        versionStatus = label(root, "");
        versionStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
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
                        return 3;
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
                        TextView empty =
                                reuse instanceof TextView
                                        ? (TextView) reuse
                                        : new TextView(SelectorActivity.this);
                        empty.setText(R.string.no_results);
                        empty.setPadding(dp(18), dp(10), dp(12), dp(12));
                        palette.text(empty, true);
                        return empty;
                    }
                };
        list.setAdapter(adapter);
        count = label(root, "");
        state = label(root, getString(cache ? R.string.cached : R.string.bundled));
        if (!embeddedResources) state.setText(R.string.pack_preview);
        save = new Button(this);
        save.setText(R.string.profile);
        palette.button(save, 1);
        root.addView(save);
        save.setOnClickListener(
                v -> {
                    checkInstalled();
                    if (embeddedResources
                            && (build == VERSION || compatibility == Compatibility.Status.CHECK_CONTENTS))
                        installer.prepare(compatible(local, onLocal), compatible(ru, onRu));
                });
        installer =
                new InstallFlow(
                        this,
                        (code, inProgress) -> {
                            building = inProgress;
                            state.setText(code);
                            refreshCount();
                        });
        setContentView(root);
        palette.window();
        checkInstalled();
        refresh();
        if (b == null) {
            String x = prefs.getString("repoLocal", null), y = prefs.getString("repoRu", null);
            if (x != null && y != null)
                try {
                    sync(x, y, Catalogs.source(x, "local"), Catalogs.source(y, "translations"));
                } catch (IllegalArgumentException ignored) {
                }
        }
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

    private void refreshCount() {
        Set<String> a = compatible(local, onLocal), b = compatible(ru, onRu);
        count.setText(getString(R.string.selected, a.size(), b.size()));
        boolean canSave =
                embeddedResources
                        && !building
                        && (build == VERSION || compatibility == Compatibility.Status.CHECK_CONTENTS);
        save.setEnabled(canSave);
        palette.button(save, canSave ? 1 : 3);
        if (counters[LOCAL] != null)
            counters[LOCAL].setText(getString(R.string.section_count, a.size(), local.size()));
        if (counters[RU] != null)
            counters[RU].setText(getString(R.string.section_count, b.size(), ru.size()));
    }

    private void refresh() {
        String q = search.getText().toString().trim().toLowerCase(Locale.ROOT);
        visible = new ArrayList<>();
        if (expanded != NONE)
            for (Catalogs.Item i : (expanded == RU ? ru : local))
                if (q.isEmpty()
                        || i.id.toLowerCase(Locale.ROOT).contains(q)
                        || i.en.toLowerCase(Locale.ROOT).contains(q)
                        || i.ru.toLowerCase(Locale.ROOT).contains(q)) visible.add(i);
        Collator sorter = Collator.getInstance(lang);
        visible.sort((a, b) -> sorter.compare(a.title(lang), b.title(lang)));
        searchTools.setVisibility(expanded == NONE ? View.GONE : View.VISIBLE);
        rows.clear();
        for (int section : new int[] {RU, LOCAL}) {
            rows.add(new Row(0, section, null));
            if (section != expanded) continue;
            if (visible.isEmpty()) rows.add(new Row(2, section, null));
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
        final boolean ruTab = sec == RU, open = expanded == sec;
        List<Catalogs.Item> data = ruTab ? ru : local;
        Set<String> chosen = ruTab ? onRu : onLocal;
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(14), dp(13), dp(14), dp(13));
        card.setMinimumHeight(dp(74));
        card.setBackground(background(open ? palette.active : palette.surfaceVariant, 24));
        String title = getString(ruTab ? R.string.translation_tab : R.string.local_tab);
        Bitmap art = null;
        for (Catalogs.Item i : data)
            if (chosen.contains(i.id) && (art = photo(i.id)) != null) break;
        if (art == null) for (Catalogs.Item i : data) if ((art = photo(i.id)) != null) break;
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
                getString(R.string.section_count, compatible(data, chosen).size(), data.size()));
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

    private void sources() {
        if (busy) return;
        LinearLayout xyz = column();
        xyz.setPadding(dp(20), dp(8), dp(20), dp(8));
        label(xyz, getString(R.string.sources_help));
        label(xyz, getString(R.string.bots_repo));
        EditText a = input(xyz, "repoLocal");
        label(xyz, getString(R.string.translations_repo));
        EditText b = input(xyz, "repoRu");
        AlertDialog d =
                new AlertDialog.Builder(this)
                        .setTitle(R.string.sources)
                        .setView(xyz)
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(R.string.sync, null)
                        .create();
        d.setOnShowListener(
                v ->
                        d.getButton(AlertDialog.BUTTON_POSITIVE)
                                .setOnClickListener(
                                        btn -> {
                                            try {
                                                String x = a.getText().toString().trim(),
                                                        y = b.getText().toString().trim();
                                                URI la = Catalogs.source(x, "local"),
                                                        tr = Catalogs.source(y, "translations");
                                                if (la.equals(tr))
                                                    throw new IllegalArgumentException();
                                                d.dismiss();
                                                sync(x, y, la, tr);
                                            } catch (IllegalArgumentException ex) {
                                                Toast.makeText(
                                                                this,
                                                                R.string.invalid_sources,
                                                                Toast.LENGTH_SHORT)
                                                        .show();
                                            }
                                        }));
        d.show();
    }

    private EditText input(LinearLayout l, String key) {
        EditText t = new EditText(this);
        t.setSingleLine(true);
        t.setHint(R.string.repo_example);
        t.setInputType(
                android.text.InputType.TYPE_CLASS_TEXT
                        | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        t.setText(prefs.getString(key, ""));
        l.addView(t);
        return t;
    }

    private void sync(String x, String y, URI localUri, URI ruUri) {
        busy = true;
        state.setText(R.string.refreshing);
        new Thread(
                        () -> {
                            try {
                                String xj = Catalogs.fetch(localUri), yj = Catalogs.fetch(ruUri);
                                List<Catalogs.Item> xs = Catalogs.parse(xj, "local"),
                                        ys = Catalogs.parse(yj, "translations");
                                runOnUiThread(
                                        () -> {
                                            busy = false;
                                            prefs.edit()
                                                    .putString("repoLocal", x)
                                                    .putString("repoRu", y)
                                                    .putString("cacheLocal", xj)
                                                    .putString("cacheRu", yj)
                                                    .apply();
                                            if (isFinishing() || isDestroyed()) return;
                                            local = xs;
                                            ru = ys;
                                            linkCatalogs();
                                            state.setText(R.string.refreshed);
                                            refresh();
                                        });
                            } catch (Exception ex) {
                                runOnUiThread(
                                        () -> {
                                            busy = false;
                                            if (!isFinishing() && !isDestroyed())
                                                state.setText(R.string.sync_error);
                                        });
                            }
                        },
                        "catalog-refresh")
                .start();
    }

    private void exportProfile() {
        checkInstalled();
        if (build != VERSION) return;
        try {
            pendingDocument =
                    Catalogs.export(build, compatible(local, onLocal), compatible(ru, onRu))
                                    .toString(2)
                            + "\n";
            Intent i =
                    new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("application/json");
            i.putExtra(Intent.EXTRA_TITLE, "chesscom-patch-profile-" + build + ".json");
            startActivityForResult(i, SAVE);
        } catch (Exception ex) {
            state.setText(R.string.profile_failed);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (installer != null && installer.result(requestCode, resultCode)) return;
        if (requestCode != SAVE) return;
        checkInstalled();
        if (resultCode == RESULT_OK && build != VERSION) {
            state.setText(R.string.profile_cancelled);
            pendingDocument = null;
            return;
        }
        if (resultCode == RESULT_OK
                && data != null
                && data.getData() != null
                && pendingDocument != null) {
            try (OutputStream output =
                    getContentResolver().openOutputStream(data.getData(), "wt")) {
                if (output == null) throw new IllegalStateException();
                output.write(pendingDocument.getBytes(StandardCharsets.UTF_8));
                state.setText(R.string.profile_saved);
            } catch (Exception ex) {
                state.setText(R.string.profile_failed);
            }
        }
        pendingDocument = null;
    }

    @Override
    protected void onStart() {
        super.onStart();
        getSharedPreferences("install-state", MODE_PRIVATE)
                .registerOnSharedPreferenceChangeListener(installListener);
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_PACKAGE_ADDED);
        f.addAction(Intent.ACTION_PACKAGE_REMOVED);
        f.addAction(Intent.ACTION_PACKAGE_REPLACED);
        f.addDataScheme("package");
        f.addDataSchemeSpecificPart(Compatibility.PKG, PatternMatcher.PATTERN_LITERAL);
        try {
            if (Build.VERSION.SDK_INT >= 33)
                registerReceiver(packageChanges, f, Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(packageChanges, f);
            versionReceiverRegistered = true;
        } catch (RuntimeException ignored) {
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkInstalled();
        if (installer != null) installer.reconcile();
    }

    @Override
    protected void onStop() {
        getSharedPreferences("install-state", MODE_PRIVATE)
                .unregisterOnSharedPreferenceChangeListener(installListener);
        if (versionReceiverRegistered) {
            unregisterReceiver(packageChanges);
            versionReceiverRegistered = false;
        }
        super.onStop();
    }

    private void checkInstalled() {
        Compatibility match = Compatibility.read(getPackageManager());
        build = match.version;
        compatibility = match.status;
        if (installed == null || versionStatus == null || save == null) return;
        installed.setText(
                build < 0
                        ? getString(R.string.not_installed)
                        : getString(R.string.installed, build));
        switch (compatibility) {
            case READY:
                versionStatus.setText(R.string.version_ready);
                break;
            case CHECK_CONTENTS:
                versionStatus.setText(R.string.check_contents);
                break;
            case NEW_VERSION:
                versionStatus.setText(R.string.unsupported);
                break;
            case DIFFERENT_SIGNER:
                try {
                    android.content.pm.PackageInfo current = OnDeviceBuilder.installed(this);
                    String cert = current == null ? null : OnDeviceBuilder.installedSigner(current);
                    if (OnDeviceBuilder.VENDOR.equals(cert))
                        versionStatus.setText(R.string.clean_ready);
                    else if (cert != null && cert.equals(OnDeviceBuilder.knownSigner()))
                        versionStatus.setText(R.string.version_ready);
                    else versionStatus.setText(R.string.signature_mismatch);
                } catch (Exception e) {
                    versionStatus.setText(R.string.signature_mismatch);
                }
                break;
            default:
                versionStatus.setText(R.string.known_build);
                break;
        }
        refreshCount();
    }

    @Override
    protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putInt("section", expanded);
        b.putString("pending", pendingDocument);
    }
}
