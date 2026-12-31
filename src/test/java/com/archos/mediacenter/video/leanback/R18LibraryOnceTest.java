package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.database.Cursor;
import android.os.SystemClock;
import com.archos.mediacenter.video.data.LibraryChanges;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * R18 (6 Dec, 02:46): every page visit started its own full library read (4.8–8.5 s each) and quick moves between
 * pages piled up six to eight at once. One read at a time now, and a page reuses the snapshot while the library is
 * unchanged.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class R18LibraryOnceTest
{
    @Test
    public void fivePagesInARowMakeOneLibraryRead()
    {
        Context context = RuntimeEnvironment.getApplication();
        LibraryChanges.watch(context);
        LibraryChanges.listening();
        invalidated(context);
        LibraryChanges.changed();
        int before = PreviewLibraryLoader.READS.get();
        for (int page = 0; page < 5; page++)
        {
            PreviewLibraryLoader loader = new PreviewLibraryLoader(context);
            Cursor cursor = loader.loadInBackground();
            assertNotNull("page " + page + " has its snapshot", loader.snapshot);
            if (cursor != null)
                cursor.close();
        }
        assertEquals("five pages, one library read", 1, PreviewLibraryLoader.READS.get() - before);
    }

    /**
     * Emptying the kept library tells of a change a moment later, from a thread of its own. Heard in the middle of the
     * five pages, it is a real change and a second read: it has to be over before they start.
     */
    private static void invalidated(Context context)
    {
        int at = LibraryChanges.version();
        PreviewLibraryLoader.invalidateHistoryCache(context);
        for (int i = 0; i < 1000 && LibraryChanges.version() == at; i++)
        {
            Pause.of(10);
        }
        assertTrue("its change was told", LibraryChanges.version() > at);
    }

    /** R269: ten requests at once are one read; each has its rows, and no job is left counted as running. */
    @Test
    public void tenRequestsAtOnceMakeOneLibraryRead() throws Exception
    {
        Context context = RuntimeEnvironment.getApplication();
        LibraryChanges.watch(context);
        LibraryChanges.listening();
        PreviewLibraryLoader.invalidateHistoryCache(context);
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        int before = PreviewLibraryLoader.READS.get();
        PreviewLibraryLoader[] pages = new PreviewLibraryLoader[10];
        for (int i = 0; i < pages.length; i++)
            pages[i] = new PreviewLibraryLoader(context);
        java.util.concurrent.ExecutorService workers = java.util.concurrent.Executors.newFixedThreadPool(10);
        PreviewLibraryLoader.LIBRARY_READ.lock();
        for (PreviewLibraryLoader page : pages)
            workers.execute(() -> {
                Cursor cursor = page.loadInBackground();
                if (cursor != null)
                    cursor.close();
            });
        Thread.sleep(500);
        PreviewLibraryLoader.LIBRARY_READ.unlock();
        workers.shutdown();
        assertTrue(workers.awaitTermination(60, java.util.concurrent.TimeUnit.SECONDS));
        assertEquals("ten requests, one library read", 1, PreviewLibraryLoader.READS.get() - before);
        for (PreviewLibraryLoader page : pages)
            assertSame(pages[0].snapshot, page.snapshot);
    }

    /** R269: a burst of notices is waited out, but never for longer than the limit. */
    @Test
    public void aBurstOfChangesIsGathered() throws Exception
    {
        Thread burst = new Thread(() -> {
            for (int i = 0; i < 6; i++)
            {
                LibraryChanges.changed();
                Pause.of(50);
            }
        });
        LibraryChanges.changed();
        long started = System.nanoTime();
        burst.start();
        LibraryChanges.settle(1000, 20_000);
        long waited = (System.nanoTime() - started) / 1_000_000L;
        assertTrue("waited out the burst: " + waited, waited >= 1200);
        burst.join();
        LibraryChanges.changed();
        started = System.nanoTime();
        LibraryChanges.settle(10_000, 150);
        assertTrue("never past its limit", (System.nanoTime() - started) / 1_000_000L < 2000);
    }

    private static final class Pause
    {
        static void of(long ms)
        {
            try
            {
                Thread.sleep(ms);
            }
            catch (InterruptedException stopped)
            {
                Thread.currentThread().interrupt();
            }
        }
    }

    /** R269: every way out of a read ends its job in the report. */
    @Test
    public void aReadGivenUpEndsItsJob() throws Exception
    {
        String source = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(
            "src/main/java/com/archos/mediacenter/video/leanback/PreviewLibraryLoader.java")), "UTF-8");
        String last = source.substring(source.lastIndexOf("LIBRARY_READ.leave(place);"));
        assertTrue(last.substring(0, last.indexOf("LIBRARY_READ.unlock()")).contains("job.end()"));
    }

    @Test
    public void aLibraryChangeMeansAFreshRead()
    {
        Context context = RuntimeEnvironment.getApplication();
        LibraryChanges.listening();
        PreviewLibraryLoader first = new PreviewLibraryLoader(context);
        Cursor cursor = first.loadInBackground();
        if (cursor != null)
            cursor.close();
        long now = SystemClock.elapsedRealtime();
        assertSame(first.snapshot, PreviewLibraryLoader.freshSnapshot(now));
        LibraryChanges.changed();
        assertNull("a change heard: read again", PreviewLibraryLoader.freshSnapshot(now));
    }

    @Test
    public void aKeptSnapshotIsNeverOlderThanThreeMinutes()
    {
        Context context = RuntimeEnvironment.getApplication();
        LibraryChanges.listening();
        PreviewLibraryLoader first = new PreviewLibraryLoader(context);
        Cursor cursor = first.loadInBackground();
        if (cursor != null)
            cursor.close();
        long now = SystemClock.elapsedRealtime();
        assertNull(PreviewLibraryLoader.freshSnapshot(now + PreviewLibraryLoader.FRESH_MS + 1));
    }
}
