package com.archos.mediacenter.video.leanback;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import com.archos.mediacenter.video.leanback.adapter.object.Box;

/** The line drawing beside a place films are kept: lists, a network share or a drive. */
final class StorageIcon extends Drawable
{
    final Box.ID id;
    final Paint paint = new Paint(3);

    StorageIcon(Box.ID id)
    {
        this.id = id;
        paint.setColor(0xffb7d7f5);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.7f);
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override
    public void draw(Canvas c)
    {
        c.save();
        c.translate(getBounds().left, getBounds().top);
        c.scale(getBounds().width() / 32f, getBounds().height() / 32f);
        if (id == Box.ID.VIDEOS_BY_LISTS)
        {
            for (int y = 7; y < 29; y += 8)
            {
                c.drawCircle(4, y, 1, paint);
                c.drawLine(10, y, 29, y, paint);
            }
        }
        else if (id == Box.ID.NETWORK)
        {
            for (int y = 3; y < 25; y += 14)
            {
                c.drawRoundRect(2, y, 30, y + 10, 2, 2, paint);
                c.drawCircle(7, y + 5, 1, paint);
            }
        }
        else
        {
            c.drawRoundRect(4, 5, 28, 27, 3, 3, paint);
            c.drawLine(4, 20, 28, 20, paint);
            c.drawCircle(23, 24, 1, paint);
        }
        c.restore();
    }

    @Override
    public void setAlpha(int a)
    {
        paint.setAlpha(a);
    }

    @Override
    public void setColorFilter(ColorFilter f)
    {
        paint.setColorFilter(f);
    }

    @Override
    @SuppressWarnings("deprecation") // every drawable still has to answer this
    public int getOpacity()
    {
        return PixelFormat.TRANSLUCENT;
    }
}
