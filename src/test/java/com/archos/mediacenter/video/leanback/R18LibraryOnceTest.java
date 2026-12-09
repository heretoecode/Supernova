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
        LibraryChanges.listening();
        PreviewLibraryLoader.invalidateHistoryCache(context);
        LibraryChanges.changed();
        int before = PreviewLibraryLoader.READS.get();
        long slowest = 0;
        for (int page = 0; page < 5; page++)
        {
            PreviewLibraryLoader loader = new PreviewLibraryLoader(context);
            long started = SystemClock.uptimeMillis();
            Cursor cursor = loader.loadInBackground();
            long took = SystemClock.uptimeMillis() - started;
            if (page > 0)
                slowest = Math.max(slowest, took);
            assertNotNull("page " + page + " has its snapshot", loader.snapshot);
            if (cursor != null)
                cursor.close();
        }
        assertEquals("five pages, one library read", 1, PreviewLibraryLoader.READS.get() - before);
        assertTrue("a second visit is under 300 ms: " + slowest, slowest < 300);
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
