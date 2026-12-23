package com.archos.mediacenter.video.data;

import android.content.Context;
import android.database.ContentObserver;
import android.net.Uri;

import com.archos.mediaprovider.video.ScraperStore;
import com.archos.mediaprovider.video.VideoStore;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * R11/R18 (0.158.22): one count of library changes (a scan, a match, a hide), heard from the library's own change
 * notices. What is built from the library (Search's index, the pages' snapshot) is kept while the count is unchanged
 * and built again only after a change. Until the notices are heard, nothing counts as unchanged.
 */
public final class LibraryChanges
{
    /** Counted whole: changes are heard on several threads at once. */
    private static final AtomicInteger VERSION = new AtomicInteger();
    private static volatile boolean listening;
    private static volatile long changedAt = System.nanoTime();
    /** The application the notices are heard for; a new one (a restart, each test) counts as a change. */
    private static Context watched;

    private LibraryChanges()
    {
    }

    /** The change count: take it before reading, so a change during the read is not lost. */
    public static int version()
    {
        return VERSION.get();
    }

    /** Whether something built at {@code builtAt} still matches the library. */
    public static boolean unchangedSince(int builtAt)
    {
        return listening && builtAt == VERSION.get();
    }

    public static void changed()
    {
        VERSION.incrementAndGet();
        changedAt = System.nanoTime();
    }

    /**
     * R269 (19 Dec report): a scan or a match announces its results one by one, and each notice started a read of its
     * own. Waits until nothing has changed for {@code quietMs}, never longer than {@code mostMs}, so a burst is one
     * read. Never on the main thread.
     */
    public static void settle(long quietMs, long mostMs)
    {
        long started = System.nanoTime();
        while (System.nanoTime() - started < mostMs * 1_000_000L)
        {
            long left = quietMs - (System.nanoTime() - changedAt) / 1_000_000L;
            if (left <= 0)
                return;
            try
            {
                Thread.sleep(Math.min(left, 100));
            }
            catch (InterruptedException stopped)
            {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    /** Tests stand in for the change notices here. */
    public static void listening()
    {
        listening = true;
    }

    /** Listens once per application for library changes: videos, film matches and series. */
    public static synchronized void watch(Context context)
    {
        if (context == null)
            return;
        Context app = context.getApplicationContext() == null ? context : context.getApplicationContext();
        if (app == watched)
            return;
        watched = app;
        changed();
        ContentObserver observer = new ContentObserver(null) {
            @Override
            public void onChange(boolean selfChange)
            {
                changed();
            }
        };
        try
        {
            hear(app, observer);
            listening = true;
        }
        catch (RuntimeException unavailable)
        {
            // Without the notices nothing is kept: every read is a fresh one, as before.
            listening = false;
        }
    }

    /** Every notice of a library change: its videos, its film matches and its series. */
    static void hear(Context context, ContentObserver observer)
    {
        for (Uri uri : new Uri[] {VideoStore.Video.Media.EXTERNAL_CONTENT_URI, ScraperStore.Movie.URI.ALL,
                                  ScraperStore.Show.URI.ALL})
            context.getContentResolver().registerContentObserver(uri, true, observer);
    }
}
