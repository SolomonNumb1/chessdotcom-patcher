package local.botpatcher;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.view.View;
import android.view.WindowInsetsController;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;

final class Palette {
    private final Activity host;
    final boolean dark;
    final int surface,
            surfaceVariant,
            text,
            secondaryText,
            line,
            primary,
            onPrimary,
            active,
            onActive;

    Palette(Activity host) {
        this.host = host;
        dark =
                (host.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                        == Configuration.UI_MODE_NIGHT_YES;
        surface = tone("neutral1", dark ? 900 : 10, dark ? 0xff141218 : 0xfffffbfe);
        surfaceVariant = tone("neutral2", dark ? 800 : 100, dark ? 0xff27232e : 0xfff0edf4);
        text = tone("neutral1", dark ? 100 : 900, dark ? 0xffe6e1e9 : 0xff1d1b20);
        secondaryText = tone("neutral2", dark ? 200 : 700, dark ? 0xffcac4d0 : 0xff49454f);
        line = tone("neutral2", dark ? 600 : 400, dark ? 0xff615b6a : 0xff857f8b);
        primary = tone("accent1", dark ? 200 : 600, dark ? 0xffd0bcff : 0xff6750a4);
        onPrimary = tone("accent1", dark ? 800 : 0, dark ? 0xff381e72 : Color.WHITE);
        active = tone("accent2", dark ? 700 : 100, dark ? 0xff453953 : 0xffe8def8);
        onActive = tone("accent2", dark ? 100 : 900, dark ? 0xffe8def8 : 0xff1d192b);
    }

    private int tone(String palette, int shade, int fallback) {
        if (Build.VERSION.SDK_INT < 31) return fallback;
        int id =
                host.getResources()
                        .getIdentifier("system_" + palette + "_" + shade, "color", "android");
        return id == 0 ? fallback : host.getColor(id);
    }

    private int dp(int d) {
        return Math.round(d * host.getResources().getDisplayMetrics().density);
    }

    private GradientDrawable shape(int color, int radius, boolean outline) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        if (outline) d.setStroke(dp(1), line);
        return d;
    }

    private Drawable touch(int color, int radius, boolean border, int foreground) {
        return new RippleDrawable(
                ColorStateList.valueOf((foreground & 0x00ffffff) | 0x21000000),
                shape(color, radius, border),
                shape(Color.WHITE, radius, false));
    }

    private ColorStateList colors(int normal) {
        return new ColorStateList(
                new int[][] {new int[] {-android.R.attr.state_enabled}, new int[] {}},
                new int[] {(normal & 0x00ffffff) | 0x5c000000, normal});
    }

    void window() {
        host.getWindow().setStatusBarColor(surface);
        host.getWindow().setNavigationBarColor(surface);
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController c = host.getWindow().getInsetsController();
            if (c != null) {
                int flags =
                        WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                                | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                c.setSystemBarsAppearance(dark ? 0 : flags, flags);
            }
        } else {
            host.getWindow()
                    .getDecorView()
                    .setSystemUiVisibility(
                            dark
                                    ? 0
                                    : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                                            | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        }
    }

    void text(TextView view, boolean subdued) {
        view.setTextColor(subdued ? secondaryText : text);
    }

    void button(Button view, int kind) {
        boolean main = kind == 1, selected = kind == 2, tab = kind == 3;
        int bg = main ? primary : selected ? active : tab ? surface : Color.TRANSPARENT;
        int fg = main ? onPrimary : selected ? onActive : tab ? text : primary;
        view.setTextColor(colors(fg));
        view.setAllCaps(false);
        view.setMinHeight(dp(48));
        view.setMinimumHeight(dp(48));
        view.setElevation(0f);
        view.setStateListAnimator(null);
        view.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        view.setBackground(touch(bg, 24, selected || tab, fg));
        view.setPadding(dp(10), dp(7), dp(10), dp(7));
    }

    void panel(View view) {
        view.setBackground(shape(surfaceVariant, 18, false));
    }

    void tile(View view) {
        view.setBackground(touch(surfaceVariant, 16, false, primary));
    }

    Drawable listTouch() {
        return touch(Color.TRANSPARENT, 12, false, primary);
    }

    void field(EditText view) {
        view.setBackground(shape(surface, 12, true));
        view.setTextColor(text);
        view.setHintTextColor(secondaryText);
        view.setMinHeight(dp(48));
        view.setPadding(dp(14), dp(9), dp(14), dp(9));
    }

    void check(CheckBox view) {
        view.setTextColor(colors(text));
        view.setMinHeight(dp(48));
        view.setButtonTintList(
                new ColorStateList(
                        new int[][] {
                            new int[] {-android.R.attr.state_enabled},
                            new int[] {android.R.attr.state_checked},
                            new int[] {}
                        },
                        new int[] {(line & 0x00ffffff) | 0x65000000, primary, secondaryText}));
        view.setBackground(touch(Color.TRANSPARENT, 12, false, text));
        view.setPadding(dp(6), 0, dp(8), 0);
    }
}
