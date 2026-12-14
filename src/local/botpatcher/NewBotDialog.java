package local.botpatcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;
import java.io.IOException;
import java.util.function.Consumer;
import local.botpatcher.preview.R;

/** The live form belongs to one Activity. Only its draft survives recreation. */
final class NewBotDialog {
    private final Activity host;
    private final AlertDialog dialog;
    private final EditText name, rating;
    private final Avatar preview;
    private Bitmap avatar;
    private Uri avatarUri;

    NewBotDialog(Activity host, Palette palette, Bundle draft, Bitmap retained,
            Runnable pickAvatar, Consumer<CustomBots.Bot> created) {
        this.host = host;
        LinearLayout form = new LinearLayout(host);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(4), dp(20), dp(4));
        name = field(form, palette, R.string.bot_name,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        rating = field(form, palette, R.string.bot_rating_label, InputType.TYPE_CLASS_NUMBER);
        rating.setText(String.valueOf(CustomBots.DEFAULT_RATING));

        LinearLayout art = new LinearLayout(host);
        art.setOrientation(LinearLayout.HORIZONTAL);
        art.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams artParams = new LinearLayout.LayoutParams(-1, -2);
        artParams.topMargin = dp(10);
        form.addView(art, artParams);
        preview = new Avatar(host, palette);
        preview.setArt(CustomBots.placeholder("?"), "?");
        art.addView(preview, new LinearLayout.LayoutParams(dp(56), dp(56)));
        Button photo = new Button(host);
        photo.setText(R.string.bot_avatar);
        palette.button(photo, 0);
        LinearLayout.LayoutParams photoParams = new LinearLayout.LayoutParams(0, -2, 1);
        photoParams.setMarginStart(dp(12));
        art.addView(photo, photoParams);
        photo.setOnClickListener(v -> pickAvatar.run());

        if (draft != null) {
            name.setText(draft.getString("name", ""));
            rating.setText(draft.getString("rating", ""));
            EditText focus = draft.getBoolean("ratingFocused") ? rating : name;
            focus.requestFocus();
            focus.setSelection(Math.max(0, Math.min(focus.length(), draft.getInt("cursor"))));
            String photoUri = draft.getString("avatarUri");
            if (photoUri != null) {
                // Rotation keeps the bitmap; after process death reopen the selected document.
                if (retained == null) setAvatar(Uri.parse(photoUri));
                else {
                    avatarUri = Uri.parse(photoUri);
                    avatar = retained;
                    preview.setArt(avatar, "?");
                }
            }
        }
        dialog = new AlertDialog.Builder(host)
                .setTitle(R.string.create_bot)
                .setView(form)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.create, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> save(created)));
    }

    private int dp(int value) {
        return Math.round(value * host.getResources().getDisplayMetrics().density);
    }

    private EditText field(LinearLayout form, Palette palette, int hint, int type) {
        EditText field = new EditText(host);
        field.setHint(hint);
        field.setInputType(type);
        field.setSingleLine(true);
        palette.field(field);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(6);
        form.addView(field, lp);
        return field;
    }

    void show(Runnable closed) {
        dialog.setOnDismissListener(d -> closed.run());
        dialog.show();
    }

    boolean isShowing() { return dialog.isShowing(); }
    void dismiss() { dialog.dismiss(); }
    Bitmap avatar() { return avatar; }

    Bundle snapshot() {
        Bundle draft = new Bundle();
        draft.putString("name", name.getText().toString());
        draft.putString("rating", rating.getText().toString());
        draft.putBoolean("ratingFocused", rating.hasFocus());
        draft.putInt("cursor", (rating.hasFocus() ? rating : name).getSelectionStart());
        if (avatarUri != null) draft.putString("avatarUri", avatarUri.toString());
        return draft;
    }

    void setAvatar(Uri uri) {
        Bitmap image = CustomBots.decodeAvatar(host, uri);
        if (image == null) {
            Toast.makeText(host, R.string.bot_avatar_failed, Toast.LENGTH_SHORT).show();
            return;
        }
        avatarUri = uri;
        avatar = image;
        preview.setArt(image, "?");
    }

    private void save(Consumer<CustomBots.Bot> created) {
        CustomBots.Bot bot;
        try {
            int level = Integer.parseInt(rating.getText().toString().trim());
            bot = CustomBots.create(host, name.getText().toString(), level, null, null, avatar);
        } catch (IOException | RuntimeException invalid) {
            Toast.makeText(host, R.string.bot_invalid, Toast.LENGTH_SHORT).show();
            return;
        }
        dialog.dismiss();
        created.accept(bot);
    }
}
