package com.archos.mediacenter.video.diagnostics;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Choreographer;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.inspector.WindowInspector;
import android.widget.TextView;

import androidx.annotation.RequiresApi;

import com.archos.mediacenter.video.R;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * What happens between two of the robot's looks (the test expansion): every move of the focus, how long nothing had
 * it, and how long each frame kept the screen waiting. Asked "watch" it starts afresh; asked "watched" it writes down
 * what it saw and goes on. Everything runs on the screen's own thread, as focus and frames do.
 */
@RequiresApi(29)
final class HealthWatch
{
    private static final String FILE = "health-watch.json";
    private static final int KEPT = 6000;
    private static final long LOOK_MS = 60;
    /** A page may take a moment to hand the focus over; longer than this and the remote points at nothing. */
    private static final long LOST_MS = 400;
    private static final long SLOW_FRAME_MS = 100;
    private static final long FROZEN_FRAME_MS = 700;

    private static final Handler SCREEN = new Handler(Looper.getMainLooper());
    private static final Deque<JSONObject> SEEN = new ArrayDeque<>();
    private static final Set<View> WATCHED = Collections.newSetFromMap(new WeakHashMap<>());
    private static boolean watching;
    private static long nothingSince;
    private static boolean told;
    private static long lastFrame;
    private static int frames;
    private static int slow;
    private static int frozen;
    private static long longest;

    private HealthWatch()
    {
    }

    static JSONObject start() throws JSONException
    {
        SEEN.clear();
        nothingSince = 0;
        told = false;
        frames = 0;
        slow = 0;
        frozen = 0;
        longest = 0;
        if (!watching)
        {
            watching = true;
            SCREEN.post(HealthWatch::look);
            Choreographer.getInstance().postFrameCallback(HealthWatch::frame);
        }
        return new JSONObject().put("watching", true).put("at", SystemClock.uptimeMillis());
    }

    static JSONObject written(Context context) throws JSONException, IOException
    {
        JSONObject all = new JSONObject()
                             .put("seen", new JSONArray(SEEN))
                             .put("frames", frames)
                             .put("slow", slow)
                             .put("frozen", frozen)
                             .put("longest_ms", longest);
        SEEN.clear();
        try (FileOutputStream file = context.openFileOutput(FILE, Context.MODE_PRIVATE))
        {
            file.write(all.toString().getBytes(StandardCharsets.UTF_8));
        }
        return new JSONObject().put("written", true);
    }

    /** New windows are joined, and a window in front with nothing under the remote is timed. */
    private static void look()
    {
        View front = null;
        for (View window : WindowInspector.getGlobalWindowViews())
        {
            if (WATCHED.add(window))
                window.getViewTreeObserver().addOnGlobalFocusChangeListener(joined(window));
            if (window.hasWindowFocus())
                front = window;
        }
        long now = SystemClock.uptimeMillis();
        if (front == null || front.findFocus() != null)
        {
            if (told)
                note("found", "nothing_for_ms", now - nothingSince);
            nothingSince = 0;
            told = false;
        }
        else if (nothingSince == 0)
            nothingSince = now;
        else if (!told && now - nothingSince > LOST_MS)
        {
            told = true;
            note("lost", "nothing_for_ms", now - nothingSince);
        }
        SCREEN.postDelayed(HealthWatch::look, LOOK_MS);
    }

    private static ViewTreeObserver.OnGlobalFocusChangeListener joined(View window)
    {
        return (from, to) -> {
            try
            {
                keep(new JSONObject()
                         .put("what", "focus")
                         .put("at", SystemClock.uptimeMillis())
                         .put("page", Diagnostics.openPage())
                         .put("front", window.hasWindowFocus())
                         .put("from", name(from))
                         .put("to", name(to)));
            }
            catch (JSONException impossible)
            {
                throw new IllegalStateException(impossible);
            }
        };
    }

    /** The time from one frame to the next, while something moves: at rest Android sends them all the same. */
    private static void frame(long nanos)
    {
        long now = nanos / 1_000_000;
        long took = lastFrame == 0 ? 0 : now - lastFrame;
        lastFrame = now;
        frames++;
        longest = Math.max(longest, took);
        if (took >= SLOW_FRAME_MS)
            slow++;
        if (took >= FROZEN_FRAME_MS)
        {
            frozen++;
            note("frozen", "ms", took);
        }
        Choreographer.getInstance().postFrameCallback(HealthWatch::frame);
    }

    private static void note(String what, String fact, long value)
    {
        try
        {
            keep(new JSONObject()
                     .put("what", what)
                     .put("at", SystemClock.uptimeMillis())
                     .put("page", Diagnostics.openPage())
                     .put("screen", Diagnostics.screenNow())
                     .put(fact, value));
        }
        catch (JSONException impossible)
        {
            throw new IllegalStateException(impossible);
        }
    }

    private static void keep(JSONObject one)
    {
        if (SEEN.size() >= KEPT)
            SEEN.removeFirst();
        SEEN.addLast(one);
    }

    private static String name(View view)
    {
        if (view == null)
            return "";
        Object semantic = view.getTag(R.id.preview_diagnostic_semantic);
        if (semantic instanceof String)
            return (String) semantic;
        if (view.getTag() instanceof String)
            return (String) view.getTag();
        if (view instanceof TextView && ((TextView) view).length() > 0)
            return ((TextView) view).getText().toString();
        return view.getClass().getSimpleName();
    }
}
