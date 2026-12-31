package com.archos.mediacenter.video.diagnostics;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * When the screen's own thread stops answering (#340): what waits in its queue, by Android's own list, and whether
 * pages are still being drawn meanwhile. A barrier at the head of a queue whose page still draws was left behind.
 */
final class QueueWatch implements Application.ActivityLifecycleCallbacks
{
    static final String TAG = "HealthQueue";
    private static final long EVERY_MS = 2000;
    private static final long QUIET_MS = 7000;
    private static final int LINES = 24;

    private final AtomicInteger drawn = new AtomicInteger();
    private volatile long answered = SystemClock.uptimeMillis();
    private long told;

    static void start(Application app)
    {
        QueueWatch watch = new QueueWatch();
        app.registerActivityLifecycleCallbacks(watch);
        Thread thread = new Thread(watch::watch, TAG);
        thread.setDaemon(true);
        thread.start();
    }

    private void watch()
    {
        Handler main = new Handler(Looper.getMainLooper());
        while (true)
        {
            main.removeCallbacksAndMessages(this);
            main.postAtTime(() -> answered = SystemClock.uptimeMillis(), this, SystemClock.uptimeMillis());
            SystemClock.sleep(EVERY_MS);
            long quiet = SystemClock.uptimeMillis() - answered;
            if (quiet < QUIET_MS)
                continue;
            Log.w(TAG, "no answer for " + quiet + " ms; pages drawn so far: " + drawn.get());
            if (told == answered)
                continue;
            told = answered;
            int[] line = new int[1];
            Looper.getMainLooper().dump(words -> {
                if (line[0]++ < LINES)
                    Log.w(TAG, words.length() > 260 ? words.substring(0, 260) : words);
            }, "  ");
        }
    }

    @Override
    public void onActivityStarted(Activity page)
    {
        page.getWindow().getDecorView().getViewTreeObserver().addOnDrawListener(drawn::incrementAndGet);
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
