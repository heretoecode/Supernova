package com.archos.mediacenter.video.diagnostics;

import android.content.Context;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.inspector.WindowInspector;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.RequiresApi;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Grey cards (the test expansion, check 61): how long each card on the screen went without its picture, from coming
 * into sight to the picture standing there, and how many were grey at once. Asked "cards" it starts afresh; asked
 * "carded" it writes down what it saw. It looks at the views themselves, so it sees what the owner sees.
 */
@RequiresApi(29)
final class HealthCards
{
    private static final String FILE = "health-cards.json";
    private static final long LOOK_MS = 50;
    private static final int KEPT = 4000;
    /** Smaller pictures are icons and logos. */
    private static final int LEAST_WIDE = 90;
    private static final int LEAST_TALL = 130;

    private static final Handler SCREEN = new Handler(Looper.getMainLooper());
    private static final Map<ImageView, Long> GREY = new IdentityHashMap<>();
    private static final Map<ImageView, Boolean> SEEN = new IdentityHashMap<>();
    private static JSONArray waits = new JSONArray();
    private static boolean watching;
    private static int cards;
    private static int most;
    private static long longLooks;
    private static long last;

    private HealthCards()
    {
    }

    static JSONObject start() throws JSONException
    {
        GREY.clear();
        SEEN.clear();
        waits = new JSONArray();
        cards = 0;
        most = 0;
        longLooks = 0;
        last = SystemClock.uptimeMillis();
        if (!watching)
        {
            watching = true;
            SCREEN.post(HealthCards::look);
        }
        return new JSONObject().put("watching", true);
    }

    static JSONObject written(Context context) throws JSONException, IOException
    {
        JSONArray still = new JSONArray();
        long now = SystemClock.uptimeMillis();
        for (Map.Entry<ImageView, Long> one : GREY.entrySet())
            still.put(told(one.getKey(), now - one.getValue()));
        JSONObject all = new JSONObject()
                             .put("cards", cards)
                             .put("waits", waits)
                             .put("still_grey", still)
                             .put("most_at_once", most)
                             .put("longest_between_looks_ms", longLooks);
        try (FileOutputStream file = context.openFileOutput(FILE, Context.MODE_PRIVATE))
        {
            file.write(all.toString().getBytes(StandardCharsets.UTF_8));
        }
        return new JSONObject().put("written", true);
    }

    private static void look()
    {
        long now = SystemClock.uptimeMillis();
        longLooks = Math.max(longLooks, now - last);
        last = now;
        Map<ImageView, Boolean> here = new IdentityHashMap<>();
        for (View window : WindowInspector.getGlobalWindowViews())
            if (window.isShown())
                pictures(window, here);
        try
        {
            compare(here, now);
        }
        catch (JSONException impossible)
        {
            throw new IllegalStateException(impossible);
        }
        SCREEN.postDelayed(HealthCards::look, LOOK_MS);
    }

    private static void compare(Map<ImageView, Boolean> here, long now) throws JSONException
    {
        for (Iterator<Map.Entry<ImageView, Long>> all = GREY.entrySet().iterator(); all.hasNext();)
        {
            Map.Entry<ImageView, Long> one = all.next();
            Boolean grey = here.get(one.getKey());
            if (grey != null && grey)
                continue;
            // Filled, or scrolled away without ever having been: both were looked at grey for this long
            if (waits.length() < KEPT)
                waits.put(told(one.getKey(), now - one.getValue()).put("filled", grey != null));
            all.remove();
        }
        SEEN.keySet().retainAll(here.keySet());
        for (Map.Entry<ImageView, Boolean> one : here.entrySet())
        {
            if (SEEN.put(one.getKey(), true) == null)
                cards++;
            if (one.getValue() && !GREY.containsKey(one.getKey()))
                GREY.put(one.getKey(), now);
        }
        most = Math.max(most, GREY.size());
    }

    /** Every picture on the screen big enough to be a card's own, and whether it is still empty. */
    private static void pictures(View view, Map<ImageView, Boolean> into)
    {
        if (view.getVisibility() != View.VISIBLE || view.getAlpha() == 0)
            return;
        if (view instanceof ImageView && view.getWidth() >= LEAST_WIDE && view.getHeight() >= LEAST_TALL)
        {
            Rect seen = new Rect();
            // A sliver at the edge of the page is not looked at
            if (view.getGlobalVisibleRect(seen) && seen.width() * 2 > view.getWidth()
                && seen.height() * 2 > view.getHeight())
                into.put((ImageView) view, empty(((ImageView) view).getDrawable()));
        }
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
                pictures(((ViewGroup) view).getChildAt(i), into);
    }

    private static boolean empty(Drawable picture)
    {
        return picture == null || picture instanceof ColorDrawable || picture instanceof GradientDrawable;
    }

    private static JSONObject told(ImageView picture, long ms) throws JSONException
    {
        return new JSONObject()
                   .put("ms", ms)
                   .put("page", Diagnostics.openPage())
                   .put("card", words(picture));
    }

    /** The title beside a picture: the first words in the nearest thing around it that has any. */
    private static String words(View view)
    {
        ViewParent around = view.getParent();
        for (int up = 0; up < 3 && around instanceof ViewGroup; up++)
        {
            String found = first((ViewGroup) around);
            if (!found.isEmpty())
                return found;
            around = around.getParent();
        }
        return "";
    }

    private static String first(ViewGroup group)
    {
        for (int i = 0; i < group.getChildCount(); i++)
        {
            View child = group.getChildAt(i);
            if (child instanceof TextView && ((TextView) child).length() > 0)
                return ((TextView) child).getText().toString();
            String deeper = child instanceof ViewGroup ? first((ViewGroup) child) : "";
            if (!deeper.isEmpty())
                return deeper;
        }
        return "";
    }
}
