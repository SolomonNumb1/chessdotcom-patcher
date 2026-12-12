package local.botpatcher;

import android.content.Context;
import android.graphics.*;
import android.view.View;

final class Avatar extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Palette palette;
    private Bitmap art;
    private String initials;

    Avatar(Context c, Palette palette) {
        super(c);
        this.palette = palette;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    void setArt(Bitmap bitmap, String fallback) {
        art = bitmap;
        initials = fallback;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        float x = getWidth() / 2f, y = getHeight() / 2f, rad = Math.min(x, y);
        p.setShader(null);
        p.setColor(palette.active);
        c.drawCircle(x, y, rad, p);
        if (art != null) {
            float scale = Math.max(2 * rad / art.getWidth(), 2 * rad / art.getHeight());
            BitmapShader shader =
                    new BitmapShader(art, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            Matrix m = new Matrix();
            m.setScale(scale, scale);
            m.postTranslate(x - art.getWidth() * scale / 2, y - art.getHeight() * scale / 2);
            shader.setLocalMatrix(m);
            p.setShader(shader);
            c.drawCircle(x, y, rad, p);
            p.setShader(null);
        } else if (initials != null) {
            p.setColor(palette.onActive);
            p.setTypeface(Typeface.create("sans-serif-medium", 0));
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(rad * .78f);
            Paint.FontMetrics f = p.getFontMetrics();
            c.drawText(initials, x, y - (f.ascent + f.descent) / 2, p);
        }
    }
}
