package com.archos.mediacenter.video.leanback.details;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/**
 * P38 (owner, 27 Nov; DETAILS.md › Extras tab, `details-v3/tv/18`): the red play mark on every Extras card, the size
 * of the streaming logos on More Like This. A red rounded box with a white play triangle, drawn (no image asset).
 */
final class YouTubeMark extends Drawable
{
    static final int RED = 0xFFFF0033;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path triangle = new Path();

    @Override
    public void draw(Canvas canvas)
    {
        Rect b = getBounds();
        float height = b.width() * 0.7f;
        float top = b.centerY() - height / 2f;
        RectF box = new RectF(b.left, top, b.right, top + height);
        paint.setColor(RED);
        canvas.drawRoundRect(box, height * 0.28f, height * 0.28f, paint);
        float side = height * 0.42f;
        float left = b.centerX() - side * 0.35f;
        triangle.reset();
        triangle.moveTo(left, b.centerY() - side / 2f);
        triangle.lineTo(left + side * 0.87f, b.centerY());
        triangle.lineTo(left, b.centerY() + side / 2f);
        triangle.close();
        paint.setColor(0xFFFFFFFF);
        canvas.drawPath(triangle, paint);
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
