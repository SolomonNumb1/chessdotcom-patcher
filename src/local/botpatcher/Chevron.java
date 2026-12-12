package local.botpatcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

final class Chevron extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final boolean expanded;

    Chevron(Context c, int color, boolean open) {
        super(c);
        expanded = open;
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeWidth(c.getResources().getDisplayMetrics().density * 2);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    protected void onDraw(Canvas c) {
        float x = getWidth() / 2f, y = getHeight() / 2f, d = Math.min(x, y) * .42f;
        Path path = new Path();
        path.moveTo(x - d, y + (expanded ? d / 2 : -d / 2));
        path.lineTo(x, y + (expanded ? -d / 2 : d / 2));
        path.lineTo(x + d, y + (expanded ? d / 2 : -d / 2));
        c.drawPath(path, p);
    }
}
