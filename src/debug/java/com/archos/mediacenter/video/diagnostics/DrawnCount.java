package com.archos.mediacenter.video.diagnostics;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inspector.WindowInspector;
import android.widget.ImageView;

import androidx.annotation.RequiresApi;

import com.archos.mediacenter.video.foundation.DoubleRingDrawable;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Map;
import java.util.TreeMap;
import java.util.WeakHashMap;

/**
 * What the app's windows draw (#340): how often each has been drawn since the first time of asking, how many separate
 * rectangles, lines and pictures one drawing takes and whose they are, and which loading rings turn.
 */
@RequiresApi(29)
final class DrawnCount extends Canvas
{
    private static final Map<View, int[]> DRAWN = new WeakHashMap<>();

    private final Map<String, Integer> by = new TreeMap<>();
    private int all;

    private DrawnCount(Bitmap onto)
    {
        super(onto);
    }

    static JSONObject told() throws JSONException
    {
        JSONArray windows = new JSONArray();
        for (View window : WindowInspector.getGlobalWindowViews())
        {
            windows.put(of(window));
        }
        return new JSONObject().put("windows", windows);
    }

    private static JSONObject of(View window) throws JSONException
    {
        CharSequence title = ((WindowManager.LayoutParams) window.getLayoutParams()).getTitle();
        JSONObject told = new JSONObject()
                              .put("name", String.valueOf(title).replaceAll(".*\\.", ""))
                              .put("seen", window.getWindowVisibility() == View.VISIBLE)
                              .put("times", times(window));
        JSONArray rings = new JSONArray();
        rings(window, rings);
        told.put("rings", rings);
        if (window.getWidth() <= 0 || window.getHeight() <= 0)
            return told;
        Bitmap onto = Bitmap.createBitmap(window.getWidth(), window.getHeight(), Bitmap.Config.ARGB_8888);
        DrawnCount counted = new DrawnCount(onto);
        int[] times = DRAWN.get(window).clone();
        try
        {
            window.draw(counted);
        }
        catch (RuntimeException cut)
        {
            told.put("cut", String.valueOf(cut.getMessage()));
        }
        DRAWN.get(window)[0] = times[0];
        onto.recycle();
        return told.put("shapes", counted.all).put("by", new JSONObject(counted.by));
    }

    private static int times(View window)
    {
        int[] known = DRAWN.get(window);
        if (known != null)
            return known[0];
        int[] counted = new int[1];
        DRAWN.put(window, counted);
        window.getViewTreeObserver().addOnDrawListener(() -> counted[0]++);
        return 0;
    }

    private static void rings(View view, JSONArray into)
    {
        Drawable picture = view instanceof ImageView ? ((ImageView) view).getDrawable() : null;
        for (Drawable one : new Drawable[] {view.getBackground(), view.getForeground(), picture})
        {
            if (one instanceof DoubleRingDrawable && ((DoubleRingDrawable) one).isRunning())
                into.put((view.isShown() ? "shown " : "hidden ") + place(view));
        }
        if (!(view instanceof ViewGroup))
            return;
        for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
        {
            rings(((ViewGroup) view).getChildAt(i), into);
        }
    }

    /** The nearest names above a view: its tags, or what kind it is. */
    private static String place(View view)
    {
        StringBuilder names = new StringBuilder();
        Object at = view;
        for (int i = 0; i < 5 && at instanceof View; i++)
        {
            Object tag = ((View) at).getTag();
            names.append(tag instanceof String ? (String) tag : at.getClass().getSimpleName()).append(" < ");
            at = ((View) at).getParent();
        }
        return names.toString();
    }

    private void count()
    {
        all++;
        for (StackTraceElement call : new Throwable().getStackTrace())
        {
            String whose = call.getClassName();
            if (whose.startsWith("com.archos.") && !whose.equals(DrawnCount.class.getName()))
            {
                by.merge(whose.replaceAll(".*\\.", "") + ":" + call.getLineNumber(), 1, Integer::sum);
                return;
            }
        }
        by.merge("Android", 1, Integer::sum);
    }

    @Override
    public void drawRect(float left, float top, float right, float bottom, Paint paint)
    {
        count();
    }

    @Override
    public void drawRect(Rect area, Paint paint)
    {
        count();
    }

    @Override
    public void drawRect(RectF area, Paint paint)
    {
        count();
    }

    @Override
    public void drawLine(float startX, float startY, float stopX, float stopY, Paint paint)
    {
        count();
    }

    // The graphics chip's own pictures can't be drawn by hand; counting them is enough.

    @Override
    public void drawBitmap(Bitmap picture, float left, float top, Paint paint)
    {
        count();
    }

    @Override
    public void drawBitmap(Bitmap picture, Rect from, RectF to, Paint paint)
    {
        count();
    }

    @Override
    public void drawBitmap(Bitmap picture, Rect from, Rect to, Paint paint)
    {
        count();
    }

    @Override
    public void drawBitmap(Bitmap picture, Matrix matrix, Paint paint)
    {
        count();
    }
}
