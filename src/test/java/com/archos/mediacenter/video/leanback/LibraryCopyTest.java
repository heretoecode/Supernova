package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.utils.PlaybackWriteHold;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowSystemClock;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.util.ReflectionHelpers.ClassParameter;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/** R385: the copy of the library that the next start shows first. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public final class LibraryCopyTest
{
    private Context app;
    private File copy;

    @Before
    public void setUp() throws Exception
    {
        app = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(app);
        copy = new File(app.getCacheDir(), "preview-library-v42");
        PreviewLibraryLoader.cached = null;
        PreviewAsyncFixtures.forgetCopy();
        ShadowSystemClock.advanceBy(Duration.ofMinutes(1));
    }

    @After
    public void close() throws Exception
    {
        PlaybackWriteHold.end();
        PreviewAsyncFixtures.forgetCopy();
        PreviewLibraryLoader.cached = null;
    }

    private static Snapshot library(Video... files)
    {
        Snapshot library = new Snapshot();
        for (Video file : files)
        {
            library.technical.add(new Entry(file, 0, 0, ""));
        }
        return library;
    }

    private static Video film(String name)
    {
        return new Video(1, "/storage/films/" + name + ".mkv", name, null, 10_000, 0, 0, 0, false, false, false, false,
                         0, 1000);
    }

    /** Whatever was booked is done now; how long it would have waited. */
    private long writeNow() throws Exception
    {
        return LibraryCopy.WORK
            .submit(() -> {
                ScheduledFuture<?> booked = ReflectionHelpers.getStaticField(LibraryCopy.class, "booked");
                long wait = booked == null ? -1 : booked.getDelay(TimeUnit.MILLISECONDS);
                if (booked != null)
                {
                    booked.cancel(false);
                    ReflectionHelpers.callStaticMethod(LibraryCopy.class, "write",
                                                       ClassParameter.from(Context.class, app));
                }
                return wait;
            })
            .get(60, TimeUnit.SECONDS);
    }

    private String kept()
    {
        PreviewLibraryLoader.cached = null;
        Snapshot kept = PreviewLibraryLoader.readCache(app);
        return kept == null ? null : kept.technical.get(0).media.getName();
    }

    @Test
    public void theNextStartHasTheLibraryAsItWasReadLast() throws Exception
    {
        assertNull(kept());
        PreviewLibraryLoader.cached = library(film("Lantern"));
        LibraryCopy.keep(app);
        long wait = writeNow();
        assertTrue("once things have settled: " + wait, wait > 5_000 && wait <= LibraryCopy.SOON_MS);
        assertEquals("Lantern", kept());
        assertNotNull("and it is in memory for whoever comes next", PreviewLibraryLoader.memoryCache());
    }

    @Test
    public void readingsInARowMakeOneCopy() throws Exception
    {
        for (String name : new String[] {"One", "Two", "Three"})
        {
            PreviewLibraryLoader.cached = library(film(name));
            LibraryCopy.keep(app);
        }
        writeNow();
        assertEquals("nothing else is booked", -1, writeNow());
        assertEquals("Three", kept());

        PreviewLibraryLoader.cached = library(film("Four"));
        ShadowSystemClock.advanceBy(Duration.ofSeconds(20));
        LibraryCopy.keep(app);
        long wait = writeNow();
        assertTrue("minutes apart while there is a copy: " + wait, wait > 200_000 && wait <= LibraryCopy.APART_MS);

        PreviewLibraryLoader.invalidateHistoryCache(app);
        PreviewLibraryLoader.cached = library(film("Five"));
        LibraryCopy.keep(app);
        wait = writeNow();
        assertTrue("soon when there is none: " + wait, wait <= LibraryCopy.SOON_MS);
        assertEquals("Five", kept());
    }

    /** R418: with ten thousand films, "No movies yet" stood there from a copy made before the first scan. */
    @Test
    public void anEmptyLibraryIsNeverKeptForTheNextStart() throws Exception
    {
        PreviewLibraryLoader.cached = library(film("Lantern"));
        keepNow();
        assertTrue(copy.exists());
        PreviewLibraryLoader.cached = new Snapshot();
        keepNow();
        assertFalse("and what is no longer there isn't shown either", copy.exists());
        try (ObjectOutputStream old = new ObjectOutputStream(new FileOutputStream(copy)))
        {
            old.writeObject(new Snapshot());
        }
        PreviewLibraryLoader.cached = null;
        assertNull("one kept by an earlier version", PreviewLibraryLoader.readCache(app));
        assertNull(PreviewLibraryLoader.memoryCache());
    }

    @Test
    public void nothingIsWrittenWhileAFilmPlays() throws Exception
    {
        PreviewLibraryLoader.cached = library(film("Lantern"));
        PlaybackWriteHold.begin();
        LibraryCopy.keep(app);
        writeNow();
        assertFalse(copy.exists());
        PlaybackWriteHold.end();
        assertTrue("it is still to come", writeNow() > 0);
        assertTrue(copy.exists());
    }

    /** The app, the main screen and its pages all asked for it as the app started. */
    @Test
    public void howeverManyAskItIsReadOnce() throws Exception
    {
        PreviewLibraryLoader.cached = library(film("Lantern"));
        keepNow();
        PreviewLibraryLoader.cached = null;
        ExecutorService pages = Executors.newFixedThreadPool(3);
        CyclicBarrier together = new CyclicBarrier(3);
        List<Future<Snapshot>> answers = new ArrayList<>();
        for (int page = 0; page < 3; page++)
        {
            answers.add(pages.submit(() -> {
                together.await(60, TimeUnit.SECONDS);
                return PreviewLibraryLoader.readCache(app);
            }));
        }
        Snapshot first = answers.get(0).get(60, TimeUnit.SECONDS);
        assertEquals("Lantern", first.technical.get(0).media.getName());
        assertSame(first, answers.get(1).get(60, TimeUnit.SECONDS));
        assertSame(first, answers.get(2).get(60, TimeUnit.SECONDS));
        pages.shutdown();
    }

    /** A film whose writing down takes until it is let go. */
    private static final class Slow extends Video
    {
        static CountDownLatch begun;
        static CountDownLatch go;

        Slow()
        {
            super(2, "/storage/films/Slow.mkv", "Slow", null, 10_000, 0, 0, 0, false, false, false, false, 0, 1000);
        }

        private void writeObject(ObjectOutputStream out) throws IOException
        {
            begun.countDown();
            try
            {
                go.await(60, TimeUnit.SECONDS);
            }
            catch (InterruptedException stopped)
            {
                throw new IOException(stopped);
            }
            out.defaultWriteObject();
        }
    }

    @Test
    public void somethingWatchedNeverWaitsForTheCopyAndTheOldCopyDoesNotComeBack() throws Exception
    {
        Slow.begun = new CountDownLatch(1);
        Slow.go = new CountDownLatch(1);
        PreviewLibraryLoader.cached = library(new Slow());
        ExecutorService others = Executors.newFixedThreadPool(2);
        try
        {
            Future<?> writing = others.submit(() -> {
                keepNow();
                return null;
            });
            assertTrue(Slow.begun.await(60, TimeUnit.SECONDS));
            Future<?> watched = others.submit(() -> PreviewLibraryLoader.invalidateHistoryCache(app));
            watched.get(10, TimeUnit.SECONDS);
            Slow.go.countDown();
            writing.get(60, TimeUnit.SECONDS);
            assertNull("what is on the disk was read before that", PreviewLibraryLoader.readCache(app));
        }
        finally
        {
            Slow.go.countDown();
            others.shutdown();
        }
    }

    private void keepNow() throws Exception
    {
        LibraryCopy.keep(app);
        writeNow();
    }
}
