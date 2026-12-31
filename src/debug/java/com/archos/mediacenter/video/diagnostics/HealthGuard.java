package com.archos.mediacenter.video.diagnostics;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.StrictMode;
import android.os.SystemClock;
import android.view.View;

import androidx.annotation.RequiresApi;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Work on the wrong thread and screens that never go away (the test expansion, check 52). Asked "guard" it starts to
 * keep watch: files and network used on the screen's own thread, with the line of the app that did it; anything there
 * that takes long, with what it was doing; and every screen that was closed. Asked "guarded" it writes down what it
 * saw, and which closed screens are still held in memory.
 */
@RequiresApi(29)
final class HealthGuard
{
    private static final String FILE = "health-guard.json";
    private static final String APP = "com.archos.";
    private static final long LONG_MS = 200;
    private static final long SAMPLE_MS = 100;
    private static final int KINDS = 400;
    private static final int LINES = 14;

    private static final Map<String, JSONObject> DISK = new LinkedHashMap<>();
    private static final Map<String, JSONObject> WORK = new LinkedHashMap<>();
    private static final List<Closed> CLOSED = new ArrayList<>();
    private static Handler sampler;
    private static volatile long began;
    private static volatile StackTraceElement[] during;

    private HealthGuard()
    {
    }

    static JSONObject start(Context context) throws JSONException
    {
        synchronized (DISK)
        {
            DISK.clear();
            WORK.clear();
        }
        if (sampler == null)
        {
            ((Application) context.getApplicationContext()).registerActivityLifecycleCallbacks(new Screens());
            HandlerThread thread = new HandlerThread("health-guard");
            thread.start();
            sampler = new Handler(thread.getLooper());
            new Handler(Looper.getMainLooper()).post(HealthGuard::keepWatch);
        }
        return new JSONObject().put("guarding", true);
    }

    /** On the screen's own thread: StrictMode's rules are a thread's own. */
    private static void keepWatch()
    {
        StrictMode.setThreadPolicy(new StrictMode.ThreadPolicy.Builder()
                                       .detectDiskReads()
                                       .detectDiskWrites()
                                       .detectNetwork()
                                       .penaltyListener(Runnable::run, broken -> {
                                           String kind = broken.getClass().getSimpleName().replace("Violation", "");
                                           add(DISK, kind, broken.getStackTrace(), 0);
                                       })
                                       .build());
        Looper.getMainLooper().setMessageLogging(line -> {
            if (line.startsWith(">"))
                begun();
            else
                ended();
        });
    }

    private static void begun()
    {
        during = null;
        began = SystemClock.uptimeMillis();
        sampler.postDelayed(HealthGuard::sample, SAMPLE_MS);
    }

    private static void ended()
    {
        sampler.removeCallbacksAndMessages(null);
        long took = SystemClock.uptimeMillis() - began;
        StackTraceElement[] doing = during;
        began = 0;
        if (took >= LONG_MS && doing != null)
            add(WORK, "long", doing, took);
    }

    /** What the screen's thread is doing when it has been at one thing for a while. */
    private static void sample()
    {
        if (began != 0 && during == null)
            during = Looper.getMainLooper().getThread().getStackTrace();
    }

    /** One more of the same kind: known by the first line of the app's own code in it. */
    private static void add(Map<String, JSONObject> into, String kind, StackTraceElement[] stack, long took)
    {
        String own = "";
        JSONArray lines = new JSONArray();
        for (StackTraceElement line : stack)
        {
            boolean ours = line.getClassName().startsWith(APP) && !line.getClassName().contains(".Health");
            if (ours && own.isEmpty())
                own = line.getClassName() + "." + line.getMethodName();
            if (lines.length() < LINES || ours && lines.length() < 2 * LINES)
                lines.put(line.toString());
            if (line.getClassName().endsWith(".HealthProbe"))
                return;
        }
        String key = kind + " " + own;
        synchronized (DISK)
        {
            try
            {
                JSONObject one = into.get(key);
                if (one == null)
                {
                    if (into.size() >= KINDS)
                        return;
                    one = new JSONObject()
                              .put("kind", kind)
                              .put("own", own)
                              .put("page", Diagnostics.openPage())
                              .put("times", 0)
                              .put("longest_ms", 0)
                              .put("stack", lines);
                    into.put(key, one);
                }
                one.put("times", one.getInt("times") + 1);
                if (took > one.getLong("longest_ms"))
                    one.put("longest_ms", took).put("stack", lines).put("page", Diagnostics.openPage());
            }
            catch (JSONException impossible)
            {
                throw new IllegalStateException(impossible);
            }
        }
    }

    static JSONObject written(Context context) throws JSONException, IOException
    {
        Runtime.getRuntime().gc();
        System.runFinalization();
        Runtime.getRuntime().gc();
        JSONObject all = new JSONObject().put("held", held());
        synchronized (DISK)
        {
            all.put("wrong_thread", new JSONArray(DISK.values()));
            all.put("long_work", new JSONArray(WORK.values()));
        }
        try (FileOutputStream file = context.openFileOutput(FILE, Context.MODE_PRIVATE))
        {
            file.write(all.toString().getBytes(StandardCharsets.UTF_8));
        }
        return new JSONObject().put("written", true);
    }

    /** The screens closed a while ago that are still in memory: something holds them. */
    private static JSONArray held() throws JSONException
    {
        JSONArray still = new JSONArray();
        long now = SystemClock.uptimeMillis();
        CLOSED.removeIf(one -> one.screen.get() == null);
        for (Closed one : CLOSED)
        {
            still.put(new JSONObject()
                          .put("screen", one.name)
                          .put("closed_for_s", (now - one.at) / 1000)
                          .put("views", one.content.get() != null));
        }
        return still;
    }

    private static final class Closed
    {
        final String name;
        final long at = SystemClock.uptimeMillis();
        final WeakReference<Activity> screen;
        final WeakReference<View> content;

        Closed(Activity activity)
        {
            name = activity.getClass().getSimpleName();
            screen = new WeakReference<>(activity);
            content = new WeakReference<>(activity.getWindow().peekDecorView());
        }
    }

    private static final class Screens implements Application.ActivityLifecycleCallbacks
    {
        @Override
        public void onActivityDestroyed(Activity activity)
        {
            CLOSED.add(new Closed(activity));
        }

        @Override
        public void onActivityCreated(Activity activity, Bundle saved)
        {
        }

        @Override
        public void onActivityStarted(Activity activity)
        {
        }

        @Override
        public void onActivityResumed(Activity activity)
        {
        }

        @Override
        public void onActivityPaused(Activity activity)
        {
        }

        @Override
        public void onActivityStopped(Activity activity)
        {
        }

        @Override
        public void onActivitySaveInstanceState(Activity activity, Bundle out)
        {
        }
    }
}
