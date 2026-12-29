package com.archos.mediacenter.video.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The one shared background worker (0.159.4; replaces NOVA's AsyncTask uses and one-off threads): two quiet threads
 * for file, settings and database work the screen must not wait for. Answers come back on the main thread.
 */
public final class BackgroundWork
{
    private static final AtomicInteger NUMBER = new AtomicInteger();
    private static final ExecutorService POOL = Executors.newFixedThreadPool(2, work -> {
        Thread thread = new Thread(work, "Background-" + NUMBER.incrementAndGet());
        thread.setPriority(Thread.MIN_PRIORITY + 1);
        thread.setDaemon(true);
        return thread;
    });

    private BackgroundWork()
    {
    }

    public static void run(Runnable work)
    {
        POOL.execute(work);
    }

    /** Works something out in the background, then hands it over on the main thread. */
    public static <T> void read(Supplier<T> work, Consumer<T> done)
    {
        POOL.execute(() -> {
            T found = work.get();
            new Handler(Looper.getMainLooper()).post(() -> done.accept(found));
        });
    }

    /**
     * R272 (19 Dec report): Home's start waited up to 1.3 s for these small settings files, read one by one on the
     * main thread. Asked for as the app starts, they load in the background while Home is being set up. #333: all are
     * asked for first, and Android reads them side by side; one after the other, Home caught up with the last ones.
     */
    public static void loadSettingsAhead(Context context, String... names)
    {
        run(() -> {
            SharedPreferences[] files = new SharedPreferences[names.length];
            for (int i = 0; i < names.length; i++)
                files[i] = context.getSharedPreferences(names[i], Context.MODE_PRIVATE);
            for (SharedPreferences file : files)
                file.contains("");
        });
    }
}
