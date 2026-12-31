package com.archos.mediacenter.video.leanback;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.View;

import java.util.Map;
import java.util.TreeMap;

/** Counts the separate rectangles and lines a page is drawn with, by the class that draws them (#340). */
public final class CountingCanvas extends Canvas
{
    public final Map<String, Integer> by = new TreeMap<>();
    public int all;

    private CountingCanvas(Bitmap onto)
    {
        super(onto);
    }

    /** One drawing of this page, as it stands. */
    public static CountingCanvas of(View page)
    {
        Bitmap onto = Bitmap.createBitmap(page.getWidth(), page.getHeight(), Bitmap.Config.ARGB_8888);
        CountingCanvas counted = new CountingCanvas(onto);
        page.draw(counted);
        onto.recycle();
        return counted;
    }

    private void count()
    {
        all++;
        for (StackTraceElement call : new Throwable().getStackTrace())
        {
            boolean ours = call.getClassName().startsWith("com.archos.") || call.getClassName().startsWith("androidx.");
            if (ours && !call.getClassName().equals(CountingCanvas.class.getName()))
            {
                by.merge(call.getClassName().replaceAll(".*\\.", "") + ":" + call.getLineNumber(), 1, Integer::sum);
                return;
            }
        }
        by.merge("Android", 1, Integer::sum);
    }

    @Override
    public void drawRect(float left, float top, float right, float bottom, Paint paint)
    {
        count();
        super.drawRect(left, top, right, bottom, paint);
    }

    @Override
    public void drawRect(Rect area, Paint paint)
    {
        count();
        super.drawRect(area, paint);
    }

    @Override
    public void drawRect(RectF area, Paint paint)
    {
        count();
        super.drawRect(area, paint);
    }

    @Override
    public void drawLine(float startX, float startY, float stopX, float stopY, Paint paint)
    {
        count();
        super.drawLine(startX, startY, stopX, stopY, paint);
    }
}
