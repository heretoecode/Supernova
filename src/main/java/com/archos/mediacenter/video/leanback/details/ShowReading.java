package com.archos.mediacenter.video.leanback.details;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.archos.mediacenter.video.data.LibraryNews;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Keeps a page's episodes as the library has them (DETAILS.md): read each time the page comes to the front, and again
 * whenever the library changes while it is there. For the screen's own thread.
 */
final class ShowReading
{
    private final ExecutorService worker;
    private final Supplier<ShowFiles> library;
    private final Consumer<ShowFiles> page;
    private final LibraryNews news;
    private final Handler screen = new Handler(Looper.getMainLooper());
    /** A reading is asked for that hasn't begun: it will see everything that changes until it does. */
    private final AtomicBoolean asked = new AtomicBoolean();

    /** {@code library} is asked on the worker, {@code page} told on the screen's thread, while the worker works. */
    ShowReading(Context context, ExecutorService worker, Supplier<ShowFiles> library, Consumer<ShowFiles> page)
    {
        this.worker = worker;
        this.library = library;
        this.page = page;
        news = new LibraryNews(context, this::read);
    }

    /** The page is in front. */
    void start()
    {
        news.start();
        read();
    }

    void stop()
    {
        news.stop();
    }

    /** Asks for the files as they are now; at most one reading waits its turn. */
    void read()
    {
        if (worker.isShutdown() || !asked.compareAndSet(false, true))
        {
            return;
        }
        worker.execute(() -> {
            asked.set(false);
            ShowFiles found = library.get();
            screen.post(() -> {
                if (!worker.isShutdown())
                {
                    page.accept(found);
                }
            });
        });
    }
}
