package com.archos.mediacenter.video.leanback;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

/**
 * The open tab's underline on a tab row (RULES §3): bright while the remote is below the row, dull while it is on the
 * row. Drawn along the bottom of the tab, on the row's own faint line.
 */
public final class TabUnderline extends Drawable
{
    public static final int BRIGHT = 0xFFFFFFFF;
    public static final int DULL = 0x59FFFFFF;

    private final Paint paint = new Paint();
    private final int height;
    private final int top;

    public TabUnderline(int colour, int height)
    {
        this(colour, height, -1);
    }

    /** R208: the underline {@code top} px below the tab's top (12 px under its word); -1 for the tab's foot. */
    public TabUnderline(int colour, int height, int top)
    {
        paint.setColor(colour);
        this.height = Math.max(1, height);
        this.top = top;
    }

    @Override
    public void draw(Canvas canvas)
    {
        Rect bounds = getBounds();
        int from = bounds.bottom - height;
        if (top >= 0)
            from = Math.min(from, bounds.top + top);
        canvas.drawRect(bounds.left, from, bounds.right, from + height, paint);
    }

    @Override
    public void setAlpha(int alpha)
    {
        paint.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(ColorFilter filter)
    {
        paint.setColorFilter(filter);
    }

    @Override
    public int getOpacity()
    {
        return PixelFormat.TRANSLUCENT;
    }
}
