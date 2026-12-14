package local.botpatcher;

import local.botpatcher.preview.R;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import local.botpatcher.core.BotProfile;
import local.botpatcher.core.OpeningBook;

/**
 * Full editor for one custom bot: localized identity, rating, personality
 * style, avatar and the complete dialogue pack. Dialogue events themselves are
 * edited in {@link RepliesActivity}.
 */
public final class BotEditorActivity extends Activity {
    static final String EXTRA_SLUG = "slug";
    private static final int PICK_AVATAR = 21;
    private static final int EDIT_REPLIES = 22;
    private static final int PICK_BOOK = 23;
    private static final int PICK_PGN = 24;
    private static final int EXPORT_BOOK = 25;
    private static final int EXPORT_BOT = 26;

    private final DialogDraft bookDraft = new DialogDraft(this);
    private Palette palette;
    private CustomBots.Bot bot;
    private Bitmap pendingAvatar;

    private EditText name, russianName, descriptionEn, descriptionRu, rating, skill;
    private EditText fenAsWhite, fenAsBlack, ratingText, countryCode;
    private Spinner style;
    private Button book;
    private String exportBookId;
    private LinearLayout bookSection, advancedGame;
    private TextView strengthHelp;
    private CheckBox adapt;
    private Avatar preview;
    private Button playLanguage;
    private LinearLayout extraLanguages, replyLanguages;
    private LinearLayout overview, gameplay, profile, dialogue;
    private ScrollView pageScroll;
    private TextView screenTitle, screenDescription, bookSummary, replySummary;
    private Button up, save;
    private int page;
    private static final int HOME = 0, PROFILE = 1, GAMEPLAY = 2, BOOKS = 3, REPLIES = 4;
    private static final int[] TITLES = {R.string.bot_editor, R.string.bot_nav_profile,
            R.string.bot_nav_gameplay, R.string.bot_opening_book, R.string.bot_replies};
    private static final int[] DESCRIPTIONS = {R.string.bot_editor_intro, R.string.bot_nav_profile_hint,
            R.string.bot_nav_gameplay_hint, R.string.bot_nav_book_hint, R.string.bot_nav_replies_hint};

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        palette = new Palette(this);
        String slug = getIntent().getStringExtra(EXTRA_SLUG);
        bot = CustomBots.find(this, slug);
        if (bot == null) {
            finish();
            return;
        }

        LinearLayout shell = column();
        shell.setBackgroundColor(palette.surface);
        LinearLayout header = row(shell);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(14), dp(6), dp(18), dp(6));
        up = new Button(this);
        up.setText("\u2039");
        up.setTextSize(27);
        up.setContentDescription(getString(R.string.bot_go_back));
        palette.button(up, 0);
        header.addView(up, new LinearLayout.LayoutParams(dp(48), dp(48)));
        up.setOnClickListener(v -> onBackPressed());
        LinearLayout heading = column();
        LinearLayout.LayoutParams headingParams = new LinearLayout.LayoutParams(0, -2, 1);
        headingParams.setMarginStart(dp(6));
        header.addView(heading, headingParams);
        screenTitle = text(24, false);
        screenTitle.setTypeface(Typeface.create("sans-serif-medium", 0));
        heading.addView(screenTitle);
        screenDescription = text(13, true);
        heading.addView(screenDescription);

        pageScroll = new ScrollView(this);
        pageScroll.setFillViewport(true);
        pageScroll.setClipToPadding(false);
        shell.addView(pageScroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout root = column();
        root.setPadding(dp(18), dp(10), dp(18), dp(14));
        root.setFocusableInTouchMode(true);
        pageScroll.addView(root, new ScrollView.LayoutParams(-1, -2));

        overview = page(root);
        LinearLayout card = column();
        palette.panel(card);
        card.setPadding(dp(14), dp(14), dp(14), dp(16));
        overview.addView(card, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout identity = row(card);
        identity.setGravity(Gravity.CENTER_VERTICAL);
        preview = new Avatar(this, palette);
        preview.setArt(bot.art, initials(bot.name()));
        identity.addView(preview, new LinearLayout.LayoutParams(dp(64), dp(64)));
        Button avatar = new Button(this);
        avatar.setText(R.string.bot_avatar);
        palette.button(avatar, 0);
        LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(0, -2, 1);
        avatarParams.setMarginStart(dp(12));
        identity.addView(avatar, avatarParams);
        avatar.setOnClickListener(
                v ->
                        startActivityForResult(
                                new Intent(Intent.ACTION_OPEN_DOCUMENT)
                                        .addCategory(Intent.CATEGORY_OPENABLE)
                                        .setType("image/*"),
                                PICK_AVATAR));

        name = field(card, R.string.bot_name, 1, false);
        rating = field(card, R.string.bot_rating_label, 1, true);
        help(card, R.string.ux_rating_help);

        navTile(overview, PROFILE, "\u25cf", DESCRIPTIONS[PROFILE]);
        navTile(overview, GAMEPLAY, "\u265e", DESCRIPTIONS[GAMEPLAY]);
        bookSummary = navTile(overview, BOOKS, "\u25a4", DESCRIPTIONS[BOOKS]);
        replySummary = navTile(overview, REPLIES, "\u25a0", DESCRIPTIONS[REPLIES]);
        Button export = new Button(this);
        export.setText(R.string.bot_transfer_export);
        palette.button(export, 0);
        overview.addView(export, new LinearLayout.LayoutParams(-1, -2));
        export.setOnClickListener(v -> {
            if (!saveFields()) return;
            String name = bot.name().replaceAll("[^\\p{L}\\p{N}._ -]", "_");
            startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT)
                    .setType("application/octet-stream").addCategory(Intent.CATEGORY_OPENABLE)
                    .putExtra(Intent.EXTRA_TITLE, name + ".chessbot"), EXPORT_BOT);
        });

        gameplay = page(root);
        label(gameplay, R.string.bot_style);
        style = new Spinner(this);
        ArrayAdapter<String> styleAdapter =
                new ArrayAdapter<String>(
                        this, android.R.layout.simple_spinner_item, styleNames()) {
                    @Override
                    public View getView(int position, View convertView, ViewGroup parent) {
                        TextView view = (TextView) super.getView(position, convertView, parent);
                        palette.text(view, false);
                        return view;
                    }

                    @Override
                    public View getDropDownView(int position, View convertView, ViewGroup parent) {
                        TextView view =
                                (TextView) super.getDropDownView(position, convertView, parent);
                        palette.text(view, false);
                        return view;
                    }
                };
        styleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        style.setId(R.id.bot_input_style);
        style.setAdapter(styleAdapter);
        LinearLayout.LayoutParams styleParams = new LinearLayout.LayoutParams(-1, dp(48));
        styleParams.topMargin = dp(4);
        gameplay.addView(style, styleParams);
        help(gameplay, R.string.ux_style_help);
        adapt = new CheckBox(this);
        adapt.setId(R.id.bot_input_adapt);
        adapt.setText(R.string.bot_adapt);
        palette.check(adapt);
        gameplay.addView(adapt);
        help(gameplay, R.string.ux_adapt_help);
        advancedGame = advanced(gameplay, state != null && state.getBoolean("advancedGame"));
        skill = field(advancedGame, R.string.bot_skill_override, 1, true);
        skill.setHint(R.string.bot_skill_auto);
        strengthHelp = help(advancedGame, R.string.ux_skill_help);
        Button reset = new Button(this);
        reset.setText(R.string.ux_use_auto);
        palette.button(reset, 0);
        advancedGame.addView(reset);
        reset.setOnClickListener(v -> skill.setText(""));
        rating.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) { showStrengthHelp(); }
            public void afterTextChanged(android.text.Editable s) {}
        });
        help(advancedGame, R.string.ux_fen_help);
        fenAsWhite = field(advancedGame, R.string.bot_fen_white, 1, false);
        fenAsWhite.setId(R.id.bot_input_fen_white);
        fenAsWhite.setHint(R.string.bot_start_default);
        fenAsBlack = field(advancedGame, R.string.bot_fen_black, 1, false);
        fenAsBlack.setId(R.id.bot_input_fen_black);
        fenAsBlack.setHint(R.string.bot_start_default);

        bookSection = page(root);
        help(bookSection, R.string.ux_book_help);
        book = new Button(this);
        palette.button(book, 2);
        bookSection.addView(book);
        help(bookSection, R.string.ux_book_switch_help);
        book.setOnClickListener(v -> chooseBook());
        Button manageBook = new Button(this);
        manageBook.setText(R.string.ux_own_books);
        palette.button(manageBook, 0);
        bookSection.addView(manageBook);
        manageBook.setOnClickListener(v -> showBookActions());
        exportBookId = state == null ? null : state.getString("exportBookId");

        profile = page(root);
        russianName = field(profile, R.string.bot_name_ru, 1, false);
        descriptionEn = field(profile, R.string.bot_description_en, 3, false);
        descriptionRu = field(profile, R.string.bot_description_ru, 3, false);
        ratingText = field(profile, R.string.bot_rating_text, 1, false);
        ratingText.setId(R.id.bot_input_rating_text);
        help(profile, R.string.ux_rating_text_help);
        countryCode = field(profile, R.string.bot_country_code, 1, false);
        countryCode.setId(R.id.bot_input_country_code);
        help(profile, R.string.ux_country_help);

        extraLanguages = column();
        profile.addView(extraLanguages);
        Button addLanguage = new Button(this);
        addLanguage.setText(R.string.bot_add_language);
        palette.button(addLanguage, 0);
        profile.addView(addLanguage);
        addLanguage.setOnClickListener(v -> addLanguage());

        dialogue = page(root);
        help(dialogue, R.string.ux_language_help);
        playLanguage = new Button(this);
        palette.button(playLanguage, 0);
        dialogue.addView(playLanguage);
        playLanguage.setOnClickListener(v -> choosePlayLanguage());
        replyLanguages = column();
        dialogue.addView(replyLanguages);

        LinearLayout footer = column();
        footer.setPadding(dp(18), dp(6), dp(18), dp(10));
        shell.addView(footer);
        save = new Button(this);
        palette.button(save, 1);
        footer.addView(save, new LinearLayout.LayoutParams(-1, -2));
        save.setOnClickListener(v -> {
            if (!saveFields()) return;
            Toast.makeText(this, R.string.bot_saved, Toast.LENGTH_SHORT).show();
            if (page == HOME) finish();
            else openPage(HOME);
        });

        setContentView(shell);
        palette.window();
        showFields();
        Object restoredAvatar = getLastNonConfigurationInstance();
        if (restoredAvatar instanceof Bitmap) {
            pendingAvatar = (Bitmap) restoredAvatar;
            preview.setArt(pendingAvatar, initials(bot.name()));
        }
        openPage(state == null ? HOME : state.getInt("editorPage", HOME));
        root.requestFocus();
        ArrayList<String> pending = bookDraft.restore(state);
        if (pending != null && pending.size() == 6 && pending.get(3).matches("[0-2]"))
            bookDialog(null, false, null, pending);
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
        LinearLayout a = column();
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

    private void label(LinearLayout parent, int string) {
        TextView view = text(14, false);
        view.setTypeface(Typeface.create("sans-serif-medium", 0));
        view.setText(string);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(10);
        parent.addView(view, lp);
    }

    private TextView help(LinearLayout parent, int string) {
        TextView text = text(13, true);
        text.setText(string);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(8);
        lp.topMargin = dp(4);
        parent.addView(text, lp);
        return text;
    }

    private LinearLayout advanced(LinearLayout parent, boolean expanded) {
        Button toggle = new Button(this);
        palette.button(toggle, 3);
        parent.addView(toggle);
        LinearLayout content = column();
        parent.addView(content);
        Runnable sync = () -> toggle.setText(content.getVisibility() == View.VISIBLE
                ? R.string.ux_hide_advanced : R.string.ux_advanced);
        content.setVisibility(expanded ? View.VISIBLE : View.GONE);
        toggle.setOnClickListener(v -> {
            content.setVisibility(content.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
            sync.run();
        });
        sync.run();
        return content;
    }

    private void showStrengthHelp() {
        int value = bot.rating;
        try { value = Integer.parseInt(rating.getText().toString().trim()); }
        catch (NumberFormatException ignored) {}
        strengthHelp.setText(getString(R.string.ux_skill_help, BotProfile.levelForRating(value)));
    }

    private EditText field(LinearLayout parent, int hint, int lines, boolean number) {
        label(parent, hint);
        EditText view = new EditText(this);
        view.setHint(hint);
        if (hint == R.string.bot_name) view.setId(R.id.bot_input_name);
        else if (hint == R.string.bot_name_ru) view.setId(R.id.bot_input_name_ru);
        else if (hint == R.string.bot_rating_label) view.setId(R.id.bot_input_rating);
        else if (hint == R.string.bot_skill_override) view.setId(R.id.bot_input_skill);
        else if (hint == R.string.bot_description_en) view.setId(R.id.bot_input_description_en);
        else if (hint == R.string.bot_description_ru) view.setId(R.id.bot_input_description_ru);
        view.setInputType(
                number
                        ? android.text.InputType.TYPE_CLASS_NUMBER
                        : android.text.InputType.TYPE_CLASS_TEXT
                                | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                                | (lines > 1
                                        ? android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
                                        : 0));
        if (lines > 1) {
            view.setMinLines(lines);
            view.setGravity(Gravity.TOP | Gravity.START);
        } else {
            view.setSingleLine(true);
        }
        palette.field(view);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(4);
        parent.addView(view, lp);
        return view;
    }

    private LinearLayout page(LinearLayout root) {
        LinearLayout result = column();
        root.addView(result, new LinearLayout.LayoutParams(-1, -2));
        return result;
    }

    private TextView navTile(LinearLayout parent, int destination, String glyph, int description) {
        LinearLayout tile = new LinearLayout(this);
        tile.setGravity(Gravity.CENTER_VERTICAL);
        tile.setFocusable(true);
        tile.setPadding(dp(12), dp(8), dp(12), dp(8));
        tile.setMinimumHeight(dp(64));
        palette.tile(tile);
        LinearLayout.LayoutParams tileParams = new LinearLayout.LayoutParams(-1, -2);
        tileParams.topMargin = dp(9);
        parent.addView(tile, tileParams);
        TextView icon = text(21, false);
        icon.setText(glyph);
        icon.setTextColor(palette.primary);
        icon.setGravity(Gravity.CENTER);
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        tile.addView(icon, new LinearLayout.LayoutParams(dp(34), dp(38)));
        LinearLayout copy = column();
        LinearLayout.LayoutParams copyParams = new LinearLayout.LayoutParams(0, -2, 1);
        copyParams.setMarginStart(dp(8));
        tile.addView(copy, copyParams);
        TextView title = text(16, false);
        title.setTypeface(Typeface.create("sans-serif-medium", 0));
        title.setText(TITLES[destination]);
        copy.addView(title);
        TextView detail = text(13, true);
        detail.setText(description);
        copy.addView(detail);
        TextView arrow = text(24, true);
        arrow.setText("\u203a");
        arrow.setGravity(Gravity.CENTER);
        arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        tile.addView(arrow, new LinearLayout.LayoutParams(dp(20), -2));
        tile.setContentDescription(getString(TITLES[destination]));
        tile.setOnClickListener(v -> openPage(destination));
        return detail;
    }

    private void openPage(int destination) {
        page = destination >= HOME && destination <= REPLIES ? destination : HOME;
        overview.setVisibility(page == HOME ? View.VISIBLE : View.GONE);
        profile.setVisibility(page == PROFILE ? View.VISIBLE : View.GONE);
        gameplay.setVisibility(page == GAMEPLAY ? View.VISIBLE : View.GONE);
        bookSection.setVisibility(page == BOOKS ? View.VISIBLE : View.GONE);
        dialogue.setVisibility(page == REPLIES ? View.VISIBLE : View.GONE);
        screenTitle.setText(TITLES[page]);
        screenDescription.setText(DESCRIPTIONS[page]);
        save.setText(page == HOME ? R.string.bot_save_close : R.string.bot_save_back);
        View focus = getCurrentFocus();
        if (focus != null) {
            android.view.inputmethod.InputMethodManager keyboard =
                    getSystemService(android.view.inputmethod.InputMethodManager.class);
            if (keyboard != null) keyboard.hideSoftInputFromWindow(focus.getWindowToken(), 0);
            focus.clearFocus();
        }
        pageScroll.post(() -> pageScroll.scrollTo(0, 0));
    }

    @Override
    public void onBackPressed() {
        if (page != HOME) openPage(HOME);
        else super.onBackPressed();
    }

    private void renderLanguages() {
        extraLanguages.removeAllViews();
        replyLanguages.removeAllViews();
        for (String code : bot.texts.keySet()) {
            String language = CustomBots.localeLabel(code);
            if (!CustomBots.EN.equals(code) && !CustomBots.RU.equals(code)) {
                Button edit = new Button(this);
                edit.setText(language);
                palette.button(edit, 0);
                extraLanguages.addView(edit);
                edit.setOnClickListener(v -> editLanguage(code));
            }
            Button replies = new Button(this);
            replies.setText(getString(R.string.bot_reply_button, language,
                    bot.pack(code).lines().size()));
            palette.button(replies, 0);
            replyLanguages.addView(replies);
            replies.setOnClickListener(v -> {
                if (!saveFields()) return;
                startActivityForResult(new Intent(this, RepliesActivity.class)
                        .putExtra(RepliesActivity.EXTRA_SLUG, bot.slug)
                        .putExtra(RepliesActivity.EXTRA_LOCALE, code), EDIT_REPLIES);
            });
        }
        if (replySummary != null)
            replySummary.setText(getString(R.string.bot_nav_reply_languages, bot.texts.size()));
        String choice = bot.playLocale.isEmpty()
                ? getString(R.string.bot_language_auto) : CustomBots.localeLabel(bot.playLocale);
        playLanguage.setText(getString(R.string.bot_play_language, choice));
    }

    private LinearLayout languageForm() {
        LinearLayout form = column();
        form.setPadding(dp(18), 0, dp(18), 0);
        return form;
    }

    private void addLanguage() {
        if (bot.texts.size() >= CustomBots.MAX_LOCALES) {
            Toast.makeText(this, getString(R.string.bot_language_limit, CustomBots.MAX_LOCALES),
                    Toast.LENGTH_SHORT).show();
            return;
        }
        LinearLayout form = languageForm();
        EditText code = field(form, R.string.bot_language_code, 1, false);
        TextView hint = text(13, true);
        hint.setText(R.string.bot_language_copies_default);
        form.addView(hint);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(R.string.bot_add_language)
                .setView(form).setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, null).create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String locale = CustomBots.localeCode(code.getText().toString());
                    if (locale == null || bot.texts.containsKey(locale)) {
                        code.setError(getString(locale == null
                                ? R.string.bot_language_invalid : R.string.bot_language_duplicate));
                        return;
                    }
                    if (!saveFields()) return;
                    bot.texts.put(locale, new CustomBots.Text("", ""));
                    bot.packs.put(locale, bot.pack(CustomBots.EN).copy());
                    if (!persistLanguageChange()) {
                        bot.texts.remove(locale);
                        bot.packs.remove(locale);
                        return;
                    }
                    dialog.dismiss();
                }));
        dialog.show();
    }

    private void editLanguage(String code) {
        LinearLayout form = languageForm();
        CustomBots.Text old = bot.texts.get(code);
        EditText localName = field(form, R.string.bot_name, 1, false);
        localName.setHint(R.string.bot_inherit_name);
        localName.setText(old.name);
        EditText description = field(form, R.string.bot_description, 3, false);
        description.setText(old.description);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(CustomBots.localeLabel(code))
                .setView(form).setNegativeButton(android.R.string.cancel, null)
                .setNeutralButton(R.string.bot_remove_language, (d, w) -> confirmRemoveLanguage(code))
                .setPositiveButton(R.string.save, null).create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String enteredName = localName.getText().toString().trim();
                    String about = description.getText().toString().trim();
                    if (enteredName.length() > 40 || enteredName.chars().anyMatch(Character::isISOControl)
                            || about.length() > 600) {
                        localName.setError(getString(R.string.bot_invalid));
                        return;
                    }
                    if (!saveFields()) return;
                    bot.texts.put(code, new CustomBots.Text(enteredName, about));
                    if (persistLanguageChange()) dialog.dismiss();
                    else bot.texts.put(code, old);
                }));
        dialog.show();
    }

    private void confirmRemoveLanguage(String code) {
        new AlertDialog.Builder(this).setMessage(getString(R.string.bot_remove_language_confirm,
                        CustomBots.localeLabel(code)))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.bot_remove_language, (d, w) -> {
                    if (!saveFields()) return;
                    CustomBots.Text old = bot.texts.remove(code);
                    local.botpatcher.core.Dialogue oldPack = bot.packs.remove(code);
                    String oldChoice = bot.playLocale;
                    if (code.equals(oldChoice)) bot.playLocale = "";
                    if (!persistLanguageChange()) {
                        bot.texts.put(code, old);
                        bot.packs.put(code, oldPack);
                        bot.playLocale = oldChoice;
                    }
                }).show();
    }

    private void choosePlayLanguage() {
        List<String> codes = new ArrayList<>();
        codes.add("");
        codes.addAll(bot.texts.keySet());
        String[] names = new String[codes.size()];
        names[0] = getString(R.string.bot_language_auto);
        for (int i = 1; i < names.length; i++) names[i] = CustomBots.localeLabel(codes.get(i));
        new AlertDialog.Builder(this).setTitle(R.string.bot_choose_play_language)
                .setSingleChoiceItems(names, codes.indexOf(bot.playLocale), (d, w) -> {
                    if (!saveFields()) return;
                    String previous = bot.playLocale;
                    bot.playLocale = codes.get(w);
                    if (persistLanguageChange()) d.dismiss();
                    else bot.playLocale = previous;
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private boolean persistLanguageChange() {
        try {
            CustomBots.save(this, bot);
        } catch (IOException ignored) {
            Toast.makeText(this, R.string.bot_save_failed, Toast.LENGTH_SHORT).show();
            return false;
        }
        renderLanguages();
        return true;
    }

    private String[] styleNames() {
        String[] ids = {
            "style_default",
            "style_beginner",
            "style_aggressive",
            "style_positional",
            "style_defensive",
            "style_endgame",
            "style_human",
            "style_active",
            "style_new",
            "style_unleashed"
        };
        String[] out = new String[ids.length];
        for (int i = 0; i < ids.length; i++) {
            int id = getResources().getIdentifier(ids[i], "string", getPackageName());
            out[i] = id == 0 ? ids[i] : getString(id);
        }
        return out;
    }

    private void showFields() {
        name.setText(bot.text(CustomBots.EN).name);
        russianName.setText(bot.text(CustomBots.RU).name);
        descriptionEn.setText(bot.text(CustomBots.EN).description);
        descriptionRu.setText(bot.text(CustomBots.RU).description);
        rating.setText(String.valueOf(bot.rating));
        skill.setText(bot.skillOverride == 0 ? "" : String.valueOf(bot.skillOverride));
        adapt.setChecked(bot.adapt);
        updateBookLabel();
        fenAsWhite.setText(bot.fenAsWhite);
        fenAsBlack.setText(bot.fenAsBlack);
        ratingText.setText(bot.ratingText);
        countryCode.setText("xx".equals(bot.countryCode) ? "" : bot.countryCode.toUpperCase(Locale.ROOT));
        int selected = 0;
        for (int i = 0; i < CustomBots.STYLES.length; i++)
            if (CustomBots.STYLES[i] == bot.style) selected = i;
        style.setSelection(selected);
        renderLanguages();
    }

    @Override public Object onRetainNonConfigurationInstance() {
        return pendingAvatar;
    }

    private boolean invalidField(BotFormValidator.Field error) {
        EditText field;
        int destination = PROFILE;
        int message = R.string.bot_invalid;
        switch (error) {
            case NAME: field = name; destination = HOME; break;
            case RATING: field = rating; destination = HOME; break;
            case RU_NAME: field = russianName; break;
            case ABOUT_EN: field = descriptionEn; break;
            case ABOUT_RU: field = descriptionRu; break;
            case LABEL: field = ratingText; break;
            case COUNTRY: field = countryCode; message = R.string.bot_country_invalid; break;
            case SKILL:
                field = skill;
                destination = GAMEPLAY;
                message = R.string.bot_skill_invalid;
                break;
            case WHITE:
            case BLACK:
                field = error == BotFormValidator.Field.WHITE ? fenAsWhite : fenAsBlack;
                destination = GAMEPLAY;
                message = R.string.bot_fen_invalid;
                break;
            default: throw new AssertionError(error);
        }
        openPage(destination);
        if (destination == GAMEPLAY) revealAdvancedGame();
        field.setError(getText(message));
        field.post(() -> {
            field.requestFocus();
            field.requestRectangleOnScreen(new android.graphics.Rect(0, 0,
                    field.getWidth(), field.getHeight()), true);
        });
        return false;
    }

    private BotFormValidator.Input formInput() {
        BotFormValidator.Input in = new BotFormValidator.Input();
        in.name = name.getText().toString();
        in.ruName = russianName.getText().toString();
        in.aboutEn = descriptionEn.getText().toString();
        in.aboutRu = descriptionRu.getText().toString();
        in.rating = rating.getText().toString();
        in.skill = skill.getText().toString();
        in.white = fenAsWhite.getText().toString();
        in.black = fenAsBlack.getText().toString();
        in.label = ratingText.getText().toString();
        in.country = countryCode.getText().toString();
        in.adapt = adapt.isChecked();
        int selected = style.getSelectedItemPosition();
        in.style = selected >= 0 && selected < CustomBots.STYLES.length
                ? CustomBots.STYLES[selected] : bot.style;
        return in;
    }

    private boolean saveFields() {
        BotFormValidator.Values values;
        try {
            values = BotFormValidator.validate(formInput());
        } catch (BotFormValidator.Invalid error) {
            return invalidField(error.field);
        }
        byte[] png = null;
        if (pendingAvatar != null) {
            try {
                png = CustomBots.png(pendingAvatar);
            } catch (IOException ignored) {
                Toast.makeText(this, R.string.bot_avatar_failed, Toast.LENGTH_SHORT).show();
                return false;
            }
        }
        try {
            bot = CustomBots.saveEditor(this, bot.slug, values, pendingAvatar, png);
        } catch (IOException ignored) {
            Toast.makeText(this, R.string.bot_save_failed, Toast.LENGTH_SHORT).show();
            return false;
        }
        pendingAvatar = null;
        return true;
    }

    private String bookLabel(String id) {
        if (!OpeningBooks.isCustom(id)) return id;
        return OpeningBooks.present(this, id) ? OpeningBooks.name(this, id) :
                getString(R.string.bot_book_missing);
    }

    private void updateBookLabel() {
        book.setText(getString(R.string.bot_book_current, bookLabel(bot.book)));
        if (bookSummary != null) bookSummary.setText(bookLabel(bot.book));
    }

    private boolean chooseAndSaveBook(String id) {
        try {
            CustomBots.selectBook(this, bot.slug, id);
            bot.book = id;
            updateBookLabel();
            return true;
        } catch (IOException ex) {
            Toast.makeText(this, R.string.bot_save_failed, Toast.LENGTH_LONG).show();
            return false;
        }
    }

    private void chooseBook() {
        List<String> ids = new ArrayList<>();
        List<String> titles = new ArrayList<>();
        for (String id : BotProfile.bundledBooks()) {
            ids.add(id);
            titles.add(id);
        }
        for (OpeningBooks.Entry entry : OpeningBooks.list(this)) {
            ids.add(entry.id);
            titles.add(getString(R.string.bot_book_custom_row, entry.name));
        }
        new AlertDialog.Builder(this).setTitle(R.string.bot_opening_book)
                .setSingleChoiceItems(titles.toArray(new String[0]), ids.indexOf(bot.book), (d, index) -> {
                    if (chooseAndSaveBook(ids.get(index))) d.dismiss();
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private void showBookActions() {
        List<String> options = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        options.add(getString(R.string.bot_book_paste_pgn));
        actions.add(() -> bookDialog(null, false, null));
        options.add(getString(R.string.bot_book_pick_pgn));
        actions.add(() -> pickBookFile(PICK_PGN));
        options.add(getString(R.string.bot_book_pick_bin));
        actions.add(() -> pickBookFile(PICK_BOOK));
        if (OpeningBooks.present(this, bot.book)) {
            String id = bot.book;
            OpeningBooks.Source source = OpeningBooks.source(this, id);
            if (source != null) {
                options.add(getString(R.string.bot_book_edit_pgn));
                actions.add(() -> bookDialog(null, false, source));
            }
            options.add(getString(R.string.bot_book_export));
            actions.add(() -> {
                exportBookId = id;
                startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT)
                        .setType("application/octet-stream").addCategory(Intent.CATEGORY_OPENABLE)
                        .putExtra(Intent.EXTRA_TITLE, OpeningBooks.name(this, id)
                                .replaceAll("[^\\p{L}\\p{N}._ -]", "_") + ".bin"), EXPORT_BOOK);
            });
        }
        if (!OpeningBooks.list(this).isEmpty()) {
            options.add(getString(R.string.book_remove_unused));
            actions.add(() -> manageUnusedBooks(null));
        }
        new AlertDialog.Builder(this).setTitle(R.string.bot_book_manage)
                .setItems(options.toArray(new String[0]), (d, w) -> actions.get(w).run())
                .setNegativeButton(android.R.string.cancel, null).show();
    }

    private void manageUnusedBooks(String confirmedId) {
        Context context = getApplicationContext();
        AlertDialog progress = new AlertDialog.Builder(this).setMessage(R.string.bot_book_working)
                .setCancelable(false).show();
        new Thread(() -> {
            try {
                if (confirmedId != null) OpeningBooks.deleteUnused(context, confirmedId);
                List<OpeningBooks.Entry> entries = confirmedId == null ? OpeningBooks.unused(context) : null;
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    progress.dismiss();
                    if (confirmedId != null) {
                        Toast.makeText(this, R.string.book_removed, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (entries.isEmpty()) {
                        Toast.makeText(this, R.string.book_none_unused, Toast.LENGTH_LONG).show();
                        return;
                    }
                    String[] labels = new String[entries.size()];
                    for (int i = 0; i < entries.size(); i++) {
                        OpeningBooks.Entry entry = entries.get(i);
                        labels[i] = entry.name + " · " + entry.id.substring(entry.id.length() - 8);
                    }
                    new AlertDialog.Builder(this).setTitle(R.string.book_remove_unused)
                            .setItems(labels, (dialog, index) -> new AlertDialog.Builder(this)
                                    .setMessage(getString(R.string.book_remove_confirm, labels[index]))
                                    .setNegativeButton(android.R.string.cancel, null)
                                    .setPositiveButton(R.string.book_remove,
                                            (d, w) -> manageUnusedBooks(entries.get(index).id)).show())
                            .setNegativeButton(android.R.string.cancel, null).show();
                });
            } catch (IOException ex) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    progress.dismiss();
                    Toast.makeText(this, R.string.book_remove_failed, Toast.LENGTH_LONG).show();
                });
            }
        }, "unused-opening-books").start();
    }

    private void pickBookFile(int request) {
        startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                .setType("*/*").addCategory(Intent.CATEGORY_OPENABLE), request);
    }

    private void exportBot(Uri uri) {
        Context context = getApplicationContext();
        String slug = bot.slug;
        new Thread(() -> {
            try (java.io.OutputStream out = context.getContentResolver().openOutputStream(uri, "wt")) {
                CustomBots.exportBot(context, slug, out);
                runOnUiThread(() -> Toast.makeText(context, R.string.bot_transfer_exported,
                        Toast.LENGTH_LONG).show());
            } catch (Exception ex) {
                runOnUiThread(() -> Toast.makeText(context, R.string.bot_transfer_export_failed,
                        Toast.LENGTH_LONG).show());
            }
        }, "export-custom-bot").start();
    }

    private void exportBook(Uri uri, String id) {
        Context context = getApplicationContext();
        new Thread(() -> {
            try {
                byte[] bytes = OpeningBooks.readBook(context, id);
                try (java.io.OutputStream out = context.getContentResolver().openOutputStream(uri, "wt")) {
                    if (out == null) throw new IOException("could not open document");
                    out.write(bytes);
                }
                runOnUiThread(() -> Toast.makeText(context, R.string.bot_book_exported, Toast.LENGTH_SHORT).show());
            } catch (IOException | SecurityException ex) {
                runOnUiThread(() -> Toast.makeText(context, R.string.bot_book_export_failed, Toast.LENGTH_LONG).show());
            }
        }, "export-opening-book").start();
    }

    private void bookDialog(Uri uri, boolean binary, OpeningBooks.Source source) {
        bookDialog(uri, binary, source, null);
    }

    private void bookDialog(Uri uri, boolean binary, OpeningBooks.Source source, List<String> draft) {
        LinearLayout form = languageForm();
        ScrollView scroll = new ScrollView(this);
        scroll.addView(form);
        EditText title = field(form, R.string.bot_book_name, 1, false);
        if (source == null) title.setText(R.string.bot_book_untitled);
        else title.setText(OpeningBooks.name(this, bot.book));
        title.selectAll();
        EditText pgn = uri == null ? field(form, R.string.bot_book_pgn_text, 5, false) : null;
        if (pgn != null) {
            pgn.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                    | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
                    | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            pgn.setHint("1. e4 e5 (1... c5 2. Nf3) 2. Nf3 *");
            if (source != null) pgn.setText(source.pgn);
        }
        Spinner color = new Spinner(this);
        EditText depth = null;
        CheckBox uniform = new CheckBox(this);
        if (!binary) {
            label(form, R.string.bot_book_color);
            String[] options = {getString(R.string.bot_book_both), getString(R.string.bot_book_white),
                    getString(R.string.bot_book_black)};
            ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, options);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            color.setAdapter(adapter);
            if (source != null) color.setSelection(source.side);
            form.addView(color);
            help(form, R.string.ux_book_color_help);
            LinearLayout advancedBook = advanced(form, draft == null ? source != null : Boolean.parseBoolean(draft.get(5)));
            depth = field(advancedBook, R.string.bot_book_depth, 1, true);
            depth.setText(source == null ? "24" : String.valueOf(source.plies));
            uniform.setText(R.string.bot_book_uniform);
            uniform.setChecked(source != null && source.uniform);
            help(advancedBook, R.string.ux_book_depth_help);
            palette.check(uniform);
            advancedBook.addView(uniform);
            help(advancedBook, R.string.ux_book_uniform_help);
        }
        final EditText depthInput = depth;
        AlertDialog formDialog = new AlertDialog.Builder(this)
                .setTitle(binary ? R.string.bot_book_pick_bin : R.string.bot_book_pgn_title)
                .setView(scroll).setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.save, null).create();
        formDialog.setOnShowListener(d -> formDialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String name = title.getText().toString().trim();
                    if (name.isEmpty() || name.length() > 60 || name.chars().anyMatch(Character::isISOControl)) {
                        title.setError(getString(R.string.bot_book_name_invalid));
                        return;
                    }
                    String pasted = pgn == null ? null : pgn.getText().toString();
                    if (pasted != null && pasted.trim().isEmpty()) {
                        pgn.setError(getString(R.string.bot_book_pgn_required));
                        return;
                    }
                    int plies = 24;
                    if (depthInput != null) {
                        try {
                            plies = Integer.parseInt(depthInput.getText().toString().trim());
                        } catch (NumberFormatException ignored) {
                            plies = 0;
                        }
                        if (plies < 1 || plies > 200) {
                            depthInput.setError(getString(R.string.bot_book_depth_invalid));
                            return;
                        }
                    }
                    int side = binary ? OpeningBook.BOTH : color.getSelectedItemPosition();
                    runBookJob(formDialog, uri, binary, name, pasted, side, plies, uniform.isChecked());
                }));
        if (pgn != null && depthInput != null) {
            if (draft != null) {
                title.setText(draft.get(0));
                pgn.setText(draft.get(1));
                depthInput.setText(draft.get(2));
                color.setSelection(Integer.parseInt(draft.get(3)));
                uniform.setChecked(Boolean.parseBoolean(draft.get(4)));
            }
            bookDraft.watch(formDialog, () -> {
                if (!formDialog.isShowing()) return null;
                ArrayList<String> values = new ArrayList<>();
                values.add(title.getText().toString());
                values.add(pgn.getText().toString());
                values.add(depthInput.getText().toString());
                values.add(Integer.toString(Math.max(0, color.getSelectedItemPosition())));
                values.add(Boolean.toString(uniform.isChecked()));
                values.add(Boolean.toString(((View) depthInput.getParent()).getVisibility() == View.VISIBLE));
                return values;
            });
        }
        formDialog.show();
    }

    private void runBookJob(AlertDialog form, Uri uri, boolean binary, String name, String pasted,
            int side, int plies, boolean uniform) {
        Context context = getApplicationContext();
        AlertDialog progress = new AlertDialog.Builder(this).setMessage(R.string.bot_book_working)
                .setCancelable(false).create();
        progress.show();
        new Thread(() -> {
            try {
                byte[] bytes;
                OpeningBooks.Source source = null;
                if (binary) {
                    try (InputStream in = context.getContentResolver().openInputStream(uri)) {
                        bytes = OpeningBooks.read(in, OpeningBook.MAX_BYTES);
                    }
                } else {
                    String pgn = pasted;
                    if (uri != null) {
                        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
                            byte[] data = OpeningBooks.read(in, OpeningBook.MAX_PGN);
                            pgn = StandardCharsets.UTF_8.newDecoder()
                                    .decode(java.nio.ByteBuffer.wrap(data)).toString();
                        }
                    }
                    bytes = OpeningBook.fromPgn(pgn, side, plies, uniform);
                    source = new OpeningBooks.Source(pgn, side, plies, uniform);
                }
                int records = OpeningBook.records(bytes);
                OpeningBooks.Entry stored;
                synchronized (CustomBots.class) {
                    stored = OpeningBooks.save(context, name, bytes, source);
                    CustomBots.selectBook(context, bot.slug, stored.id);
                }
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    progress.dismiss();
                    form.dismiss();
                    bot.book = stored.id;
                    updateBookLabel();
                    Toast.makeText(this, getString(R.string.bot_book_saved, records),
                            Toast.LENGTH_LONG).show();
                });
            } catch (Exception ex) {
                String message = ex.getMessage() == null ? "" : ex.getMessage();
                if (message.length() > 160) message = message.substring(0, 160);
                String detail = message;
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    progress.dismiss();
                    new AlertDialog.Builder(this).setTitle(R.string.bot_book_failed)
                            .setMessage(detail).setPositiveButton(android.R.string.ok, null).show();
                });
            }
        }, "opening-book").start();
    }

    private void revealAdvancedGame() {
        if (advancedGame.getVisibility() == View.VISIBLE) return;
        LinearLayout parent = (LinearLayout) advancedGame.getParent();
        parent.getChildAt(parent.indexOfChild(advancedGame) - 1).performClick();
    }

    private String initials(String value) {
        String[] parts = value.trim().split("[ ]+");
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < parts.length && i < 2; i++)
            if (!parts[i].isEmpty()) out.appendCodePoint(parts[i].codePointAt(0));
        return out.toString().toUpperCase(Locale.ROOT);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == EDIT_REPLIES) {
            CustomBots.Bot fresh = CustomBots.find(this, bot.slug);
            if (fresh != null) {
                bot.packs.clear();
                bot.packs.putAll(fresh.packs);
                renderLanguages();
            }
            return;
        }
        if (requestCode == EXPORT_BOT) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null)
                exportBot(data.getData());
            return;
        }
        if (requestCode == EXPORT_BOOK) {
            String id = exportBookId;
            exportBookId = null;
            if (id != null && resultCode == RESULT_OK && data != null && data.getData() != null)
                exportBook(data.getData(), id);
            return;
        }
        if (requestCode == PICK_BOOK || requestCode == PICK_PGN) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null)
                bookDialog(data.getData(), requestCode == PICK_BOOK, null);
            return;
        }
        if (requestCode != PICK_AVATAR || resultCode != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        if (uri == null) return;
        Bitmap art = CustomBots.decodeAvatar(this, uri);
        if (art == null) {
            Toast.makeText(this, R.string.bot_avatar_failed, Toast.LENGTH_SHORT).show();
            return;
        }
        pendingAvatar = CustomBots.square(art);
        preview.setArt(pendingAvatar, initials(bot.name()));
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("editorPage", page);
        state.putBoolean("advancedGame", advancedGame != null && advancedGame.getVisibility() == View.VISIBLE);
        state.putString("exportBookId", exportBookId);
        bookDraft.save(state);
    }
}
