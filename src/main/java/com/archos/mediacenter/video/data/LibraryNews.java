package com.archos.mediacenter.video.data;

import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import com.archos.mediacenter.video.diagnostics.Diagnostics;

/**
 * Tells the page in front that the library has changed: a file found, marked or removed, a title matched. Changes that
 * come in a burst (a scan, a season marked as watched) are told once, when they pause or have gone on for a while.
 * For the screen's own thread.
 */
public final class LibraryNews
{
    /** How long it stays quiet before a change is told, and the longest one waits while others keep coming. */
    static final long QUIET_MS = 400;
    static final long MOST_MS = 3000;

    private final Context context;
    private final Runnable heard;
    private final Handler screen = new Handler(Looper.getMainLooper());
    private final Runnable tell = this::tell;
    private final ContentObserver changes = new ContentObserver(screen)
    {
        @Override
        public void onChange(boolean selfChange)
        {
            changed();
        }
    };
    /** When the first change not yet told came; 0 when there is none. */
    private long first;

    public LibraryNews(Context context, Runnable heard)
    {
        this.context = context.getApplicationContext();
        this.heard = heard;
    }

    /** The page is in front. */
    public void start()
    {
        try
        {
            LibraryChanges.hear(context, changes);
        }
        catch (RuntimeException unavailable)
        {
            // The page still reads the library each time it is back in front.
            Diagnostics.error("library_news_unavailable", unavailable);
        }
    }

    /** The page has left the front: it reads the library when it is back, so what wasn't told yet is dropped. */
    public void stop()
    {
        context.getContentResolver().unregisterContentObserver(changes);
        screen.removeCallbacks(tell);
        first = 0;
    }

    private void changed()
    {
        long now = SystemClock.uptimeMillis();
        if (first == 0)
        {
            first = now;
        }
        screen.removeCallbacks(tell);
        screen.postAtTime(tell, Math.min(now + QUIET_MS, first + MOST_MS));
    }

    private void tell()
    {
        first = 0;
        heard.run();
    }
}
