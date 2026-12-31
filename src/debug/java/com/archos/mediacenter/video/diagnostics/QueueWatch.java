package com.archos.mediacenter.video.diagnostics;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * When the screen's own thread stops answering (#340): what waits in its queue, by Android's own list, and whether
 * pages are still being drawn meanwhile. A barrier at the head of a queue whose page still draws was left behind.
 * Kept in a file of its own, which outlives the app and Android's log.
 */
final class QueueWatch implements Application.ActivityLifecycleCallbacks
{
    static final String FILE = "health-queue.txt";
    private static final long EVERY_MS = 1000;
    private static final long QUIET_MS = 3000;
    private static final long LISTED_MS = 7000;
    private static final int LINES = 24;

    private final AtomicInteger drawn = new AtomicInteger();
    private volatile long answered = SystemClock.uptimeMillis();
    private final WeakHashMap<View, Boolean> watched = new WeakHashMap<>();
    private final File file;
    private long quietSince;
    private boolean listed;

    private QueueWatch(File file)
    {
        this.file = file;
    }

    static void start(Application app)
    {
        QueueWatch watch = new QueueWatch(new File(app.getFilesDir(), FILE));
        app.registerActivityLifecycleCallbacks(watch);
        Thread thread = new Thread(watch::watch, "HealthQueue");
        thread.setDaemon(true);
        thread.start();
    }

    private void watch()
    {
        Handler main = new Handler(Looper.getMainLooper());
        write(List.of("started, process " + android.os.Process.myPid()));
        while (true)
        {
            main.post(() -> answered = SystemClock.uptimeMillis());
            SystemClock.sleep(EVERY_MS);
            look(SystemClock.uptimeMillis());
        }
    }

    private void look(long now)
    {
        long last = answered;
        if (now - last < QUIET_MS)
        {
            if (quietSince > 0)
                write(List.of("answered again after " + (last - quietSince) + " ms; pages drawn: " + drawn.get()));
            quietSince = 0;
            listed = false;
            return;
        }
        quietSince = last;
        List<String> lines = new ArrayList<>();
        lines.add("no answer for " + (now - last) + " ms; pages drawn: " + drawn.get() + "; now at " + doing());
        if (!listed && now - last >= LISTED_MS)
        {
            listed = true;
            Looper.getMainLooper().dump(words -> {
                if (lines.size() < LINES)
                    lines.add(words.length() > 260 ? words.substring(0, 260) : words);
            }, "  ");
        }
        write(lines);
    }

    /** The screen's thread: the call it is in, and the app's own nearest one. */
    private static String doing()
    {
        StackTraceElement[] calls = Looper.getMainLooper().getThread().getStackTrace();
        String said = calls.length == 0 ? "nothing" : calls[0].toString();
        for (StackTraceElement call : calls)
            if (call.getClassName().startsWith("com.archos."))
                return said + " < " + call;
        return said;
    }

    private void write(List<String> lines)
    {
        try (FileWriter into = new FileWriter(file, true))
        {
            for (String line : lines)
                into.write(SystemClock.uptimeMillis() + " " + line + "\n");
        }
        catch (IOException full)
        {
            // The walk goes on without it.
        }
    }

    @Override
    public void onActivityStarted(Activity page)
    {
        View whole = page.getWindow().getDecorView();
        if (watched.put(whole, true) == null)
            whole.getViewTreeObserver().addOnDrawListener(drawn::incrementAndGet);
    }

    @Override
    public void onActivityCreated(Activity page, Bundle saved)
    {
    }

    @Override
    public void onActivityResumed(Activity page)
    {
    }

    @Override
    public void onActivityPaused(Activity page)
    {
    }

    @Override
    public void onActivityStopped(Activity page)
    {
    }

    @Override
    public void onActivitySaveInstanceState(Activity page, Bundle saved)
    {
    }

    @Override
    public void onActivityDestroyed(Activity page)
    {
    }
}
