package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.os.Process;
import android.os.SystemClock;
import android.util.AtomicFile;
import android.util.Log;

import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.utils.PlaybackWriteHold;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * The library as it was read last, kept on the disk, so that the next start shows its pages at once and reads the
 * library behind them.
 *
 * <p>R385: it was written anew after every reading (forty megabytes for fifty thousand episodes), again and again
 * while a scan was running, and whoever had something watched to write down waited for it.
 */
final class LibraryCopy
{
    static final ScheduledExecutorService WORK =
        Executors.newSingleThreadScheduledExecutor(task -> new Thread(task, "SupernovaLibraryCopy"));
    /** Readings often come in a row: only the last of them is kept. */
    static final long SOON_MS = 10_000;
    /** While there is a copy at all, it is written anew no more often than this. */
    static final long APART_MS = 300_000;
    private static final long DAY_MS = 86_400_000;
    private static final int BUFFER = 1 << 16;

    // These belong to WORK.
    private static ScheduledFuture<?> booked;
    private static long writtenAt;
    private static long clearedAt;

    private LibraryCopy()
    {
    }

    private static AtomicFile file(Context context)
    {
        return new AtomicFile(new File(context.getCacheDir(), "preview-library-v42"));
    }

    /**
     * Null when there is none, when it is another version's, or when it holds nothing (R418): "No movies yet" is only
     * ever said of the library itself, never of what it was some time ago.
     */
    static Snapshot read(Context context)
    {
        try (ObjectInputStream in = new ObjectInputStream(new BufferedInputStream(file(context).openRead(), BUFFER)))
        {
            Snapshot copy = (Snapshot) in.readObject();
            return copy.technical.isEmpty() ? null : copy;
        }
        catch (Exception unavailable)
        {
            return null;
        }
    }

    static void delete(Context context)
    {
        file(context).delete();
    }

    /** The library has been read: what it holds then is written down once things have settled. */
    static void keep(Context context)
    {
        Context app = context.getApplicationContext();
        WORK.execute(() -> {
            long since = SystemClock.elapsedRealtime() - writtenAt;
            boolean kept = writtenAt > 0 && since >= 0 && file(app).getBaseFile().exists();
            book(app, kept ? Math.max(SOON_MS, APART_MS - since) : SOON_MS);
        });
    }

    private static void book(Context app, long wait)
    {
        if (booked != null)
        {
            booked.cancel(false);
        }
        booked = WORK.schedule(() -> write(app), wait, TimeUnit.MILLISECONDS);
    }

    private static void write(Context app)
    {
        booked = null;
        if (PlaybackWriteHold.playing())
        {
            book(app, PreviewEnrichmentQueue.PLAYING_WAIT_MS);
            return;
        }
        Snapshot library = PreviewLibraryLoader.toKeep();
        if (library == null)
        {
            return;
        }
        if (library.technical.isEmpty())
        {
            // Nothing to show at the next start, and an older copy would show what is no longer there.
            delete(app);
            return;
        }
        Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);
        AtomicFile file = file(app);
        FileOutputStream stream = null;
        boolean whole = false;
        try
        {
            stream = file.startWrite();
            ObjectOutputStream out = new ObjectOutputStream(new BufferedOutputStream(stream, BUFFER));
            out.writeObject(library);
            out.flush();
            stream.getFD().sync();
            whole = true;
        }
        catch (IOException | RuntimeException failure)
        {
            Log.d("NovaPreview", "Snapshot cache unavailable", failure);
        }
        finally
        {
            Process.setThreadPriority(Process.THREAD_PRIORITY_DEFAULT);
        }
        if (stream != null && PreviewLibraryLoader.finish(file, stream, whole ? library : null))
        {
            writtenAt = SystemClock.elapsedRealtime();
        }
        long sinceCleared = SystemClock.elapsedRealtime() - clearedAt;
        if (clearedAt == 0 || sinceCleared > DAY_MS)
        {
            clearedAt = SystemClock.elapsedRealtime();
            Leftovers.clear(app, library, System.currentTimeMillis());
        }
    }
}
